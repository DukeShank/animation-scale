# Mutation checks

Each patch file in this folder puts one deliberate mistake into the app code. If the unit tests
are working, the tests that cover that code fail while the mistake is in place. Run this check
whenever a test or the code it tests changes.

| Patch | Mistake |
| --- | --- |
| `1-range-instead-of-list.patch` | `isAllowed()` accepts every value from 0 to 1 |
| `2-check-skipped.patch` | `write()` writes without asking `isAllowed()` |
| `3-save-result-ignored.patch` | `write()` ignores whether Android saved a setting |
| `4-stop-after-failure.patch` | `write()` stops after the first setting that was not saved |
| `5-off-text-ignored.patch` | `label()` shows a fixed "Off" instead of the text it is given |
| `6-reflow-keeps-line-breaks.patch` | `TextReflow.reflow()` keeps the line breaks inside paragraphs |
| `7-invalid-scale-shows-default.patch` | Invalid settings are displayed as 1x |
| `8-partial-settings-confirm-preset.patch` | A partial read can confirm a preset |

The tests each patch must make fail are listed once, at the top of `run.ps1`.

## Run all checks (PowerShell, in the project folder)

```powershell
powershell -ExecutionPolicy Bypass -File .\mutation-checks\run.ps1
```

The script first runs the tests without any mistake, then applies each patch, runs the tests,
removes the patch, and prints one line per patch. It ends with `Result: all 8 mistakes were
caught by the expected tests.` Gradle's output goes to `last-run.log` in this folder.

## Add a mistake

Commit or set aside other changes first, or the new patch will include them. Then change the
code by hand and run:

```powershell
git diff --output=mutation-checks\5-short-name.patch app\src\main
git apply -R mutation-checks\5-short-name.patch
```

The first command saves the change as a patch file. Git writes the file itself; PowerShell's
`>` would save it in a format `git apply` cannot read. The second command removes the change
from the code again. Finally, add the patch name and its expected tests to `run.ps1`.
