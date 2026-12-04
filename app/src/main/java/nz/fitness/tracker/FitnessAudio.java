package nz.fitness.tracker;

import android.app.NotificationManager;
import android.content.Context;
import android.media.AudioManager;

final class FitnessAudio {
    static final String ROUTE="fitness_app_audio";
    static final String VOLUME="fitness_sound_volume";

    static float volume(Context c){return SoundDesign.volume(Store.p(c).getInt(VOLUME,75));}
    static boolean mediaAudible(AudioManager a){
        return a.getStreamVolume(AudioManager.STREAM_MUSIC)>0&&!a.isStreamMute(AudioManager.STREAM_MUSIC);
    }
    static boolean interruptionsAllowed(Context c){
        NotificationManager n=c.getSystemService(NotificationManager.class);
        return n!=null&&n.getCurrentInterruptionFilter()==NotificationManager.INTERRUPTION_FILTER_ALL;
    }
    static int alertResource(int cue) {
        return switch(cue) {
            case SoundDesign.WORKOUT_ALERT -> R.raw.silent_alert;
            case SoundDesign.REST_ALERT -> R.raw.alert_rest;
            case SoundDesign.WALK_ALERT -> R.raw.alert_walk;
            case SoundDesign.ACHIEVEMENT -> R.raw.alert_achievement;
            default -> R.raw.alert_checkin;
        };
    }
}
