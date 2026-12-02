# Animation Scale

A one-screen Android app that sets the three system animation scales (window, transition,
animator duration) to Off, 0.5x or 1x, so that Developer options can stay switched off.

- One permission only: `WRITE_SECURE_SETTINGS`, granted once with ADB.
- No internet permission, no background service, no boot receiver.
- Material 3 design with Google's Material Components library (AndroidX); colours follow the
  wallpaper palette where the phone offers one.
- Values are stored by Android and survive restarts. Switching Developer options off later
  resets them to 1x; open the app and tap a value again.

## Build (Windows PowerShell, in this folder)

```
$env:JAVA_HOME = "$env:USERPROFILE\.jdks\jbr-21.0.11"
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$pw = Read-Host "Keystore password" -AsSecureString
$env:ANIMSCALE_KEYSTORE_PASSWORD = [System.Net.NetworkCredential]::new("", $pw).Password
$env:ANIMSCALE_KEY_PASSWORD = $env:ANIMSCALE_KEYSTORE_PASSWORD
.\gradlew.bat --no-daemon :app:assembleRelease *> build-release.log
Remove-Item Env:ANIMSCALE_KEYSTORE_PASSWORD, Env:ANIMSCALE_KEY_PASSWORD
```

The signed APK is `app\build\outputs\apk\release\app-release.apk`. The signing key is
`keystore\animscale-release.jks` (alias `animscale`), kept out of version control.

## Install and grant

```
adb install -r app\build\outputs\apk\release\app-release.apk
adb shell pm grant com.dukeshank.animationscale android.permission.WRITE_SECURE_SETTINGS
```

Remove the permission again with `adb shell pm revoke ...` (same arguments), or by uninstalling.
