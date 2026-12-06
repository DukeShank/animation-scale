# Animation Scale

A one-screen Android app that sets the three system animation scales (window, transition,
animator duration) to Off, 0.5x or 1x, so that Developer options can stay switched off.

- It changes only these three settings. It needs one permission, `WRITE_SECURE_SETTINGS`, which
  Android grants only through ADB, once.
- No internet permission, no background service, no boot receiver. It collects no data.
- The values are stored by Android and stay set after a restart. Switching Developer options
  off later resets them to 1x; open the app and choose again.
- The screen follows changes to the three Android settings while open. A preset is shown as
  applied after the app reads back all three scales.
- The (i) icon in the top bar shows the version, privacy note, disclaimer and licenses.

## Requirements

- An Android phone with Android 11 or later, with USB debugging switched on (in Developer
  options) for the setup. Both can be switched off again afterwards; see the order below.
- A PC with ADB (Android SDK Platform-Tools), for installing the app and granting the permission.

## Download and verify

Download `AnimationScale-<version>.apk` and `AnimationScale-<version>.apk.sha256` from the
Releases page of this repository. The APK is built and signed on the maintainer's PC. It does
not come from Google Play, so Android may show a warning when it is installed.

Three checks, none of which needs an account (examples for version 1.3, in PowerShell):

1. **Checksum.** The value printed by this command must equal the one in the `.sha256` file and
   in the release notes:
   ```
   Get-FileHash AnimationScale-1.3.apk -Algorithm SHA256
   ```
   On Linux or macOS: `sha256sum -c AnimationScale-1.3.apk.sha256`.
2. **Signing certificate.** `apksigner` is part of the Android SDK build-tools:
   ```
   apksigner verify --print-certs AnimationScale-1.3.apk
   ```
   The line `Signer #1 certificate SHA-256 digest` must show
   `99d1fa756b1c2b6a2fd60516908b900d9ed38e837247ef5d2f967f2c826eede7`.
   Every release is signed with this certificate. Android refuses to install an update signed
   with a different one over an installed copy.
3. **Release integrity.** Releases are immutable: their files cannot be changed after
   publishing. With the GitHub CLI, this confirms that a file belongs to the release:
   ```
   gh release verify-asset v1.3 AnimationScale-1.3.apk --repo DukeShank/animation-scale
   ```

## Install and grant

```
adb install AnimationScale-1.3.apk
adb shell pm grant com.dukeshank.animationscale android.permission.WRITE_SECURE_SETTINGS
```

The first command installs the app; the second grants the permission. While the permission is
missing, the app shows the second command, a button to copy it, and a "Setup guide" button that
opens this page.

Then, in this order:

1. Switch Developer options off, if you want them off. This also switches USB debugging off, and
   Android resets the three animation scales to 1x at that moment.
2. Open Animation Scale and choose the speed.

The permission stays granted when Developer options are switched off. Each time Developer
options are switched off (for example after an update through ADB), the scales return to 1x;
choose the speed in the app again.

To update, use `adb install -r` with the new APK. The permission stays granted.

## Uninstall

Uninstalling does not change the animation scales: they keep the last value chosen. To return
to Android's default first, choose **1x** in the app. Then uninstall it in the phone's settings,
or with:

```
adb uninstall com.dukeshank.animationscale
```

Uninstalling removes all of the app's own files.

## Privacy

The app has no internet permission and collects no data. Of the phone's settings, it changes
only the three animation scales. The "Source code" button in the About dialog opens this
repository's address in the phone's browser; that connection is made by the browser, not by the
app.

## Disclaimer

The app changes system settings through a permission granted with ADB. It is provided as is,
without warranty of any kind; see the license. It is not affiliated with Google or with the
Android Open Source Project.

## Feedback and security

Bugs and suggestions: see [CONTRIBUTING.md](CONTRIBUTING.md). Security problems: see
[SECURITY.md](SECURITY.md); please do not report them in a public issue.

## License

Copyright 2026 DukeShank. Licensed under the Apache License 2.0; see [LICENSE](LICENSE).
The app includes AndroidX, Material Components for Android and the Kotlin standard library,
which are also licensed under the Apache License 2.0.

## Building from source

See [DEVELOPMENT.md](DEVELOPMENT.md).
