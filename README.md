# Fitness — native Android app project (v0.2)
Native Android Java project, with the supplied three-dot motion-trail icon and a dark fitness interface. **This is source code, not a compiled APK.** Android SDK/Gradle binaries were not available, and network downloads failed. Java syntax was checked for parser errors and XML was parsed; Android API compilation and device tests are outstanding.

## Build an installable debug APK
- Open the project folder in Android Studio, install Android SDK Platform 35, and sync Gradle (Android Gradle Plugin 8.7.3, JDK 17, Gradle 8.9).
- Build APK(s) in the Build menu, or run `gradle :app:assembleDebug`.
- Output: `app/build/outputs/apk/debug/app-debug.apk`. Gradle signs the debug APK automatically.
- Alternative: put the project contents (including hidden `.github`) in a new private GitHub repository. The included Actions workflow `Build Android APK` runs on push or manually. After a successful run, download the `Fitness-APK` artifact from that run and extract the APK. This workflow has not been run here. No GitHub repository has been created or modified.

## Implemented in source
- Local profile name, circular photo, private progress pictures, and edit settings.
- First-launch 26-exercise optional working-weight calibration (kg), with editable saved values and last actual weight carried forward. No guessed maximum loads.
- Editable weekly schedule, full-body default and rest days, chest/triceps, back/biceps, legs/core, shoulders/arms, cardio, dancing, focus and mobility templates.
- Workout preview and set-by-set player (2 sets of 10 as conservative example targets), actual repetitions and kg, skip set, 90-second rest countdown, rest adjustment and skip, resume later and partial session saving. Timed activities have a 10-minute countdown and manual duration log. No automatic rep detection.
- Saved session state, local workout records, manual stamina, simple logged-session-based fitness progression.
- Step counter/detector using Android health foreground service, daily counts and milestones. Tracking starts by explicit user action.
- Android reminder notifications with Start Workout deep link, test notification, optional exact-alarm settings, rest-complete alarms, weekly reminder rescheduling after reboot/time changes. Permission denial is handled for steps/notifications; exact timing depends on OS and permission.
- Offline storage: SharedPreferences and internal photo files; no internet permission.

## Limitations and remaining tests
- No Android SDK compilation or physical-device test has been performed. The workflow is a build recipe, not a verified build.
- Android can delay notifications, particularly inexact alarms or when battery restrictions are enabled; force-stop disables work. Rest timer uses stored wall-clock deadlines, so changing the device clock may alter timing. Reboot restores weekly reminders but not outstanding rest alarms. The timer itself resumes from the saved deadline on opening the app.
- A supported step sensor and activity permission are required. Updates may be batched; first reading is baseline. No historical backfill; a daily boundary may lose steps between samples. Tracking may need manual restart after reboot. No GPS, Health Connect, sleep, heart rate, or calorie tracking in this version.
- Profile photo is centre-cropped. No crop editor, advanced plan optimizer, custom exercise ordering, automatic weight increases, snooze action, or complete nutrition database yet. Some features from the previous master specification are therefore not implemented.
- Starter routines and repetition targets are illustrative, not individualized medical advice; use light comfortable loads and stop for pain. Progress levels are game mechanics, not medical scores.

## Physical device checklist
1. Fresh install: complete or skip initial calibration, reopen and edit weights, import profile photo; verify persistence.
2. Grant and deny permissions; start step tracking, walk a counted 100-step route and repeat with screen locked. Check actual count, daily milestone and tracking stop.
3. Set a workout reminder a few minutes ahead; lock screen, tap Start Workout, verify correct day routine. Test exact alarm permission and denial.
4. Complete a set with changed reps/load, verify rest starts, adjust rest and lock screen; confirm rest notification and next set. Resume after process recreation. Test skip, partial save and completed summary.
5. Verify weekly changes, reboot, daylight savings, notification toggle, and no fabricated stats. Check Samsung Android screen sizes and edge-to-edge behavior.

## Direct Android download

Download [Fitness-App.apk](https://github.com/anthonytau4/Fitness-App/raw/refs/heads/main/downloads/Fitness-App.apk) directly. This APK was built with Android SDK 35 and its signature was verified. The build workflow is present for future builds. This is a debug-signed build for Android 8.0 or newer. The repository contains source files, not a source ZIP.

## Version 0.3

- Food log records meals and calories on-device, with a seven-day view and an optional reference you set yourself.
- Rep coach sets a starting range by training goal. Calories never change rep targets.
- Settings can send a test workout reminder immediately or after 15 seconds so you can lock the phone. Inexact reminders may arrive late.
