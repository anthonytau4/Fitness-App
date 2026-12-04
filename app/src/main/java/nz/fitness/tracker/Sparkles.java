package nz.fitness.tracker;

import android.app.NotificationManager;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.SystemClock;
import android.widget.LinearLayout;
import android.widget.Switch;

final class Sparkles {
    static final int WATER = 0, WORKOUT = 1, GOAL = 2;
    private static final int TAP = 3, BACK = 4;
    private static final String TAP_ENABLED = "tap_sounds";
    private static final String ENABLED = "sparkle_sounds";
    private final MainActivity app;
    private final int[] ids = new int[5];
    private final boolean[] loaded = new boolean[5];
    private SoundPool pool;
    private long lastPlayed = -1000;
    private int stream, tapStream;
    private long lastTap = -1000, quietUntil;
    private int pending = -1;
    private long pendingUntil;

    Sparkles(MainActivity app) { this.app = app; }

    private boolean enabled() { return app.p().getBoolean(ENABLED, true); }

    private boolean tapsEnabled() { return app.p().getBoolean(TAP_ENABLED, true); }

    void resume() {
        if (pool != null || (!enabled() && !tapsEnabled())) return;
        try {
            pool = new SoundPool.Builder().setMaxStreams(1).setAudioAttributes(
                new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
            pool.setOnLoadCompleteListener((source, id, status) -> {
                if (source != pool) return;
                for (int i = 0; i < ids.length; i++) if (ids[i] == id) {
                    loaded[i] = status == 0;
                    if (pending == i) {
                        pending = -1;
                        if (loaded[i] && SystemClock.elapsedRealtime() <= pendingUntil) play(i);
                    }
                    break;
                }
            });
            ids[WATER] = pool.load(app, R.raw.sparkle_water, 1);
            ids[WORKOUT] = pool.load(app, R.raw.sparkle_workout, 1);
            ids[GOAL] = pool.load(app, R.raw.sparkle_goal, 1);
            ids[TAP] = pool.load(app, R.raw.sparkle_tap, 1);
            ids[BACK] = pool.load(app, R.raw.sparkle_back, 1);
        } catch (RuntimeException e) { pause(); }
    }

    void pause() {
        pending = -1;
        SoundPool old = pool; pool = null;
        if (old != null) old.release();
        java.util.Arrays.fill(loaded, false);
        java.util.Arrays.fill(ids, 0);
        stream = 0; tapStream = 0; quietUntil = 0;
    }

    private boolean audible() {
        AudioManager audio = app.getSystemService(AudioManager.class);
        if (audio == null || audio.getRingerMode() != AudioManager.RINGER_MODE_NORMAL) return false;
        NotificationManager notices = app.getSystemService(NotificationManager.class);
        int filter = notices == null ? NotificationManager.INTERRUPTION_FILTER_UNKNOWN : notices.getCurrentInterruptionFilter();
        return filter == NotificationManager.INTERRUPTION_FILTER_ALL || filter == NotificationManager.INTERRUPTION_FILTER_UNKNOWN;
    }

    void play(int cue) {
        if (pool == null || !enabled() || !audible()) return;
        long now = SystemClock.elapsedRealtime();
        if (now - lastPlayed < 140) return;
        if (!loaded[cue]) {
            if (ids[cue] > 0) { pending = cue; pendingUntil = now + 300; }
            return;
        }
        if (tapStream != 0) { pool.stop(tapStream); tapStream = 0; }
        if (stream != 0) pool.stop(stream);
        stream = pool.play(ids[cue], .70f, .70f, 1, 0, 1f);
        if (stream != 0) {
            lastPlayed = now;
            quietUntil = now + (cue == WATER ? 275 : 550);
        }
    }

    void tap() { control(TAP); }
    void back() { control(BACK); }

    private void control(int cue) {
        if (pool == null || !tapsEnabled() || !loaded[cue]) return;
        long now = SystemClock.elapsedRealtime();
        if (now < quietUntil || now - lastTap < 70 || !audible()) return;
        float volume = cue == BACK ? .40f : .36f;
        tapStream = pool.play(ids[cue], volume, volume, 0, 0, 1f);
        if (tapStream != 0) lastTap = now;
    }

    void settings(LinearLayout parent) {
        LinearLayout card = app.panel(parent, 0xff645370);
        card.addView(app.text("Sparkle sounds", 17, app.LILAC));
        Switch toggle = app.soundSwitch();
        toggle.setText("Workout, water and goal sounds");
        toggle.setTextColor(app.WHITE);
        toggle.setMinHeight(app.dp(48));
        toggle.setChecked(enabled());
        card.addView(toggle);
        card.addView(app.text("Short sounds while Fitness is open. Your workout reminder sound stays separate.", 14, app.MUTED));
        android.view.View water = app.button(card, "Preview water drop", () -> preview(WATER));
        android.view.View workout = app.button(card, "Preview workout chime", () -> preview(WORKOUT));
        android.view.View goal = app.button(card, "Preview goal sparkle", () -> preview(GOAL));
        for (android.view.View button : new android.view.View[]{water, workout, goal}) button.setEnabled(enabled());
        toggle.setOnCheckedChangeListener((v, checked) -> {
            app.p().edit().putBoolean(ENABLED, checked).apply();
            if (checked) resume();
            else if (!tapsEnabled()) pause();
            else if (pool != null && stream != 0) { pool.stop(stream); stream = 0; quietUntil = 0; }
            for (android.view.View button : new android.view.View[]{water, workout, goal}) button.setEnabled(checked);
        });
        app.space(card, 12);
        Switch taps = app.soundSwitch();
        taps.setText("Tap and Back sounds"); taps.setTextColor(app.WHITE);
        taps.setMinHeight(app.dp(48)); taps.setChecked(tapsEnabled()); card.addView(taps);
        card.addView(app.text("A short click for taps and a softer, lower click for Back. Nothing plays while scrolling or typing.", 14, app.MUTED));
        android.view.View tapExample = app.button(card, "Preview tap sound", () -> previewControl(TAP));
        android.view.View backExample = app.button(card, "Preview Back sound", () -> previewControl(BACK));
        for (android.view.View example : new android.view.View[]{tapExample, backExample}) {
            example.setSoundEffectsEnabled(false);
            example.setEnabled(tapsEnabled());
        }
        taps.setOnCheckedChangeListener((v, checked) -> {
            app.p().edit().putBoolean(TAP_ENABLED, checked).apply();
            if (checked) resume();
            else if (!enabled()) pause();
            else if (pool != null && tapStream != 0) { pool.stop(tapStream); tapStream = 0; }
            tapExample.setEnabled(checked);
            backExample.setEnabled(checked);
        });
    }

    private void previewControl(int cue) {
        if (!audible()) app.toast("Turn off Silent, Vibrate or Do Not Disturb to hear the preview.");
        else control(cue);
    }

    private void preview(int cue) {
        if (!audible()) app.toast("Turn off Silent, Vibrate or Do Not Disturb to hear the preview.");
        else play(cue);
    }
}
