## Java style

- Use `var` for local variables when the right side shows the type.
  Do not write the type twice.
- Keep an explicit type only when `var` cannot work, for example `var x = null`.
- Run `python3 config/checkstyle/check-var.py` before you push.
  CI runs the same check on new and changed Java lines.
- Run `python3 config/checkstyle/check-var.py --all <module>` to check every
  Java file in a module, not only changed lines. CI runs this check for
  `powo-portal`, `powo-core` and `powo-harvest`.

## Code Formatting

In an effort to keep formatting consistent across the code base, please
use the provided "Emonocot" eclipse code formatting profile.

In Eclipse go to

    Window -> Preferences

In the preferences window, select

    Java -> Code Style -> Formatter -> Import

Select the `code-style.xml` file in the emonocot root and set the Active Profile to "Emonocot"
