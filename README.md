# Focus Fone

Opens a YouTube Short or Instagram Reel? Focus Fone sends you Home. Regular videos, your feed and messages still work.

Android 8.0+. No account, no internet permission.

## Setup

The v0.1.0 APK is outdated, so [run the app from Android Studio](https://developer.android.com/studio/run/device).

1. Open Focus Fone, read the disclosure and tap **Agree and open Accessibility settings**.
2. Turn on **Focus Fone blocker**. Blocked by Android? See [restricted settings](https://support.google.com/android/answer/12623953).

To stop, tap **Withdraw consent** or turn the service off in Android settings.

## Privacy

Accessibility access can expose what's on your screen. Focus Fone only checks the active app, interface IDs and visibility. Nothing leaves your phone.

You can save a quote to show for 5 seconds. Leave it empty to turn it off.

## Missed a Short or Reel?

Turn on **Record view IDs (debug)**, visit the player, then turn it off. Compare the IDs with the [rules](app/src/main/java/com/focusfone/Rules.kt).

Still stuck? [Open an issue](https://github.com/Chitra9xh/focus-phone/issues) with your Android and app versions. Leave out personal info.

## Build

You need JDK 17, Android SDK 37, Gradle 9.9.1 and AGP 9.4.0.

```bash
gradle :app:assembleDebug
```

For a release build, [create a keystore](https://developer.android.com/studio/publish/app-signing) outside the repo, set these variables and never commit the key or passwords:

- `FOCUSFONE_STORE_FILE` (absolute path)
- `FOCUSFONE_STORE_PASSWORD`
- `FOCUSFONE_KEY_ALIAS`
- `FOCUSFONE_KEY_PASSWORD`

```bash
gradle --no-daemon --no-configuration-cache :app:assembleRelease :app:bundleRelease
```
