### [Focus Fone – Phase 1 Blocker] 2026-12-06 — Phase 1 / Step 1 — partial
- What changed: Started Phase 1. Inspected the project snapshot supplied as an archive. Initialized this logbook because no LOGBOOK.md existed in the supplied repository snapshot.
- Issue: #3
- Decisions locked in: Keep the native Kotlin implementation, zero dependencies, and the Phase 1 scope. Detection rules remain centralized in Rules.kt.
- Open / follow-ups: Implement the AccessibilityService, setup screen, debug view-ID recorder, and a non-Android rule check. Then inspect CI results and request physical-device verification.

### [Focus Fone – Phase 1 Blocker] 2026-12-06 — Phase 1 / Step 2 — partial
- What changed: Added BlockerService, centralized Rules, target-app accessibility configuration, setup/debug screen, manifest service registration, and a standalone detection-rule check.
- Issue: #3
- Decisions locked in: Keep the three initial view-ID guesses provisional. Debug recording is limited to the last 200 unique IDs per target package. No additional apps, dependencies, or Phase 2/3 behavior.
- Open / follow-ups: GitHub Actions debug APK build; collect real-device view IDs; tune Rules.kt; verify Shorts/Reels blocking and normal-feed behavior on a physical device.

### [FOCUS FONE] 2026-12-23 — Phase 0 / Step 0 — blocked
- What changed: Reviewed the proposed architecture and established the working procedure. No files changed.
- Issue: None.
- Decisions locked in: Focus Fone naming, Git-only repository access, user-managed GitHub writes, minimal GitHub text, existing stack, and four-phase scope.
- Open / follow-ups: Await repository access, confirm unblock duration and window configuration, inspect existing code, and append this entry to `LOGBOOK.md` once accessible.

### [FOCUS FONE] 2026-12-23 — Phase 1 / Step 1 — partial
- What changed: Inspected all four branches, restored the issue link in PR #4, and limited blocking to visible players in the active app. Full node scans are debug-only.
- Issue: #5
- Decisions locked in: For this project the assistant handles GitHub writes. Seven new commits are planned across #5 through #9. Keep the logbook local at the end.
- Open / follow-ups: Implement protected access and documentation. Verify the final build and player IDs on the phone.

### [FOCUS FONE] 2026-12-23 — Phase 2 / Step 1 — partial
- What changed: Added daily window setup and password verification. The password is never saved as text.
- Issue: #6
- Decisions locked in: Use Android platform cryptography off the UI thread and require the existing password to edit windows.
- Open / follow-ups: Apply the delay and expiry to both players.

### [FOCUS FONE] 2026-12-23 — Phase 2 / Step 2 — partial
- What changed: Added password-authorized requests, the five-minute wait, expiry while watching, and standalone checks for timing, matching, and daily windows.
- Issue: #6
- Decisions locked in: Temporary access ends at the current window boundary. Service disconnection, a clock change, or a schedule edit cancels it.
- Open / follow-ups: Document setup and check the final APK on the phone.
- What changed: Separated standalone setup documentation from the original friend-enabled drafts. The earlier blocker-only build passed Actions.
- Issue: #7
- Decisions locked in: The standalone version includes blocking, the quote, and the widget. Passwords, daily windows, a five-minute delay, and configurable session length belong on a separate branch.
- Open / follow-ups: Bring the widget and quote into the standalone build and verify that APK.

### [FOCUS FONE] 2026-12-23 — Phase 3 / Step 1 — partial
- What changed: Moved the widget and volume pattern onto the standalone branch without password or scheduling code.
- Issue: #9
- Decisions locked in: Volume filtering runs only while the widget cover is active. Turning the screen off clears the cover as a recovery measure.
- Open / follow-ups: Add the five-second centered quote and verify the standalone APK.

### [FOCUS FONE] 2026-12-23 — Phase 3 / Step 2 — partial
- What changed: Added a centered white quote on black for five seconds after Home. Saving an empty quote turns the overlay off.
- Issue: #8
- Decisions locked in: The quote uses the existing accessibility overlay and leaves volume keys alone. The standalone build contains no friend controls.
- Open / follow-ups: Verify the standalone APK on the phone and finish the friend branch separately.

### [FOCUS FONE] 2026-12-23 — Phase 2 / Step 3 — partial
- What changed: Added password-protected session length to the separate friend version and incorporated the standalone quote and widget.
- Issue: #6
- Decisions locked in: Start after five minutes and stop at the earlier of session expiry or window close. Keep this branch separate from main.
- Open / follow-ups: Verify both APKs, complete the phone checks, and keep the final logbook local.
