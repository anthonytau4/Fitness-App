package nz.fitness.tracker;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class ShakeReminder extends BroadcastReceiver {
    private static final String ACTION = "nz.fitness.tracker.SHAKE_CHECK";
    private static final int ID = 977;
    private static PendingIntent intent(Context c, long due) {
        return PendingIntent.getBroadcast(c, ID, new Intent(c, ShakeReminder.class).setAction(ACTION).putExtra("due", due),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
    static boolean set(Context c, long shake, int minutes) {
        long now = System.currentTimeMillis(), due = now + minutes * 60_000L;
        Store.p(c).edit().putLong("shake_for", shake).putLong("shake_armed", now).putLong("shake_due", due).apply();
        return Reminders.alarm(c, AlarmManager.RTC_WAKEUP, due, intent(c, due));
    }
    static void cancel(Context c) {
        c.getSystemService(AlarmManager.class).cancel(intent(c, 0));
        Store.p(c).edit().remove("shake_for").remove("shake_armed").remove("shake_due").apply();
    }
    @Override public void onReceive(Context c, Intent i) {
        long due = i.getLongExtra("due", 0);
        long elapsed = System.currentTimeMillis() - due;
        if (!ACTION.equals(i.getAction()) || due <= 0 || due != Store.p(c).getLong("shake_due", 0) ||
                elapsed < 0 || elapsed > 3_600_000L) return;
        Notices.send(c, CheckIns.CHANNEL, ID, "Shake check-in", "How are you feeling? Pick your workout based on how you feel.");
    }
}
