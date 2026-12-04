package nz.fitness.tracker;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.time.ZonedDateTime;

/** Reminders set by the user, never a prediction of hunger, thirst, or inactivity. */
public final class CheckIns extends BroadcastReceiver {
    private static final int MOVE = 0, MEAL = 1, WATER = 2, TEST = 3;
    static final String CHANNEL = "checkins";
    static final String[] NAMES = {"Movement check-in", "Meal check-in", "Water check-in"};
    static final String[] KEYS = {"check_move", "check_meal", "check_water"};
    static final int[] DEFAULTS = {0, 12 * 60 + 30, 15 * 60};
    static final int[] IDLE_CHOICES = {45, 60, 90, 120};
    private static final String ACTION = "nz.fitness.tracker.CHECK_IN";
    private static final long MINUTE = 60_000;

    private static PendingIntent pending(Context c, int kind) {
        return PendingIntent.getBroadcast(c, 960 + kind,
                new Intent(c, CheckIns.class).setAction(ACTION + kind).putExtra("kind", kind),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    static int minutes(SharedPreferences prefs, int kind) {
        return Math.max(0, Math.min(1439, prefs.getInt(KEYS[kind] + "_minute", DEFAULTS[kind])));
    }
    static int idleMinutes(SharedPreferences prefs) {
        int choice = prefs.getInt("check_idle_choice", 2);
        return IDLE_CHOICES[Math.max(0, Math.min(IDLE_CHOICES.length - 1, choice))];
    }
    private static boolean loggedRecently(SharedPreferences prefs, int kind, long now) {
        if (kind == WATER) return CheckInClock.recent(now, prefs.getLong("last_water_at", 0));
        try {
            org.json.JSONArray entries = new org.json.JSONArray(prefs.getString("intake_" + Store.day(), "[]"));
            for (int i = 0; i < entries.length(); i++) {
                org.json.JSONObject entry = entries.optJSONObject(i);
                if (entry != null && CheckInClock.recent(now, entry.optLong("logged_at"))) return true;
            }
        } catch (org.json.JSONException ignored) {}
        return false;
    }
    static void schedule(Context c) {
        SharedPreferences prefs = Store.p(c);
        AlarmManager manager = c.getSystemService(AlarmManager.class);
        if (manager == null) return;
        for (int kind : new int[]{MEAL, WATER}) {
            PendingIntent pi = pending(c, kind);
            manager.cancel(pi);
            if (!prefs.getBoolean(KEYS[kind], false)) continue;
            long at = CheckInClock.next(ZonedDateTime.now(), minutes(prefs, kind)).toInstant().toEpochMilli();
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
        }
    }
    static boolean testLater(Context c) {
        return Reminders.alarm(c, AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + 15_000, pending(c, TEST));
    }
    static void testNow(Context c) {
        Notices.send(c, CHANNEL, 963, "Fitness check-in test",
                "Your movement, meal and water check-ins use this notification channel.");
    }
    static void checkMovement(Context c, long lastMovement, long lastMotionSample) {
        SharedPreferences prefs = Store.p(c);
        ZonedDateTime now = ZonedDateTime.now();
        int hour = now.getHour();
        // No inference if the device was asleep or sensor data stopped arriving.
        long elapsed = SystemClock.elapsedRealtime();
        if (hour < 8 || hour >= 21 || !prefs.getBoolean(KEYS[MOVE], false) ||
                lastMovement <= 0 || lastMotionSample <= 0 || elapsed - lastMotionSample > 30_000L ||
                elapsed - lastMovement < idleMinutes(prefs) * MINUTE ||
                now.toLocalDate().toString().equals(prefs.getString("last_movement_nudge", "")) ||
                !Notices.enabled(c, CHANNEL)) return;
        prefs.edit().putString("last_movement_nudge", now.toLocalDate().toString()).apply();
        Notices.send(c, CHANNEL, 960, "Time for a movement break?",
                "Your phone hasn’t detected movement in a while. If you’ve been sitting, a short walk or stretch is an option.");
    }

    @Override public void onReceive(Context c, Intent i) {
        int kind = i.getIntExtra("kind", -1);
        if (!(ACTION + kind).equals(i.getAction())) return;
        if (kind == TEST) { testNow(c); return; }
        if (kind != MEAL && kind != WATER) return;
        SharedPreferences prefs = Store.p(c);
        ZonedDateTime now = ZonedDateTime.now();
        ZonedDateTime due = now.toLocalDate().atTime(minutes(prefs, kind) / 60, minutes(prefs, kind) % 60)
                .atZone(now.getZone());
        long lag = java.time.Duration.between(due, now).toMinutes();
        if (prefs.getBoolean(KEYS[kind], false) && lag >= 0 && lag <= 180 && !loggedRecently(prefs, kind, now.toInstant().toEpochMilli()) &&
                !Store.day().equals(prefs.getString(KEYS[kind] + "_last", "")) && Notices.enabled(c, CHANNEL)) {
            prefs.edit().putString(KEYS[kind] + "_last", Store.day()).apply();
            Notices.send(c, CHANNEL, 960 + kind, NAMES[kind],
                    kind == MEAL ? "You set this meal reminder. Take a moment to check in with yourself."
                                 : "You set this water reminder. Have some water if you’d like.");
        }
        schedule(c);
    }
}
