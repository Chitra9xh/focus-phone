# Focus Fone

Focus Fone sends you Home when it detects the YouTube Shorts or Instagram Reels player. Regular videos, feeds, and messages stay accessible. It runs locally on Android 8.0 or newer and needs no account or internet permission.

## Install the APK

The published [Focus-Fone.apk](https://github.com/Chitra9xh/focus-phone/releases/download/v0.1.0/Focus-Fone.apk) is an older debug prerelease (v0.1.0). For the current code, use a development build from this branch or build it in Android Studio.

1. Open the APK on your phone and allow installation from that source if prompted. Turn that permission off again after installation.
2. Open Focus Fone. On Android 13+, if Android restricts accessibility, go to **App info → ⋮ → Allow restricted settings**. If the option is missing, try enabling the service first, dismiss the notice, and return to App info.
3. Tap **Open Accessibility settings** and enable **Focus Fone blocker**. Accessibility access lets a service inspect screen content and perform actions. Enable it only for a build you trust.

You can disable the service or uninstall the app at any time. That choice is yours. Focus Fone has no tamper protection.

For a development build, sign in to GitHub, open [Build debug APK](https://github.com/Chitra9xh/focus-phone/actions/workflows/build.yml), select a successful run, and download `focusfone-debug-apk` under Artifacts. Extract `app-debug.apk` from the ZIP. Different CI runs can use different signing keys.

## Quote

Enter a quote and tap **Save quote**. When a player is blocked, Focus Fone sends you Home immediately and displays the quote in the center of a black screen for five seconds. Save an empty quote to turn this off.

## If a player is missed

Turn on **Record view IDs (debug)**. Visit the player and return to Focus Fone. Compare the IDs with those from the regular feed. Turn recording off when finished. The app keeps up to 200 unique view IDs per target app on the phone. It does not save captions or messages. Player IDs can change when YouTube or Instagram update. Edit the IDs in [Rules.kt](app/src/main/java/com/focusfone/Rules.kt).

## Android Studio

1. Install Android Studio with support for Android Gradle Plugin 9.4.0, JDK 17, and Android SDK Platform 37.
2. Clone this repository and open its root folder. Install Gradle 9.9.1 locally. This project has no Gradle wrapper.
3. In **Settings → Build, Execution, Deployment → Build Tools → Gradle**, select the local Gradle installation and JDK 17. Sync the project. Kotlin support comes from the Android Gradle Plugin.
4. Select the `app` module and a connected Android device, then run it. For a command-line build, use `gradle :app:assembleDebug`. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

The optional standalone rule check uses the Kotlin command at the top of [RulesCheck.kt](tools/RulesCheck.kt). A phone is required to confirm which view IDs the installed apps expose.
