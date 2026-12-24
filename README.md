# Focus Fone

Focus Fone sends you Home when it detects the YouTube Shorts or Instagram Reels player. Regular videos, feeds, and messages stay accessible. It runs locally on Android 8.0 or newer and needs no account or internet permission.

## Install the APK

1. Sign in to GitHub and open [Build debug APK](https://github.com/Chitra9xh/focus-phone/actions/workflows/build.yml).
2. Open the successful run for the branch you want. Download `focusfone-debug-apk` under Artifacts.
3. Extract the ZIP on your phone. Open `app-debug.apk` and allow installation from that source if prompted. Turn that permission off again after installation.
4. Open Focus Fone. On Android 13+, go to **App info → ⋮ → Allow restricted settings** before enabling the service if Android restricts sideloaded apps. If the menu item is missing, try enabling the service first, dismiss the restriction notice, and return to App info.
5. Tap **Open Accessibility settings** and enable **Focus Fone blocker**. Accessibility access lets a service inspect screen content and perform actions. Enable it only for a build you trust.

You can disable the service or uninstall the app at any time. That choice is yours. Focus Fone has no tamper protection.

Debug builds from different machines or CI runs may have different signing keys. Android can reject an update with a different signature. Uninstalling first erases your setup.

## Friend-approved access

This branch adds temporary access to the standalone app. Set daily windows in local 24-hour time, such as `12:00-12:30, 23:30-00:15`. Each window must last longer than five minutes. Windows cannot overlap. Choose a session length in whole minutes.

Ask your friend to enter a password and tap **Save windows and session length**. The app keeps a random salt and a password hash on the phone. The same password is required to change these settings or request access.

During a window, ask your friend to enter the password and tap **Request access after five minutes**. Both players stay blocked for five minutes. Access ends when the session or window ends, whichever comes first. With a 10-minute session in the first example, requesting at 12:10 allows access from 12:15 to 12:25. Requesting at 12:20 allows access from 12:25 to 12:30. Requests with five minutes or less remaining are rejected.

Saving a schedule, changing the clock or time zone, or disconnecting the service cancels temporary access. Reconnecting starts with blocking enabled. Clearing app data resets setup. There is no password recovery.

## Quote

Enter a quote and tap **Save quote**. When a player is blocked, Focus Fone sends you Home immediately and displays the quote in the center of a black screen for five seconds. Save an empty quote to turn this off.

## Black screen

Save a volume pattern in Focus Fone. For example, `UUDD` means press and release volume up twice, then volume down twice. Add **Focus Fone black screen** from your launcher’s widget picker. Tap the widget to cover the screen. Enter your pattern to exit. Volume buttons work normally again after exit.

The overlay is a visual cover, not a device lock. Android can reserve some keys for other services. If your pattern does not work, turn the display off using the power button to clear the overlay. Disabling the service also clears it.

## If a player is missed

Turn on **Record view IDs (debug)**. Visit the player and return to Focus Fone. Compare the IDs with those from the regular feed. Turn recording off when finished. The app keeps up to 200 unique view IDs per target app on the phone. It does not save captions or messages. Player IDs can change when YouTube or Instagram update. Edit the IDs in [Rules.kt](app/src/main/java/com/focusfone/Rules.kt).

## Android Studio

1. Install Android Studio with support for Android Gradle Plugin 9.4.0, JDK 17, and Android SDK Platform 37.
2. Clone this repository and open its root folder. Install Gradle 9.9.1 locally. This project has no Gradle wrapper.
3. In **Settings → Build, Execution, Deployment → Build Tools → Gradle**, select the local Gradle installation and JDK 17. Sync the project. Kotlin support comes from the Android Gradle Plugin.
4. Select the `app` module and a connected Android device, then run it. For a command-line build, use `gradle :app:assembleDebug`. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

The optional standalone rule check uses the Kotlin command at the top of [RulesCheck.kt](tools/RulesCheck.kt). A phone is required to confirm which view IDs the installed apps expose.
