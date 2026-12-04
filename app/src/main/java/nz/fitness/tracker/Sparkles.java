package nz.fitness.tracker;

import android.app.AlertDialog;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.SoundPool;
import android.os.SystemClock;
import android.widget.LinearLayout;
import android.widget.Switch;
import android.widget.SeekBar;
import android.widget.TextView;

final class Sparkles {
    static final int WATER=0, WORKOUT=1, GOAL=2, SET=3;
    private static final int TAP=4, BACK=5, MENU=6, TAB=7;
    private static final int[] RES={R.raw.sparkle_water,R.raw.sparkle_workout,R.raw.sparkle_goal,R.raw.cue_set,
        R.raw.sparkle_tap,R.raw.sparkle_back,R.raw.cue_menu,R.raw.cue_tab,
        R.raw.silent_alert,R.raw.alert_rest,R.raw.alert_checkin,R.raw.alert_walk,R.raw.alert_achievement};
    private static final String[] LABELS={"Water drop","Workout saved","Goal reached","Set logged",
        "Tap","Back","Open menu","Change tab","Workout reminder","Rest complete","Check-in","Walking prompt","Achievement"};
    private static final String TAP_ENABLED = "tap_sounds";
    private static final String ENABLED = "sparkle_sounds";
    private final MainActivity app;
    private final int[] ids = new int[RES.length];
    private final boolean[] loaded = new boolean[RES.length];
    private SoundPool pool;
    private long lastPlayed = -1000;
    private int stream, tapStream;
    private long lastTap = -1000, quietUntil;
    private int pending = -1;
    private long pendingUntil;

    Sparkles(MainActivity app) { this.app = app; }

    private boolean enabled() { return app.p().getBoolean(ENABLED, true); }

    private boolean tapsEnabled() { return app.p().getBoolean(TAP_ENABLED, true); }

    private boolean appAudio(){return app.p().getBoolean(FitnessAudio.ROUTE,false);}

