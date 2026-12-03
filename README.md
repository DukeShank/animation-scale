# Animation Scale

A one-screen Android app that sets the three system animation scales (window, transition,
animator duration) to Off, 0.5x or 1x, so that Developer options can stay switched off.

- One permission to grant: `WRITE_SECURE_SETTINGS`, granted once with ADB. The finished APK also
  contains `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`, added by the AndroidX Core library for its
  own use; only apps signed with this app's key can hold it, and it needs no grant.
- No internet permission, no background service, no boot receiver.
- Material 3 design with Google's Material Components library (AndroidX); colours follow the
  wallpaper palette where the phone offers one.
- Values are stored by Android and survive restarts. Switching Developer options off later
  resets them to 1x; open the app and tap a value again.

## Checks before every push (Windows PowerShell, in this folder)

```
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
.\gradlew.bat --no-daemon :app:testDebugUnitTest
powershell -ExecutionPolicy Bypass -File .\mutation-checks\run.ps1
.\gradlew.bat --no-daemon :app:lintDebug
```

All three must pass. The first runs the unit tests on the PC. The second checks that the tests
catch deliberate mistakes; see `mutation-checks\README.md`. The third is the lint gate: it fails
on any lint warning that is not listed in `app\lint-baseline.xml`. When lint reports a baseline
entry as no longer found, remove that entry from the file.

The release build also runs a smaller lint check ("lint vital") that only looks for serious
problems. It reports the baseline entries as "not found in the project". That message comes from
the smaller check and does not mean they were fixed; `:app:lintDebug` decides.

## Build (Windows PowerShell, in this folder)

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
from the `Read-Host` line. The last line prints the APK's SHA-256 checksum; note it for the
check after installing.

The signed APK is `app\build\outputs\apk\release\app-release.apk`. The signing key is
`keystore\animscale-release.jks` (alias `animscale`), kept out of version control.

## Install and grant

```
$env:Path += ";$env:ANDROID_HOME\platform-tools"
adb install -r app\build\outputs\apk\release\app-release.apk
adb shell pm grant com.dukeshank.animationscale android.permission.WRITE_SECURE_SETTINGS
adb shell 'sha256sum $(pm path com.dukeshank.animationscale | cut -d: -f2)'
```

The first line makes `adb` from the Android SDK available in this window. The permission stays
granted when the app is updated with `adb install -r`, so the `pm grant` line is needed only
after a new install. The last line must print the same checksum as `Get-FileHash` (in
lowercase); this proves the phone runs that build.

Remove the permission again with `adb shell pm revoke ...` (same arguments), or by uninstalling.
