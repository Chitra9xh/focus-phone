# Focus Fone

Focus Fone sends you to the Android Home screen when it recognises a YouTube Short or an Instagram Reel. You can still watch regular videos, browse your feed and read messages. The app runs locally on Android 8.0 or newer. It needs no account or internet permission.

## Install and set up

The v0.1.0 debug APK predates these changes. [Run this branch from Android Studio](https://developer.android.com/studio/run/device) or use a Play Store test invitation when available.

If Google Play Protect blocks a browser download, keep protection on. The block happens before Focus Fone runs. A release signature alone cannot guarantee installation. Developers can [check the warning and request a review](https://developers.google.com/android/play-protect/warning-dev-guidance) if they believe the block is a mistake.

1. Open Focus Fone and read the Accessibility disclosure. Choose **Decline** to leave blocking off, or **Agree and open Accessibility settings** to continue.
2. In Android settings, find **Focus Fone blocker**, enable it and confirm the system prompt. If you previously enabled it outside the app, agree in Focus Fone first, then enable it again.
3. Open a Short or Reel. Focus Fone should take you Home. Check that a regular video and your inbox remain usable.
4. To stop blocking, choose **Withdraw consent** in Focus Fone or switch off the service in Android settings.

If Android restricts Accessibility after installation, review [Android's restricted settings guidance](https://support.google.com/android/answer/12623953) for your device. Only grant access to a build you trust.

## Privacy and controls

Android Accessibility can expose personal information on screen. Focus Fone checks the active app, interface IDs and visibility to recognise the two players. It uses the Home action and can show your saved quote for five seconds. To turn the quote off, save an empty quote.

The app keeps settings and your quote locally. It does not save messages or captions, transmit data or share data with third parties. **Record view IDs (debug)** is optional and initially off. It stores up to 200 interface IDs per supported app on the phone. A recorded ID can belong to a hidden element, so it does not prove a player was visible.

- If a player is missed, briefly enable recording, visit the player, return and turn recording off. Compare the IDs with the [player rules](app/src/main/java/com/focusfone/Rules.kt).
- Turning off recording stops new entries. Declining or withdrawing consent clears the recorded IDs and stops blocking. Your quote stays saved. Clearing app storage erases all settings.
- Report issues through [GitHub](https://github.com/Chitra9xh/focus-phone/issues). Include Android and app versions. Keep personal screen content and signing credentials out of reports.

## Build locally

Use JDK 17, Android SDK Platform 37, Gradle 9.9.1 and Android Studio with Android Gradle Plugin 9.4.0 support. The project uses a local Gradle installation. Run commands from the repository root.

For a debug build, run `gradle :app:assembleDebug` or run the app module in Android Studio. No release key is required. The APK is in `app/build/outputs/apk/debug/app-debug.apk`. A push also produces a `focusfone-debug-apk` artifact in [GitHub Actions](https://github.com/Chitra9xh/focus-phone/actions/workflows/build.yml).

### Signed APK and Android App Bundle

Use your existing signing or upload key for updates. For a first release, follow [Android's signing guide](https://developer.android.com/studio/publish/app-signing) to create a keystore outside the repository. Keep a secure backup. Never commit a keystore or password.

Supply these four variables to Gradle. Use a secret manager or a hidden prompt for passwords.

| Variable | Value |
| --- | --- |
| `FOCUSFONE_STORE_FILE` | Absolute path to the keystore outside the checkout |
| `FOCUSFONE_STORE_PASSWORD` | Keystore password |
| `FOCUSFONE_KEY_ALIAS` | Alias of the signing key |
| `FOCUSFONE_KEY_PASSWORD` | Key password, even when it matches the store password |

For example, with Bash and a keystore you already own, replace the path and alias below. The subshell limits these settings to this build.

```bash
(
  set -e
  export FOCUSFONE_STORE_FILE="$HOME/.android-keys/focusfone.jks"
  export FOCUSFONE_KEY_ALIAS="focusfone"
  read -r -s -p "Keystore password: " FOCUSFONE_STORE_PASSWORD
  printf '\n'
  read -r -s -p "Key password: " FOCUSFONE_KEY_PASSWORD
  printf '\n'
  export FOCUSFONE_STORE_PASSWORD FOCUSFONE_KEY_PASSWORD
  gradle --no-daemon --no-configuration-cache :app:assembleRelease :app:bundleRelease
)
```

The release build produces two files.

- `app/build/outputs/apk/release/app-release.apk` for direct installation testing.
- `app/build/outputs/bundle/release/app-release.aab` for Play Console upload.

With the Android SDK Build Tools and JDK on your path, inspect both signatures.

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
jarsigner -verify app/build/outputs/bundle/release/app-release.aab
```

Compare the APK certificate fingerprint with the expected signing certificate. Check that the bundle reports `jar verified.` Keep the same signing identity and increase `versionCode` with each new release.

### Optional signed builds on GitHub

1. After merge, create the GitHub environment `release`. Restrict deployments to `main` and configure reviewers where available.
2. Add `FOCUSFONE_STORE_PASSWORD`, `FOCUSFONE_KEY_ALIAS` and `FOCUSFONE_KEY_PASSWORD` as environment secrets.
3. Add `FOCUSFONE_KEYSTORE_BASE64` as the fourth secret. Use the base64-encoded keystore. Keep it out of source, chat and logs.

Select **Actions → Build Focus Fone → Run workflow → main**. The job restores the keystore temporarily, signs both packages, checks their signatures, rejects debuggable APKs, prints checksums and uploads the `focusfone-signed-release` artifact. Publishing remains manual. Ordinary pushes build only the debug APK.

### Installation and updates

- For a private Play test, upload the signed bundle to [internal testing](https://support.google.com/googleplay/android-developer/answer/9845334), add testers and share the opt-in link. Test installation and setup on the affected phone with Play Protect enabled.
- Before public distribution, prepare the [Accessibility declaration](https://support.google.com/googleplay/android-developer/answer/10964491), disclosure demo, privacy policy and Data safety information. Describe the actual blocking action and data use.
- A debug installation may have a different signing certificate. Android can reject an in-place update. Save any quote you want to keep before choosing to uninstall. Uninstalling clears settings. After a clean install, repeat consent and Android setup.
- With Play App Signing, Google signs installed APKs with the app signing key. Your upload certificate may differ. Test upgrades within the same distribution channel.

## Development workflow

1. The developer posts the issue and creates one branch. Use `p<number>-<slug>` for new branches. Run `git fetch origin && git switch <branch>` with the actual name.
2. Confirm affected files before editing. Keep one approved step per commit. An AI assistant may draft issues, patches, commit titles and PR text. The developer posts issues, comments and PRs.
3. Confirm ownership and delivery method before each code update, commit and push. Verify each patch with `git apply --check` against its intended base, including earlier patches in a series.
4. At issue end, run the relevant build and one final check. For the standalone Kotlin checks, use the command in [RulesCheck.kt](tools/RulesCheck.kt). For installation changes, verify on a phone. Fix failures, rerun once and report anything still failing.
5. Keep `LOGBOOK.md` and `logbook/` local through `.git/info/exclude`. Before pushing, verify that `git ls-files LOGBOOK.md logbook/` prints nothing. Never stage or push these records.
6. Push after approval. The developer opens one PR with the change summary, commits, test result and `Closes #<number>`. Wait for merge confirmation, then run `git switch main && git pull` before the next issue.
