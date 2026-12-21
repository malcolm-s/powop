#!/usr/bin/env python3
"""Check that new or changed Java code uses var for local variables.

Run from the repository root:
    python3 config/checkstyle/check-var.py [base-ref]

The check compares the working tree with the merge base of base-ref and HEAD.
In CI, pass the base commit from the GitHub event.
"""
import os
import re
import subprocess
import sys

KEYWORDS = {
    "assert", "break", "case", "catch", "continue", "do", "else", "for",
    "if", "instanceof", "new", "return", "switch", "synchronized", "throw",
    "try", "while", "yield",
}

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


def check_line(path, line_no, code):
    stripped = code.strip()
    if not stripped or stripped.startswith(("//", "*", "/*", "@")):
        return None
    if stripped.split(None, 1)[0] in KEYWORDS:
        return None

    match = DECL.match(code)
    if match:
        rhs = match.group("rhs").lstrip()
        if match.group("type") != "var" and not rhs.startswith("null"):
            return f"{path}:{line_no}: use var for local variable '{match.group('name')}'"
        return None

    match = FOR_EACH.match(code)
    if match and match.group("type") != "var":
        return f"{path}:{line_no}: use var for loop variable '{match.group('name')}'"
    return None


def main():
    merge_base = resolve_base()
    diff = git(
        "diff", "--unified=0", "--no-color", "--diff-filter=ACMR",
        merge_base, "--", "*.java",
    )
    path = None
    line_no = 0
    errors = []
    for line in diff.splitlines():
        if line.startswith("+++ b/"):
            path = line[6:]
        elif line.startswith("@@"):
            header = re.search(r"\+(\d+)(?:,\d+)?", line)
            if header:
                line_no = int(header.group(1))
        elif line.startswith("+") and not line.startswith("+++"):
            if path is not None:
                error = check_line(path, line_no, line[1:])
                if error:
                    errors.append(error)
            line_no += 1
        elif line.startswith("-") and not line.startswith("---"):
            pass
        elif line.startswith(" "):
            line_no += 1

    for error in errors:
        print(error)
    if errors:
        print(f"check-var: {len(errors)} violation(s). Use var for local variables.")
        sys.exit(1)


if __name__ == "__main__":
    main()
