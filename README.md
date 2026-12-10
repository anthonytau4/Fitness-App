# Fitness for Android

[Download the previous Fitness-App v0.30 APK](https://github.com/anthonytau4/Fitness-App/raw/refs/heads/main/downloads/Fitness-App.apk) for Android 8 or newer. Install v0.30 over the existing GitHub APK to keep your local data. This is a debug-signed APK, not a Play Store release.

## The Fitness menu

- **Health** groups daily rings, live steps, water, sleep, food and protein.
- **Strength** puts guided routines, machine weights and manual logs together.
- **Stamina** puts walking, running, line dancing, mobility and your own stamina check-ins together.
- **Program in food** plans meals or snacks by date and time. Tap **Log as eaten** when ready; calories and protein are optional for these entries. A plan is separate from the food log and doesn’t send reminders.
- **Focus** offers a silent 2-, 5- or 10-minute meditation timer with pause and resume. Finished sessions are only added to History when you save them. It doesn’t rate mood or mental health.

The home follows the reference layout: a compact name/avatar strip above dark stacked cards, with their progress rings at right and an inset status row beneath. Sections in display order are Strength, Stamina, Focus, Health and Program in food. Each card has a short guide underneath. Completed-workout messages only appear for saved sessions from that day. The arcs reflect earned levels or the daily step goal. Fitness, Schedule and Food are quick tabs. Tap **‹ Back** in the header to return to the previous screen; the hamburger menu remains on the left. Open the hamburger menu anywhere to reach Activity trends, History, Progress photos, Profile, Walking nudge settings or Settings. The menu button gets a pink dot for unread History or Settings alerts. The separate Activity trends page no longer shares a route with Android permission setup.

## Today and activity trends

The [Samsung Health NZ overview](https://www.samsung.com/nz/apps/samsung-health/) inspired the daily overview, quick trackers and multi-day reports. Fitness keeps its own dark pastel style, existing training tools and original notification copy. It does not connect to Samsung Health, read wearables or compute a medical or biometric score.

- **Fitness → Health → Daily activity** has live step, logged workout time and optional water goals. Workout time comes only from durations saved in the workout log; it is not an estimate of total daily activity. Change your own goals at any time.
- **Quick log** adds 250 mL of water or a manual sleep duration. Sleep is assigned to the day you woke. History stays on the phone; no permission or account is added.
- **View activity trends** shows 7- or 28-day charts for steps, workout time, water, sleep and protein. Browse each day, correct its water or sleep total, or open the full workout log. Average values use only recorded days; a missing record isn’t counted as a zero.

## Notifications in Silent mode

Under **Settings → Notification sounds**, turn on **Play alerts in Silent mode**. This is off by default. When the ringer is Silent, Fitness can play a distinct, built-in tone through media volume for delivered workout, check-in, achievement and walking notifications. It stays quiet during Do Not Disturb, Vibrate, calls, muted media, and for blocked or silent notification categories. Ongoing tracking stays quiet. With the ringer on, Android uses your normal notification sound. This doesn’t change system volume or in-app tap sounds.

Use **Send test notification** or **Test in 15 seconds (lock your phone)** to check your device. Keep Media volume above zero and Workout reminders set to allow sound. Android can delay background alarms.

## Fitness sound design

Under **Settings → Fitness sound design**, enable **Use app audio (also plays in Silent mode)** to hear in-app cues through Media volume, even with the ringer silenced. It's off by default. Vibrate, Do Not Disturb and calls stay quiet. **Play alerts in Silent mode** is separate and keeps its existing setting. The Fitness volume slider affects app sounds and Silent-mode alerts, not Android's normal notification sounds.

The original sound library pairs short navigation clicks with separate water, set, workout and goal cues. Silent-mode notifications distinguish workout reminders, rest timers, check-ins, walking and achievements. **Preview sounds** auditions each cue. Tap/Back and event sounds have independent toggles. Focus remains a silent timer; no sounds play on typing or scrolling. The WAVs can be regenerated with `python3 tools/generate_sparkles.py`.

## Overall score

The home score is today’s average progress toward the step goal, logged workout-minute goal, and the optional water goal. Each goal is capped at 100%; an unset water goal isn’t counted. Tap the score to see the breakdown. It doesn’t grade health, sleep, meals or rest and has no effect on walking XP or unlocks.

## Sleep and recovery

In **Health → Sleep & recovery**, use the 15-minute sleep slider and optional rested slider. You can also enter bedtime and wake time to estimate time in bed across midnight, then adjust for time awake. Sleep belongs to the day you woke; earlier entries remain editable in Trends. Entries stay on-device and are self-reported, not inferred from sensors. The rest suggestion uses the entered duration, recent short nights and how you said you felt; it never grades your health, changes a workout or advances your level. It also appears alongside the separate pre-workout exhaustion check. [CDC sleep guidance](https://www.cdc.gov/sleep/about/) distinguishes sleep duration from how rested you feel; the app’s training suggestions are optional, not medical advice.

The Walking level and +100-step challenges are earned through tracked steps. The daily step target picker offers the starter target and the highest earned target; any previously set custom target stays until you choose to replace it. Water/workout references, the sleep log and the rested slider do not grant XP.

## In-app tab alerts

A small pink dot marks new alerts on the bottom tabs. Open the tab to clear its dot, then tap **Alerts** to see recent messages. Walking prompts, step goals and rest timers show on **Fitness**; workout reminders on **Schedule**; meals, water and shake reminders on **Food**; workout saves on **History**; and test notices on **Settings**. Alerts stay on the phone until they expire and don’t change Android’s notification or sound settings. Walking nudges still need Android notifications to be allowed.

## Walking nudges when step tracking is off

Turn on **Menu → Walking nudge settings → Turn on walking nudges** and allow Physical activity and notifications. While step counting is off, a quiet Live activity notification lets you know Fitness is checking for sustained footsteps in the background. It uses a hardware step sensor, no GPS or accelerometer fallback, and saves no steps or route. A sustained walk of roughly 40 seconds or more can trigger **Turn on step tracking?** Expand the notification to find **Yeah bruh** (count from now on) or **Nah cuh** (snooze for eight hours). Unanswered prompts expire after ten minutes and are spaced at least four hours apart.

Open **Walking nudge settings** to see if the detector is listening, blocked, or waiting between nudges. **Retry walking nudges** clears the wait. Use either test button to check the Android notification channel without changing tracking or snoozing anything. The lock-screen test can be late if Android can’t deliver the alarm exactly.

The walking detector pauses while step counting runs and resumes when you tap Stop with nudges enabled. After a force-stop or reboot, open Fitness to re-arm nudges. Phones without a hardware step sensor cannot use this feature, and devices that pause non-wakeup sensors or stop background apps can delay or miss prompts. This is separate from **Add to stamina?**, which asks about a walk detected while step counting was already on.

## Live steps

1. Open **Fitness → Health → Daily activity → Start step tracking**.
2. Allow **Physical activity** on Android 10+. Allow notifications if you want the count and Stop button in the notification shade.
3. Carry your phone as you walk. The ring refreshes for each event from Android’s step detector. If the phone only offers a step counter, the total updates in batches.
4. Tap **Stop tracking** from the app or the notification to stop. The total is saved by date. The first cumulative reading establishes a baseline; there is no count for time before tracking started.

When there is no Android step sensor, the phone accelerometer estimates steps from rhythmic motion. Brief walks and some strides may be missed, and shaking the phone can cause false readings. A wake-up sensor is preferred where available. On phones that only expose a non-wake-up sensor, updates may be delayed or missed when the phone sleeps. A counter-only batch is recorded on the date of its final step. The tracking service is configured to keep running after a Recents swipe on standard Android; some manufacturers still stop it. After an in-place update, Fitness restores tracking only if it was on. If the phone blocks the restart, open Fitness to retry or use **Health → Resume step tracking**. It keeps recorded steps and does not guess steps taken during installation. A deliberate Stop stays off across updates. After a normal reboot or force-stop, start tracking again as needed. Settings offers a two-hour screen-off boost that uses more battery. No GPS or internet permission is required.

## Walking levels and machine memory

Walking earns up to six XP per day, with at least five days of walking to reach each level. Higher levels unlock optional +100-step challenges. Your step goal changes only if you accept. Start with **Train a machine**, or use your regular workout. An unknown machine weight prompts for kilograms, and an actual logged weight is remembered per exercise. Reps stay editable: optional extra reps unlock only after walking levels and several separate days of comfortable sets on the same machine at the same weight. Weight never increases automatically.

## Check-ins

Opt in under **Settings → Check-ins and test alerts**. Pick local meal and water times and test the notification immediately or after 15 seconds. Recent food or water logs quiet the corresponding reminder. Movement reminders only use recent phone sensor readings, while tracking and during daytime, and may be delayed when the phone sleeps. A still phone does not mean you were still. The app cannot detect actual hunger, hydration or health needs.

## Correct or backfill protein entries

Open **Food → Daily protein → Protein log: edit or backfill** and choose the date. Edit an individual meal, snack or shake to update the day’s total without adding a duplicate. The original date and time stay put and a shake’s existing check-in timer doesn’t restart. To log something you missed, pick the past date first, then tap **Log a meal or snack** or **Log a protein shake**. A backfilled shake counts toward the selected date, not toward today or the current shake timer.

The **Recent protein trend** line graph is available in the protein log and in **Activity trends → Protein**. Choose **3 hours**, **24 hours**, **7 days** or **1 month**. Short ranges show cumulative timed entries; longer ranges show daily totals with gaps for missing days. Entries backfilled without a time count only in the daily ranges.

## Protein shakes and pre-workout check

Log a shake from Fitness or Food. Enter protein per serving and servings taken (fractions are accepted); add calories only if known. The app estimates total protein from your entries and tracks time since the last shake. Optional 15-, 30-, or 60-minute alerts are check-ins, not digestion estimates or a go-ahead to train. Check-in alerts use the Daily check-ins notification channel.

Before starting a workout, enter exhaustion from 0 to 10 and optionally note feeling full or uncomfortable. You can choose a lighter plan with fewer sets and reps or less time. At high exhaustion or discomfort the app offers to pause or swap to gentle mobility. Protein grams, calories, and time since a shake do not prescribe workouts or increase weights. The Fitness dashboard styling carries through the Food, workout and other screens.

## Workout calendar and line dancing

Open **Schedule** for an appointment-style day timeline with a local-time Now line and a week strip. Tap an empty slot or **+ Workout**, then select Arms, Legs, Chest, Balanced, Run, Walk or Dancing. Set a date, start time and duration, with optional notes, a weekly repeat and a start reminder. Tap saved blocks to start, edit or delete. The Agenda button shows seven days. Old weekly workouts are imported as repeating blocks when upgrading. Calendar items remain on the phone. Appearance and actions are inspired by [Goldie’s appointment flow](https://support.heygoldie.com/en/articles/324331-how-do-i-create-an-appointment), with no Goldie connection.

Start a Dancing workout to open the live elapsed timer and dance tally. Use **+1 dance** as you go, or enter your final count after **End workout**. A personal target is optional; the summary shows how the count compares to your target, not a judgement of whether you exercised enough. Saved sessions appear in History.

## Smart Plan, daily protein and live cardio

Under **Schedule → Smart plan**, choose your available days, time, training mix, and workout-day target. Fitness fills open days in a rolling four-week calendar, uses local workout history and checked-in exhaustion as context, and keeps manual bookings. You can opt into start alerts with **Start workout** and **Skip today**. Editable auto blocks become manual blocks; skipped days are not filled again. The plan refreshes when the app opens, when training is logged, and through an Android background alarm subject to OS restrictions. Default starter blocks can optionally be replaced.

**Food → Daily protein** totals entered grams across meals, snacks, and shakes, with a seven-day log and an optional target you choose. It does not prescribe intake or change workouts.

**Run** or **Walk** asks about your usual frequency and session length, then offers a **duration** or **steps** goal. During the workout you'll see elapsed time, steps and cadence. Precise GPS is optional and provides live speed and sampled distance; it asks for location only when enabled. GPS gaps are not extrapolated and no route coordinates are saved. In History, open the workout to review speed and cadence charts or attach a local photo. The [CDC talk test](https://www.cdc.gov/physical-activity-basics/measuring/) informs optional effort feedback. Speed is not a medical judgement.

## Workout heads-ups and custom sounds

Workouts with reminders enabled send a heads-up 15 minutes before their start time, plus an at-start reminder. Turn either timing off under **Settings**. Smart Plan and manually booked workouts use the same controls. The heads-up shows the actual start time and is dropped if Android delivers it too late. Exact delivery depends on Android’s alarm permission and system settings.

Open **Settings → Workout reminder sound** to choose a sound for the Fitness workout notification channel without changing the phone’s default. On Android 10+ you can import an audio file (up to 6 MB) or add the optional Fitness Three Dot Chime to Android’s notification sounds, then select it under **Sound**. **Play it with a test heads-up** sends a test through the same channel. The choice also applies to rest-timer alerts. The system controls sound, volume, and Do Not Disturb.

## First-open permissions

On the first launch after installing this update, the app offers notifications, physical activity, precise GPS and exact alarms in one setup screen. Choose **Ask for all permissions** to open the applicable Android prompts one at a time, choose individual items, or skip. Already-granted permissions are not requested again. You can reopen the screen under **Settings → Permission setup**.

Granting access does not start GPS or step tracking. Android controls which dialogs appear, and exact alarms use the system’s separate Alarms & reminders screen when required. Photos and imported sounds still use Android’s file picker only when you ask to add a file.

## Fitness briefings

Workout reminders, recovery timers, step milestones and optional check-ins use short, category-first copy inspired by the GTA VI fitness phone’s workout windows. The wording, three-dot icon and optional **Workout Ping** are original; no game artwork or audio is included. Scheduling, notification channels and existing sound choices stay unchanged. See **Settings → Preview Fitness alerts** or add the ping under **Workout reminder sound** on Android 10+.

## Travel filter and unlogged walks

Under **Settings → Travel & walking**, turn on the optional travel filter and allow precise location. It uses recent GPS speed plus step timing while step tracking is running. It temporarily pauses step credit during probable vehicle-like travel and resumes when foot motion returns or the evidence expires. It can miss slow vehicles or group fast cycling with other fast travel. No route or coordinates are saved, and it cannot determine whether you are on a road or a footpath. GPS may use extra battery.

The same page lets you turn unlogged walk prompts off. When step tracking sees sustained walking-like motion outside an active workout, **Add to stamina?** offers to log a walk once a day after the movement ends. You can confirm the walk and optionally record how you felt; daily steps aren’t counted twice. Sensor availability and Android's background restrictions can delay or prevent detection.

## Also included

- Editable weekly workout schedule, machine weight setup, guided sets and rest timers.
- Workout reminders with a routine shortcut, test notifications, and optional exact-alarm permission.
- Local food log with a calorie ring, seven-day history, and an optional reference you set yourself. Rep targets follow your workout goal, not calorie intake.
- Local workout history, self-reported stamina, profile, and progress photos.

## Daily nutrition and meal photos (v0.31)

**Health → Today’s nutrition** shows calories and protein together. Log a meal manually, choose a photo, or take one using Android’s camera app. Recognition runs offline using [Google’s AIY Food Classifier](https://www.kaggle.com/models/google/aiy/tfLite/vision-classifier-food-v1/1). The app uses the selected photo only for that draft and doesn’t send or copy it into your food log.

The model suggests possible dishes, not serving weights. Confirm the dish and choose or enter a rough weight. Supported foods use rounded typical nutrition values, informed by [USDA FoodData Central](https://fdc.nal.usda.gov/), not verified values for the pictured recipe. Oils, sauces, and mixed plates can throw the estimate off. The numbers stay editable, no totals change until you save, and unknown foods can be logged manually. Use **Choose day** to review or correct past entries. Existing food, shake, and activity data share the same storage as before.

## Build and test

The first Gradle build fetches and verifies the pinned model automatically. To stage it separately, run `bash tools/install-food-model.sh`. The APK bundles it for use without a connection.

Open in Android Studio with JDK 17, Gradle 8.9, and Android SDK 35. Run `gradle :app:assembleDebug`. A build signed with a different key cannot update the published APK in place. The signing key is not in the repository.

Run the pure Java sensor accounting test:

```sh
javac -d /tmp/fitness-step-tests app/src/main/java/nz/fitness/tracker/{StepSession,TrackingUpdateRules,MotionSteps,Progression,TrainingCoach,CheckInClock,ShakeMath,WorkoutReadiness,WorkoutSlot,SmartWeek,CardioMath,ProteinMath,ProteinSeries,SilentAlertRules,SoundDesign,WorkoutAlert,FitnessChime,PermissionQueue,AlertCopy,TravelMode,UnloggedWalk,WellnessMath,SparkleGoals,WalkNudgeMath,TabAlertRules,FitnessRoutes,FocusClock,SleepRecovery,HomeStatus,MealPlanRules,DailyScore,BackTrail}.java tests/*Test.java
java -cp /tmp/fitness-step-tests nz.fitness.tracker.StepSessionTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.ProgressionTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.ReadinessTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.WorkoutSlotTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.SmartFitnessTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.WorkoutAlertTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.PermissionQueueTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.AlertCopyTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.TravelWalkTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.WellnessMathTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.SparkleGoalsTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.WalkNudgeMathTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.TabAlertRulesTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.FitnessRoutesTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.SleepRecoveryTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.HomeStatusTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.MealPlanRulesTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.DailyScoreTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.BackTrailTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.ProteinLogTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.ProteinSeriesTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.SilentAlertRulesTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.SoundDesignTest
java -cp /tmp/fitness-step-tests nz.fitness.tracker.TrackingUpdateRulesTest
```

On a physical phone, walk 20 counted steps with the app open and repeat after locking your screen. Check that the ring/notification catch up, the daily total persists after reopening, and it no longer increases after Stop.

### v0.32: Your reps and sleep history
Guided strength suggestions use logged reps at the working weight for each machine. The next set can ease down after a harder set. A lighter session does not overwrite the normal-session rep baseline, and the app never increases your working weight. Health now labels sleep by hours, no rating required, and shows an editable seven-day history and average based only on logged nights. The duration labels use the [NHLBI adult sleep reference](https://www.nhlbi.nih.gov/health/sleep/how-much-sleep); they do not infer sleep quality.
