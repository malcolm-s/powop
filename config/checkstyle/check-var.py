#!/usr/bin/env python3
"""Check that new or changed Java code uses var for local variables.

Run from the repository root:
    python3 config/checkstyle/check-var.py [base-ref]

The check compares the working tree with the merge base of base-ref and HEAD.
In CI, pass the base commit from the GitHub event.

To check every Java file in a module or directory (not only changed lines):
    python3 config/checkstyle/check-var.py --all powo-portal
"""
import os
import re
import subprocess
import sys
from pathlib import Path

KEYWORDS = {
    "assert", "break", "case", "catch", "continue", "do", "else", "for",
    "if", "instanceof", "new", "return", "switch", "synchronized", "throw",
    "try", "while", "yield",
}

SKIP_DIRS = {".git", "build", "node_modules", "target"}

DECL = re.compile(
    r"^[ \t]+(?:final\s+)?"
    r"(?P<type>[A-Za-z_][\w.]*(?:\s*<.*>)?(?:\s*\[\s*\])*)"
    r"\s+(?P<name>[a-z_]\w*)\s*=\s*(?P<rhs>.*)$"
)
FOR_EACH = re.compile(
    r"^[ \t]+for\s*\(\s*(?:final\s+)?"
    r"(?P<type>[A-Za-z_][\w.]*(?:\s*<.*>)?(?:\s*\[\s*\])*)"
    r"\s+(?P<name>[a-z_]\w*)\s*:"
)
TYPE_KEYWORD = re.compile(r"(?<!\.)\b(?:class|interface|enum|record)\b")
ANONYMOUS_TYPE = re.compile(r"\bnew\b[^;{}]*\)\s*$")


def git(*args):
    return subprocess.check_output(["git", *args], text=True)


def resolve_base():
    if len(sys.argv) > 1:
        base = sys.argv[1]
    elif os.environ.get("GITHUB_BASE_REF"):
        base = "origin/" + os.environ["GITHUB_BASE_REF"]
    else:
        branches = git("branch", "-a").splitlines()
        if any("remotes/origin/production" in branch for branch in branches):
            base = "origin/production"
        else:
            base = "HEAD~1"
    try:
        return git("merge-base", base, "HEAD").strip()
    except subprocess.CalledProcessError:
        print(f"check-var: cannot find merge base for {base}", file=sys.stderr)
        sys.exit(2)


def field_lines(text):
    """Return 1-based line numbers that start a field declaration inside a type body."""
    fields = set()
    stack = []
    segment = []
    state = None
    line_no = 1
    i = 0
    n = len(text)
    while i < n:
        ch = text[i]
        nxt = text[i + 1] if i + 1 < n else ""
        if ch == "\n":
            line_no += 1
            if state == "line":
                state = None
            if state is None and stack and stack[-1]:
                fields.add(line_no)
            i += 1
            continue
        if state == "line":
            i += 1
            continue
        if state == "block":
            if ch == "*" and nxt == "/":
                state = None
                i += 2
                continue
            i += 1
            continue
        if state in ("string", "char"):
            if ch == "\\":
                i += 2
                continue
            if (state == "string" and ch == '"') or (state == "char" and ch == "'"):
                state = None
            i += 1
            continue
        if state == "text":
            if text.startswith('"""', i):
                state = None
                i += 3
                continue
            i += 1
            continue
        if ch == "/" and nxt == "/":
            state = "line"
            i += 2
            continue
        if ch == "/" and nxt == "*":
            state = "block"
            i += 2
            continue
        if text.startswith('"""', i):
            state = "text"
            i += 3
            continue
        if ch == '"':
            state = "string"
            i += 1
            continue
        if ch == "'":
            state = "char"
            i += 1
            continue
        if ch == "{":
            seg = "".join(segment)
            is_type = TYPE_KEYWORD.search(seg) is not None or ANONYMOUS_TYPE.search(seg) is not None
            stack.append(is_type)
            segment = []
        elif ch == "}":
            if stack:
                stack.pop()
            segment = []
        elif ch == ";":
            segment = []
        else:
            segment.append(ch)
        i += 1
    return fields


def check_line(path, line_no, code, fields=frozenset()):
    if line_no in fields:
        return None
    stripped = code.strip()
    if not stripped or stripped.startswith(("//", "*", "/*", "@")):
        return None

    match = FOR_EACH.match(code)
    if match:
        if match.group("type") != "var":
            return f"{path}:{line_no}: use var for loop variable '{match.group('name')}'"
        return None

    if stripped.split(None, 1)[0] in KEYWORDS:
        return None

    match = DECL.match(code)
    if match:
        rhs = match.group("rhs").lstrip()
        if match.group("type") != "var" and not rhs.startswith("null"):
            return f"{path}:{line_no}: use var for local variable '{match.group('name')}'"
    return None


def check_diff():
    merge_base = resolve_base()
    diff = git(
        "diff", "--unified=0", "--no-color", "--diff-filter=ACMR",
        merge_base, "--", "*.java",
    )
    path = None
    line_no = 0
    errors = []
    fields_cache = {}
    for line in diff.splitlines():
        if line.startswith("+++ b/"):
            path = line[6:]
        elif line.startswith("@@") or line.startswith(" "):
            if line.startswith("@@"):
                header = re.search(r"\+(\d+)(?:,\d+)?", line)
                if header:
                    line_no = int(header.group(1))
            else:
                line_no += 1
        elif line.startswith("+") and not line.startswith("+++"):
            if path is not None:
                if path not in fields_cache:
                    source = Path(path)
                    fields_cache[path] = field_lines(source.read_text()) if source.is_file() else frozenset()
                error = check_line(path, line_no, line[1:], fields_cache[path])
                if error:
                    errors.append(error)
            line_no += 1
    return errors


def check_tree(paths):
    files = []
    for target in paths:
        path = Path(target)
        if path.is_file():
            if path.suffix == ".java":
                files.append(path)
        elif path.is_dir():
            for candidate in sorted(path.rglob("*.java")):
                if not SKIP_DIRS.intersection(candidate.relative_to(path).parts):
                    files.append(candidate)
        else:
            print(f"check-var: path not found: {target}", file=sys.stderr)
            sys.exit(2)

    errors = []
    for path in files:
        text = path.read_text()
        fields = field_lines(text)
        for line_no, line in enumerate(text.splitlines(), 1):
            error = check_line(str(path), line_no, line, fields)
            if error:
                errors.append(error)
    return errors


def main():
    args = sys.argv[1:]
    if args and args[0] == "--all":
        errors = check_tree(args[1:] or ["."])
    else:
        errors = check_diff()

    for error in errors:
        print(error)
    if errors:
        print(f"check-var: {len(errors)} violation(s). Use var for local variables.")
        sys.exit(1)


if __name__ == "__main__":
    main()
