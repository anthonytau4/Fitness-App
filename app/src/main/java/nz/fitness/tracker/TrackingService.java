package nz.fitness.tracker;

import android.Manifest;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.os.PowerManager;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public class TrackingService extends Service implements SensorEventListener {
    private static final String STOP = "nz.fitness.tracker.STOP_STEPS";
    static final String RESUME_UPDATE="nz.fitness.tracker.RESUME_AFTER_UPDATE";
    static final String BOOST = "nz.fitness.tracker.BOOST_STEPS";
    private static final int NOTICE_ID = 10;
    private static Sensor activeSensor; // Service and Activity both run on the main thread.
    private final Handler handler = new Handler(Looper.getMainLooper());
    private SensorManager manager;
    private WalkingNudge nudge;
    static void requestStop(Context context) {
        TrackingUpdate.turnOff(context);
        context.startService(new Intent(context, TrackingService.class).setAction(STOP));
    }
    private StepSession session;
    private MotionSteps motionSteps;
    private final UnloggedWalk unlogged=new UnloggedWalk();
    private final Runnable finishWalk=()->{
        if(WalkPrompt.allowed(this))WalkPrompt.post(this,unlogged.finish(SystemClock.elapsedRealtime()));
        else unlogged.clear();
    };
    private Sensor motionSensor;
    private PowerManager.WakeLock boost;
    private long lastMovement, lastMotionSample;
    private float motionX, motionY, motionZ;
    static long boostUntil;
    private final SensorEventListener movementListener = new SensorEventListener() {
        @Override public void onSensorChanged(SensorEvent event) {
            if (event.values.length >= 3) recordMotion(event);
        }
        @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    };
    private String noticeDay;
    private int noticeSteps = -1;
    private long lastNoticeAt;

    static boolean running() { return activeSensor != null; }
    static boolean liveDetector() {
        return running() && activeSensor.getType() == Sensor.TYPE_STEP_DETECTOR;
    }
    static String sourceLabel() {
        if (liveDetector()) return "Live · phone step detector";
        if (running() && activeSensor.getType() == Sensor.TYPE_ACCELEROMETER) return "Live · estimated from phone motion";
        return "Phone step counter · updates in batches";
    }
    static boolean wakesPhone() { return running() && activeSensor.isWakeUpSensor(); }

    private static List<Sensor> candidates(Context context) {
        SensorManager sm = context.getSystemService(SensorManager.class);
        List<Sensor> sensors = new ArrayList<>(4);
        if (sm == null) return sensors;
        for (int type : new int[]{Sensor.TYPE_STEP_DETECTOR, Sensor.TYPE_STEP_COUNTER, Sensor.TYPE_ACCELEROMETER}) {
            for (boolean wake : new boolean[]{true, false}) {
                Sensor sensor = sm.getDefaultSensor(type, wake);
                if (sensor != null && !sensors.contains(sensor)) sensors.add(sensor);
            }
        }
        return sensors;
    }

    static boolean supported(Context context) { return !candidates(context).isEmpty(); }

    @Override public void onCreate() {
        super.onCreate();
        manager = getSystemService(SensorManager.class);
        Notices.channels(this);
        WalkingNudge.channel(this);
        nudge = new WalkingNudge(this);
    }

    @Override public int onStartCommand(Intent intent, int flags, int id) {
        String action = intent == null ? null : intent.getAction();
        if (WalkingNudge.OFF.equals(action)) {
            Store.p(this).edit().putBoolean(WalkingNudge.PREF, false).apply();
            WalkingNudge.clearPrompt(this);
            if (running()) return START_STICKY;
            stopSelf();
            return START_NOT_STICKY;
        }
        boolean stop = STOP.equals(action);
        if (stop) { TrackingUpdate.turnOff(this); resetTracking(); }
        if (RESUME_UPDATE.equals(action) && !TrackingUpdate.pending(this)) {
            if(running()||WalkingNudge.watching())return START_STICKY;
            stopSelf();return START_NOT_STICKY;
        }
        if (WalkingNudge.ARM.equals(action) && running()) return START_STICKY;
        boolean watch = stop || WalkingNudge.ARM.equals(action) ||
                (intent == null && !Store.p(this).getBoolean("tracking", false));
        if (watch) {
            if (!WalkingNudge.allowed(this)) { stopSelf(); return START_NOT_STICKY; }
            try { foreground(WalkingNudge.status(this)); }
            catch (SecurityException ex) { stopSelf(); return START_NOT_STICKY; }
            if (!nudge.start()) { stopSelf(); return START_NOT_STICKY; }
            Store.p(this).edit().putBoolean("tracking", false).remove("tracking_error").apply();
            return START_STICKY;
        }
        try { foreground(notification("Starting step tracking…")); }
        catch (SecurityException ex) { return fail("Allow Physical activity to track steps."); }
        if (Build.VERSION.SDK_INT >= 29 && checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)
                != PackageManager.PERMISSION_GRANTED) {
            return fail("Allow Physical activity to track steps.");
        }
        if (!running()) {
            long started = SystemClock.elapsedRealtimeNanos();
            for (Sensor sensor : candidates(this)) {
                // No deliberate batching. Exactly one sensor can contribute to the daily total.
                int type = sensor.getType();
                int rate = type == Sensor.TYPE_ACCELEROMETER ? 40_000 : SensorManager.SENSOR_DELAY_NORMAL;
                if (manager.registerListener(this, sensor, rate, 0)) {
                    if (type == Sensor.TYPE_ACCELEROMETER) motionSteps = new MotionSteps();
                    else session = new StepSession(type == Sensor.TYPE_STEP_DETECTOR, started);
                    activeSensor = sensor;
                    break;
                }
            }
        }
        if (!running()) return fail("Android couldn’t start a step sensor on this phone.");
        nudge.close();
        WalkingNudge.clearPrompt(this);
        if (intent != null && BOOST.equals(intent.getAction())) enableBoost();
        updateMotionListener();
        Store.p(this).edit().remove("tracking_error").putBoolean("tracking", true)
            .putBoolean(TrackingUpdate.WANTED,true).remove(TrackingUpdate.PENDING).commit();
        noticeSteps = -1;
        updateNotification.run();
        return START_STICKY;
    }

    private void foreground(Notification notice) {
        if (Build.VERSION.SDK_INT >= 34) startForeground(NOTICE_ID, notice, ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH);
        else startForeground(NOTICE_ID, notice);
    }

    private void enableBoost() {
        if (boost == null) {
            boost = getSystemService(PowerManager.class).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK,
                    "nz.fitness.tracker:steps");
            boost.setReferenceCounted(false);
        }
        boost.acquire(7_200_000L);
        boostUntil = SystemClock.elapsedRealtime() + 7_200_000L;
    }

    private void updateMotionListener() {
        if (motionSteps != null) return; // already getting accelerometer readings
        if (Store.p(this).getBoolean(CheckIns.KEYS[0], false)) {
            if (motionSensor != null) return;
            Sensor sensor = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            if (sensor != null && manager.registerListener(movementListener, sensor, 100_000, 0)) {
                motionSensor = sensor;
            }
        } else if (motionSensor != null) {
            manager.unregisterListener(movementListener);
            motionSensor = null;
            lastMovement = lastMotionSample = 0;
        }
    }

    private void recordMotion(SensorEvent event) {
        long time = event.timestamp / 1_000_000L;
        if (time <= lastMotionSample) return;
        float x = event.values[0], y = event.values[1], z = event.values[2];
        if (!Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(z)) return;
        float dx = x - motionX, dy = y - motionY, dz = z - motionZ;
        if (lastMotionSample == 0 || time - lastMotionSample > 30_000L ||
                dx*dx + dy*dy + dz*dz > 0.49f) lastMovement = time;
        lastMotionSample = time;
        motionX += 0.18f * dx;
        motionY += 0.18f * dy;
        motionZ += 0.18f * dz;
    }

    private int fail(String reason) {
        Store.p(this).edit().putString("tracking_error", reason).putBoolean("tracking", false).apply();
        stopSelf();
        return START_NOT_STICKY;
    }

    private Notification notification(String label) {
        Intent stop = new Intent(this, TrackingService.class).setAction(STOP);
        PendingIntent stopIntent = PendingIntent.getService(this, 10, stop,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this, "tracking")
                .setSmallIcon(R.drawable.fitness_alert)
                .setContentTitle("Fitness · Step tracking")
                .setContentText(label)
                .setContentIntent(Notices.open(this))
                .setShowWhen(false)
                .setVisibility(Notification.VISIBILITY_PRIVATE)
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_pause,
                        "Stop", stopIntent).build())
                .build();
    }

    private final Runnable updateNotification = new Runnable() {
        @Override public void run() {
            handler.removeCallbacks(this);
            if (!running()) return;
            updateMotionListener();
            CheckIns.checkMovement(TrackingService.this, lastMovement, lastMotionSample);
            String day = Store.day();
            int steps = Store.steps(TrackingService.this);
            if (steps != noticeSteps || !day.equals(noticeDay)) {
                getSystemService(NotificationManager.class).notify(NOTICE_ID,
                        notification(String.format(java.util.Locale.getDefault(), "%,d steps today", steps)));
                noticeDay = day;
                noticeSteps = steps;
                lastNoticeAt = SystemClock.elapsedRealtime();
            }
            handler.postDelayed(this, 60_000);
        }
    };

    @Override public void onSensorChanged(SensorEvent event) {
        if (event.sensor != activeSensor || event.values.length == 0) return;
        int delta;
        if (motionSteps != null && event.values.length >= 3) {
            recordMotion(event);
            delta = motionSteps.accept(event.timestamp, event.values[0], event.values[1], event.values[2]);
        } else if (session != null) {
            delta = session.accept(event.timestamp, event.values[0]);
        } else return;
        if (delta <= 0) return;
        lastMovement = Math.max(lastMovement, event.timestamp / 1_000_000L);
        long elapsed = SystemClock.elapsedRealtimeNanos();
        long time=event.timestamp/1_000_000L, now=elapsed/1_000_000L;
        if(TravelGpsService.filterSteps(time,delta)){
            handler.removeCallbacks(finishWalk);unlogged.clear();return;
        }
        if(WalkPrompt.allowed(this)&&now-time<35_000L){
            WalkPrompt.post(this,unlogged.finish(now));
            unlogged.add(time,delta,motionSteps!=null);
            if(unlogged.pending()){
                handler.removeCallbacks(finishWalk);
                handler.postDelayed(finishWalk,Math.max(0,unlogged.deadline()-now));
            }
        }else{handler.removeCallbacks(finishWalk);unlogged.clear();}
        // Late detector events are credited to the day of the step, not callback delivery.
        // A counter-only batch has one timestamp: Android doesn't supply individual times.
        String day = StepSession.eventDay(event.timestamp, elapsed, System.currentTimeMillis(),
                ZoneId.systemDefault());
        SharedPreferences prefs = Store.p(this);
        String key = "steps_" + day;
        int previous = prefs.getInt(key, 0);
        int count = (int) Math.min(Integer.MAX_VALUE, (long) previous + delta);
        int goal = Store.goal(this);
        boolean today = day.equals(Store.day());
        boolean goalHit = today && prefs.getBoolean("milestones", true) &&
                previous < goal && count >= goal && !prefs.getBoolean("hit_" + day, false);
        SharedPreferences.Editor edit = prefs.edit().putInt(key, count);
        CardioData.creditSteps(this, prefs, edit, delta, event.timestamp,
                event.sensor.getType() == Sensor.TYPE_STEP_COUNTER);
        int dailyXP = Progression.xpForDay(count);
        String xpKey = "walk_xp_" + day;
        int credited = prefs.contains(xpKey) ? prefs.getInt(xpKey, 0) : Progression.xpForDay(previous);
        if (dailyXP > credited) {
            edit.putInt(xpKey, dailyXP).putInt("walk_xp",
                    Progression.updatedXp(prefs.getInt("walk_xp", 0), credited, count));
        }
        if (goalHit) edit.putBoolean("hit_" + day, true);
        edit.apply();
        if (goalHit) Notices.sendBrief(this, "milestones", 11, AlertCopy.steps(count, goal, java.util.Locale.getDefault()));
        if (today) {
            // Ring updates via preferences immediately; the notification follows within 2 seconds.
            handler.removeCallbacks(updateNotification);
            long wait = Math.max(0, 2_000 - (SystemClock.elapsedRealtime() - lastNoticeAt));
            handler.postDelayed(updateNotification, wait);
        }
    }

    @Override public void onAccuracyChanged(Sensor sensor, int accuracy) {}
    @Override public IBinder onBind(Intent intent) { return null; }

    private void resetTracking() {
        handler.removeCallbacks(updateNotification);
        handler.removeCallbacks(finishWalk);
        stopService(new Intent(this,TravelGpsService.class));
        if (manager != null) {
            manager.unregisterListener(this);
            manager.unregisterListener(movementListener);
        }
        if (boost != null && boost.isHeld()) boost.release();
        boostUntil = 0;
        activeSensor = null;
        session = null;
        motionSensor = null;
        motionSteps = null;
        lastMovement = lastMotionSample = 0;
        motionX = motionY = motionZ = 0;
        unlogged.clear();
        Store.p(this).edit().putBoolean("tracking", false).apply();
    }
    @Override public void onDestroy() {
        nudge.close();
        WalkingNudge.clearPrompt(this);
        resetTracking();
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}
