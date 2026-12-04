package nz.fitness.tracker;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.SystemClock;

final class WalkingNudge implements SensorEventListener {
    static final String PREF = "walking_nudges", CHANNEL = "walking_nudges";
    static final String ARM = "nz.fitness.tracker.ARM_WALK_NUDGE", OFF = "nz.fitness.tracker.OFF_WALK_NUDGE";
    static final String YES = "nz.fitness.tracker.YES_WALK_NUDGE", NO = "nz.fitness.tracker.NO_WALK_NUDGE";
    static final String ACTIVE = "walk_nudge_active", SENT = "walk_nudge_sent", DECLINED = "walk_nudge_declined";
    static final int ID = 970;
    private static boolean watching;
    private static long latestSignal;
    private static boolean wakeUpSource;
    private final Context context;
    private final SensorManager sensors;
    private final WalkNudgeMath math = new WalkNudgeMath();
    private Sensor source;
    private StepSession session;
    private long lastCheck;
    private boolean notificationsOk;

    WalkingNudge(Context context) {
        this.context = context;
        this.sensors = context.getSystemService(SensorManager.class);
    }

    static boolean watching() { return watching; }

    static boolean granted(Context c) {
        return Build.VERSION.SDK_INT < 29 || c.checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)
                == PackageManager.PERMISSION_GRANTED;
    }

    static void channel(Context c) {
        NotificationChannel channel = new NotificationChannel(CHANNEL, "Walking nudges", NotificationManager.IMPORTANCE_DEFAULT);
        channel.setDescription("Ask before starting step tracking when Fitness detects a sustained walk.");
        c.getSystemService(NotificationManager.class).createNotificationChannel(channel);
    }

    static boolean allowed(Context c) {
        return Store.p(c).getBoolean(PREF, false) && granted(c)
                && Notices.enabled(c, CHANNEL) && Notices.enabled(c, "tracking");
    }

    static void armIfIdle(Context c) {
        if (!allowed(c) || TrackingService.running() || watching()) return;
        try { c.startForegroundService(new Intent(c, TrackingService.class).setAction(ARM)); }
        catch (IllegalStateException | SecurityException ignored) { }
    }

    static boolean supported(Context c) {
        SensorManager sm = c.getSystemService(SensorManager.class);
        return sm != null && (sm.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR, true) != null ||
                sm.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR, false) != null ||
                sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER, true) != null ||
                sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER, false) != null);
    }

    boolean start() {
        if (source != null) return true;
        if (sensors == null || !allowed(context)) return false;
        // Prefer hardware that can report movement even while the phone sleeps.
        for (boolean wake : new boolean[]{true, false}) {
            for (int type : new int[]{Sensor.TYPE_STEP_DETECTOR, Sensor.TYPE_STEP_COUNTER}) {
                Sensor sensor = sensors.getDefaultSensor(type, wake);
                try {
                    if (sensor != null && sensors.registerListener(this, sensor, SensorManager.SENSOR_DELAY_NORMAL, 0)) {
                        source = sensor;
                        session = new StepSession(type == Sensor.TYPE_STEP_DETECTOR, SystemClock.elapsedRealtimeNanos());
                        watching = true; wakeUpSource=sensor.isWakeUpSensor(); latestSignal=0; return true;
                    }
                } catch (SecurityException e) { return false; }
            }
        }
        return false;
    }

    void close() {
        if (source != null) sensors.unregisterListener(this);
        source = null; session = null; watching = false; latestSignal=0; wakeUpSource=false;
        math.clear(); lastCheck = 0; notificationsOk = false;
    }

    static String diagnostic(Context c){
        SharedPreferences p=Store.p(c);
        if(!supported(c))return "No hardware step sensor for walking nudges.";
        if(!p.getBoolean(PREF,false))return "Off. Turn walking nudges on to try it.";
        if(!granted(c))return "Blocked: Physical activity permission is off.";
        if(!Notices.enabled(c,CHANNEL))return "Blocked: Walking nudges notifications are off.";
        if(!Notices.enabled(c,"tracking"))return "Blocked: Live activity notifications are off.";
        if(TrackingService.running())return "Paused: step tracking is already on. Stop counting to try a nudge.";
        if(p.contains("guided"))return "Paused during an active workout.";
        long now=System.currentTimeMillis();
        long wait=WalkNudgeMath.waitMillis(now,p.getLong(SENT,0),p.getLong(DECLINED,0));
        if(WalkNudgeMath.valid(now,p.getLong(ACTIVE,0),p.getLong(ACTIVE,0)))return "A walking prompt is waiting. Check your notifications or Fitness alerts.";
        if(wait>0)return "Waiting before the next nudge · "+((wait+59_999)/60_000)+" min left.";
        if(!watching)return "Not listening yet. Tap Retry walking nudges, then check for the quiet Live activity notice.";
        boolean recent=latestSignal>0&&SystemClock.elapsedRealtime()-latestSignal<30_000L;
        String line=recent?"Listening · recent step signals detected.":"Listening · waiting for steady steps.";
        return wakeUpSource?line:line+" This sensor may report later when the screen is locked.";
    }

    static void retry(Context c){
        Store.p(c).edit().remove(SENT).remove(DECLINED).apply();
        clearPrompt(c);armIfIdle(c);
    }

    static void clearPrompt(Context c) {
        Store.p(c).edit().remove(ACTIVE).apply();
        TabAlerts.removeNotice(c,ID);
        c.getSystemService(NotificationManager.class).cancel(ID);
    }

    static Notification status(Context c) {
        PendingIntent off = PendingIntent.getService(c, ID + 3, new Intent(c, TrackingService.class).setAction(OFF),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
        return new Notification.Builder(c, "tracking").setSmallIcon(R.drawable.fitness_alert)
                .setContentTitle("Fitness · Walking nudges")
                .setContentText("Step counting is off")
                .setContentIntent(Notices.open(c)).setOngoing(true).setShowWhen(false)
                .setOnlyAlertOnce(true).setVisibility(Notification.VISIBILITY_PRIVATE)
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "Turn off nudges", off).build())
                .build();
    }

    @Override public void onSensorChanged(SensorEvent event) {
        if (source != event.sensor || session == null || event.values.length == 0 || TrackingService.running()) return;
        long time = SystemClock.elapsedRealtime();
        if (lastCheck == 0 || time - lastCheck >= 30_000L) {
            lastCheck = time; notificationsOk = allowed(context);
            if (!notificationsOk) {
                close();
                ((TrackingService)context).stopSelf(); return;
            }
        }
        int amount = session.accept(event.timestamp, event.values[0]);
        if(amount>0&&time-event.timestamp/1_000_000L<=35_000L)latestSignal=time;
        SharedPreferences p = Store.p(context);
        if (p.contains("guided")) { math.clear(); return; }
        long now = System.currentTimeMillis();
        if (!WalkNudgeMath.available(now, p.getLong(SENT, 0), p.getLong(DECLINED, 0))) {
            math.clear(); return;
        }
        if (math.sample(event.timestamp / 1_000_000L, time, amount, source.getType() == Sensor.TYPE_STEP_COUNTER)
                && allowed(context)) post(now);
    }

    private void post(long now) {
        SharedPreferences p = Store.p(context);
        String text = "Looks like you’ve been walking. Want to count steps from here?";
        PendingIntent yes = action(YES, ID + 1, now);
        PendingIntent no = action(NO, ID + 2, now);
        Notification n = new Notification.Builder(context, CHANNEL).setSmallIcon(R.drawable.fitness_alert)
                .setColor(AlertCopy.MINT).setSubText("FITNESS · WALKING")
                .setContentTitle("Turn on step tracking?").setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setVisibility(Notification.VISIBILITY_PRIVATE).setCategory(Notification.CATEGORY_REMINDER)
                .setContentIntent(Notices.open(context)).setDeleteIntent(no)
                .setAutoCancel(false).setTimeoutAfter(WalkNudgeMath.EXPIRY)
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_play, "Yeah bruh", yes).build())
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "Nah cuh", no).build())
                .build();
        p.edit().putLong(ACTIVE, now).putLong(SENT, now).apply();
        TabAlerts.notice(context,ID,"Turn on step tracking?",text);
        context.getSystemService(NotificationManager.class).notify(ID, n);
    }

    private PendingIntent action(String action, int code, long now) {
        Intent intent = new Intent(context, WalkingNudgeAction.class).setAction(action).putExtra("token", now);
        return PendingIntent.getBroadcast(context, code, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
}