    void resume() {
        if(pool!=null)return;
        try {
            pool = new SoundPool.Builder().setMaxStreams(1).setAudioAttributes(
                new AudioAttributes.Builder()
                    .setUsage(appAudio()?AudioAttributes.USAGE_MEDIA:AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
            pool.setOnLoadCompleteListener((source, id, status) -> {
                if (source != pool) return;
                for (int i = 0; i < ids.length; i++) if (ids[i] == id) {
                    loaded[i] = status == 0;
                    if (pending == i) {
                        pending = -1;
                        if (loaded[i] && SystemClock.elapsedRealtime() <= pendingUntil) playSample(i);
                    }
                    break;
                }
            });
            for(int i=0;i<RES.length;i++)ids[i]=pool.load(app,RES[i],1);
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
        AudioManager audio=app.getSystemService(AudioManager.class);
        if(audio==null||FitnessAudio.volume(app)<=0)return false;
        int mode=audio.getRingerMode();
        return SoundDesign.interfaceAudible(mode==AudioManager.RINGER_MODE_NORMAL,mode==AudioManager.RINGER_MODE_SILENT,
            appAudio(),FitnessAudio.interruptionsAllowed(app),FitnessAudio.mediaAudible(audio),audio.getMode()==AudioManager.MODE_NORMAL);
    }

    void play(int cue) {
        if(!enabled())return;
        playSample(cue);
    }

    private void playSample(int cue) {
        if(pool==null||!audible())return;
        long now = SystemClock.elapsedRealtime();
        if (now - lastPlayed < 140) return;
        if (!loaded[cue]) {
            if (ids[cue] > 0) { pending = cue; pendingUntil = now + 300; }
            return;
        }
        if (tapStream != 0) { pool.stop(tapStream); tapStream = 0; }
        if (stream != 0) pool.stop(stream);
        float gain=.70f*FitnessAudio.volume(app);
        stream = pool.play(ids[cue],gain,gain,1,0,1f);
        if (stream != 0) {
            lastPlayed = now;
            quietUntil = now + (cue==SET?190:cue==WATER?280:570);
        }
    }

    void tap() { control(TAP); }
    void back() { control(BACK); }
    void menu() { control(MENU); }
    void tab() { control(TAB); }

    private void control(int cue) {
        if (pool == null || !tapsEnabled() || !loaded[cue]) return;
        long now = SystemClock.elapsedRealtime();
        if (now < quietUntil || now - lastTap < 70 || !audible()) return;
        float volume = (cue==BACK?.43f:.39f)*FitnessAudio.volume(app);
        tapStream = pool.play(ids[cue], volume, volume, 0, 0, 1f);
        if (tapStream != 0) lastTap = now;
    }

    private Switch setting(LinearLayout card,String title,boolean checked){
        Switch toggle=app.soundSwitch();
        toggle.setText(title);
        toggle.setTextColor(app.WHITE);
        toggle.setMinHeight(app.dp(48));
        toggle.setChecked(checked);
        card.addView(toggle);
        return toggle;
    }

    void settings(LinearLayout parent) {
        LinearLayout card=app.panel(parent,0xff645370);
        card.addView(app.text("Fitness sound design",19,app.LILAC));
        Switch route=setting(card,"Use app audio (also plays in Silent mode)",appAudio());
        card.addView(app.text("Routes in-app sounds through Media volume. Vibrate and Do Not Disturb stay quiet. Notification sounds have their own switch below.",14,app.MUTED));
        route.setOnCheckedChangeListener((v,on)->{
            app.p().edit().putBoolean(FitnessAudio.ROUTE,on).apply();
            pause();resume();
        });
        Switch taps=setting(card,"Tap, Back and navigation sounds",tapsEnabled());
        taps.setOnCheckedChangeListener((v,on)->{
            app.p().edit().putBoolean(TAP_ENABLED,on).apply();
            if(!on&&pool!=null&&tapStream!=0){pool.stop(tapStream);tapStream=0;}
        });
        Switch events=setting(card,"Workout, water and goal sounds",enabled());
        events.setOnCheckedChangeListener((v,on)->{
            app.p().edit().putBoolean(ENABLED,on).apply();
            if(!on){
                pending=-1;
                if(pool!=null&&stream!=0)pool.stop(stream);
                stream=0;quietUntil=0;
            }
        });
        TextView level=app.text("",14,app.MUTED);
        card.addView(level);
        SeekBar slider=new SeekBar(app);
        slider.setMax(100);
        slider.setProgress(Math.round(FitnessAudio.volume(app)*100));
        updateVolumeLabel(level,slider,slider.getProgress());
        card.addView(slider);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
            public void onStartTrackingTouch(SeekBar bar){}
            public void onStopTrackingTouch(SeekBar bar){}
            public void onProgressChanged(SeekBar bar,int progress,boolean fromUser){
                if(!fromUser)return;
                app.p().edit().putInt(FitnessAudio.VOLUME,progress).apply();
                updateVolumeLabel(level,bar,progress);
                if(pool!=null){
                    float gain=FitnessAudio.volume(app);
                    if(stream!=0)pool.setVolume(stream,gain*.70f,gain*.70f);
                    if(tapStream!=0)pool.setVolume(tapStream,gain*.39f,gain*.39f);
                }
            }
        });
        app.button(card,"Preview sounds  ›",this::previews).setSoundEffectsEnabled(false);
    }

    private void updateVolumeLabel(TextView label,SeekBar slider,int percent){
        label.setText("Fitness sound volume · "+percent+"%");
        slider.setContentDescription("Fitness sound volume");
    }

    private void previews() {
        new AlertDialog.Builder(app).setTitle("Fitness sound library").setItems(LABELS,(dialog,which)->{
            if(!audible()){
                app.toast("Check Fitness volume, Media volume and Do Not Disturb. In Silent mode, turn on Use app audio to preview.");
                return;
            }
            playSample(which);
        }).setNegativeButton("Close",null).show();
    }
}
