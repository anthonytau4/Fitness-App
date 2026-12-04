# Fitness for Android

[Download Fitness-App.apk](https://github.com/anthonytau4/Fitness-App/raw/refs/heads/main/downloads/Fitness-App.apk) for Android 8 or newer. Install v0.4 over the existing GitHub APK to keep your local data. This is a debug-signed APK, not a Play Store release.

## Live steps

1. Open **Fitness → Today’s steps → Start step tracking**.
2. Allow **Physical activity** on Android 10+. Allow notifications if you want the count and Stop button in the notification shade.
3. Carry your phone as you walk. The ring refreshes for each event from Android’s step detector. If the phone only offers a step counter, the total updates in batches.
4. Tap **Stop tracking** from the app or the notification to stop. The total is saved by date. The first cumulative reading establishes a baseline; there is no count for time before tracking started.

A wake-up sensor is preferred where available. On phones that only expose a non-wake-up sensor, updates may be delayed or missed when the phone sleeps. A counter-only batch is recorded on the date of its final step. Tracking may need to be restarted after a reboot or force-stop. No GPS or internet permission is required.

## Also included

- Editable weekly workout schedule, machine weight setup, guided sets and rest timers.
- Workout reminders with a routine shortcut, test notifications, and optional exact-alarm permission.
- Local food log with a calorie ring, seven-day history, and an optional reference you set yourself. Rep targets follow your workout goal, not calorie intake.
- Local workout history, self-reported stamina, profile, and progress photos.

## Build and test

Open in Android Studio with JDK 17, Gradle 8.9, and Android SDK 35. Run `gradle :app:assembleDebug`. A build signed with a different key cannot update the published APK in place. The signing key is not in the repository.

Run the pure Java sensor accounting test:

```sh
javac -d /tmp/fitness-step-tests app/src/main/java/nz/fitness/tracker/StepSession.java tests/StepSessionTest.java
java -cp /tmp/fitness-step-tests nz.fitness.tracker.StepSessionTest
```

On a physical phone, walk 20 counted steps with the app open and repeat after locking your screen. Check that the ring/notification catch up, the daily total persists after reopening, and it no longer increases after Stop.
