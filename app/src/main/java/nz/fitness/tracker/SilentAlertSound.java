package nz.fitness.tracker;

import android.app.NotificationChannel;
import android.app.NotificationChannelGroup;
import android.app.NotificationManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.widget.LinearLayout;
import android.widget.Switch;

final class SilentAlertSound {
    static final String PREF="sound_with_silent_ringer";
    private static final AudioAttributes ATTRIBUTES=new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build();
    private static final Handler MAIN=new Handler(Looper.getMainLooper());
    private static MediaPlayer player;
    private static long lastPlayed=-1;

    private static boolean channelAudible(NotificationManager manager,String name) {
        if(manager==null||!manager.areNotificationsEnabled())return false;
        NotificationChannel channel=manager.getNotificationChannel(name);
        if(channel==null||channel.getImportance()<NotificationManager.IMPORTANCE_DEFAULT||channel.getSound()==null)return false;
        if(Build.VERSION.SDK_INT>=28&&channel.getGroup()!=null){
            NotificationChannelGroup group=manager.getNotificationChannelGroup(channel.getGroup());
            if(group!=null&&group.isBlocked())return false;
        }
        return true;
    }

    static void afterNotification(Context source,String channel) {
        if(!Store.p(source).getBoolean(PREF,false))return;
        final Context c=source.getApplicationContext();
        if(Looper.myLooper()==Looper.getMainLooper())play(c,channel);
        else MAIN.post(()->play(c,channel));
    }

    private static void play(Context c,String channel) {
        AudioManager audio=c.getSystemService(AudioManager.class);
        NotificationManager notices=c.getSystemService(NotificationManager.class);
        if(audio==null||notices==null)return;
        long now=SystemClock.elapsedRealtime();
        try {
            if(!SilentAlertRules.canPlay(Store.p(c).getBoolean(PREF,false),
                    audio.getRingerMode()==AudioManager.RINGER_MODE_SILENT,
                    notices.getCurrentInterruptionFilter()==NotificationManager.INTERRUPTION_FILTER_ALL,
                    channelAudible(notices,channel),audio.getStreamVolume(AudioManager.STREAM_MUSIC)>0
                    &&!audio.isStreamMute(AudioManager.STREAM_MUSIC),
                    audio.getMode()==AudioManager.MODE_NORMAL&&player==null,now,lastPlayed))return;
            MediaPlayer next=MediaPlayer.create(c,R.raw.silent_alert,ATTRIBUTES,audio.generateAudioSessionId());
            if(next==null)return;
            player=next;
            next.setOnCompletionListener(SilentAlertSound::release);
            next.setOnErrorListener((p,what,extra)->{release(p);return true;});
            MAIN.postDelayed(()->release(next),1_300);
            next.setVolume(.55f,.55f);
            next.start();
            lastPlayed=now;
        }catch(RuntimeException ex){release(player);}
    }

    private static void release(MediaPlayer source) {
        if(source==null||source!=player)return;
        player=null;
        source.release();
    }

    // Keep an alarm receiver alive just long enough for the < half-second chime.
    static void finishChime(BroadcastReceiver receiver) {
        if(player==null)return;
        BroadcastReceiver.PendingResult result=receiver.goAsync();
        if(result!=null)MAIN.postDelayed(result::finish,850);
    }

    static void settings(MainActivity a,LinearLayout host) {
        LinearLayout card=a.panel(host,0xff645370);
        card.addView(a.text("Notification sounds",17,a.LILAC));
        Switch toggle=a.soundSwitch();
        toggle.setText("Play alerts in Silent mode");
        toggle.setTextColor(a.WHITE);
        toggle.setMinHeight(a.dp(48));
        toggle.setChecked(a.p().getBoolean(PREF,false));
        card.addView(toggle);
        card.addView(a.text("Plays a short Fitness chime at media volume for allowed notifications. Do Not Disturb, Vibrate and muted notification categories stay quiet.",14,a.MUTED));
        toggle.setOnCheckedChangeListener((view,on)->{
            a.p().edit().putBoolean(PREF,on).apply();
            if(!on)release(player);
        });
        a.button(card,"Send test notification",()->a.testNotice(false));
        a.button(card,"Test in 15 seconds (lock your phone)",()->a.testNotice(true));
    }
}
