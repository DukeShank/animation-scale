# Development

Building, testing and releasing Animation Scale. For users, see [README.md](README.md).

## How the parts fit

| File | Holds |
| --- | --- |
| `app/src/main/java/.../AnimationScales.kt` | The preset allowlist, write results, parsing, and shared-preset detection. Unit-tested without Android calls. |
| `app/src/main/java/.../TextReflow.kt` | Joins the fixed-width lines of the license text into paragraphs for the license dialog. Unit-tested. |
| `app/src/main/java/.../MainActivity.kt` | The only screen: shows the permission state and current values, carries out the write, shows the About dialog. |
| `app/src/main/res/layout/activity_main.xml` | Screen layout. |
| `app/src/main/res/values/strings.xml` | All visible texts, including the About text and the repository address. |
| `app/src/main/res/xml/data_extraction_rules.xml` | Excludes all app data from backup and device transfer (Android 12 and later). |
| `app/src/main/res/xml/backup_rules.xml` | The same exclusions for Android 11, as a second layer behind `allowBackup="false"`. |
| `app/src/main/res/raw/license_apache_2_0.txt` | License text shown in the app; identical to `LICENSE`. |
| `app/src/test/.../*Test.kt` | Unit tests. |
| `mutation-checks/` | Deliberate mistakes that prove the unit tests work; see its README. |
| `app/lint-baseline.xml` | Lint findings accepted when the lint gate was set up. |
| `.github/workflows/checks.yml` | Runs the unit tests and the lint gate on every push to main. |

Safety rule: the app writes only the three animation scale settings, and only Off, 0.5x or 1x.
The screen offers only these values, and `AnimationScales.write` refuses any other value
independently. Keep both layers, and keep the values a fixed list.

## Checks before every push (Windows PowerShell, in the project folder)

```
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat --no-daemon :app:testDebugUnitTest
powershell -ExecutionPolicy Bypass -File .\mutation-checks\run.ps1
.\gradlew.bat --no-daemon :app:lintDebug
```

All three must pass. The first runs the unit tests on the PC. The second checks that the tests
catch deliberate mistakes. The third is the lint gate: it fails on any lint warning that is not
listed in `app\lint-baseline.xml`. When lint reports a baseline entry as no longer found, remove
that entry from the file. The GitHub workflow runs the first and the third on every push.

The release build also runs a smaller lint check ("lint vital") that only looks for serious
problems. It reports the baseline entries as "not found in the project". That message comes from
the smaller check and does not mean they were fixed; `:app:lintDebug` decides.

## Build (Windows PowerShell, in the project folder)

```
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\jbr-21.0.11"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$pw = Read-Host "Keystore password" -AsSecureString
$env:ANIMSCALE_KEYSTORE_PASSWORD = [System.Net.NetworkCredential]::new("", $pw).Password
$env:ANIMSCALE_KEY_PASSWORD = $env:ANIMSCALE_KEYSTORE_PASSWORD
keytool -list -keystore keystore\animscale-release.jks -storepass:env ANIMSCALE_KEYSTORE_PASSWORD -alias animscale
.\gradlew.bat --no-daemon :app:assembleRelease *> build-release.log
Remove-Item Env:ANIMSCALE_KEYSTORE_PASSWORD, Env:ANIMSCALE_KEY_PASSWORD; Remove-Variable pw
Get-FileHash app\build\outputs\apk\release\app-release.apk -Algorithm SHA256
```

The `keytool` line checks the password before the build; it must print a line starting with
`animscale,` and containing `PrivateKeyEntry`. If it reports an incorrect password, start again
from the `Read-Host` line. The last line prints the APK's SHA-256 checksum.

The signed APK is `app\build\outputs\apk\release\app-release.apk`. Without the keystore (for
example on GitHub's machines), the release build produces an unsigned APK instead.
The signing key is
`keystore\animscale-release.jks` (alias `animscale`). It is kept out of version control and must
be backed up outside the project: without it, no update can be installed over an existing copy.

## Install on a test phone

For a development build, run `gradlew.bat :app:assembleDebug` and install
`app\build\outputs\apk\debug\app-debug.apk`. It appears as **Animation Scale Dev**.
Use the ADB grant command shown in that copy. Both editions act on the same system scales.

For a signed release build:

```
$env:Path += ";$env:ANDROID_HOME\platform-tools"
adb install -r app\build\outputs\apk\release\app-release.apk
adb shell pm grant com.dukeshank.animationscale android.permission.WRITE_SECURE_SETTINGS
adb shell 'sha256sum $(pm path com.dukeshank.animationscale | cut -d: -f2)'
```

The first line makes `adb` from the Android SDK available in this window. The `pm grant` line is
needed only after a new install. The last line must print the same checksum as `Get-FileHash`
(in lowercase); this proves the phone runs that build.

## Release

1. Raise `versionCode` and `versionName` in `app/build.gradle.kts`, run the checks, build and
   test on a phone, and commit.
2. Copy the APK under its release name and write its checksum file:
   ```
   New-Item -ItemType Directory release -Force | Out-Null
   Copy-Item app\build\outputs\apk\release\app-release.apk release\AnimationScale-1.3.apk
   "$((Get-FileHash release\AnimationScale-1.3.apk -Algorithm SHA256).Hash.ToLower())  AnimationScale-1.3.apk" | Set-Content -Encoding ascii -NoNewline release\AnimationScale-1.3.apk.sha256
   ```
   The `.sha256` file has the format that `sha256sum -c` reads, without a Windows line ending.
   `.gitignore` excludes `release/`.
3. Tag the commit and push it together with the tag:
   ```
   git tag -a v1.3 -m "Animation Scale 1.3"
   git push origin main v1.3
   ```
4. On GitHub, create a **draft** release for the tag, attach both files, and write the notes:
   the changes for users, the APK's SHA-256 and the signing certificate's SHA-256.
5. Download the draft's two files into an empty folder and check them as a user would (README,
   "Download and verify"). Then publish. Published releases are immutable, so a wrong file
   cannot be replaced afterwards; it would need a new version.
