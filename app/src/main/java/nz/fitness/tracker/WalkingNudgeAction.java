package nz.fitness.tracker;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** Only the two immutable notification actions can reach this receiver. */
public final class WalkingNudgeAction extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        String action=intent.getAction();
        if(WalkingNudgePreview.FIRE.equals(action)||WalkingNudgePreview.CLOSE.equals(action)){
            WalkingNudgePreview.receive(context,intent);
            if(WalkingNudgePreview.FIRE.equals(action))SilentAlertSound.finishChime(this);
            return;
        }
        choose(context, action, intent.getLongExtra("token", 0));
        SilentAlertSound.finishChime(this);
    }

    static void choose(Context context, String action, long token) {
        SharedPreferences p = Store.p(context);
        long now = System.currentTimeMillis();
        if (!WalkNudgeMath.valid(now, token, p.getLong(WalkingNudge.ACTIVE, 0))) return;
        if (WalkingNudge.NO.equals(action)) {
            p.edit().putLong(WalkingNudge.DECLINED, now).apply();
            WalkingNudge.clearPrompt(context);
        } else if (WalkingNudge.YES.equals(action) && WalkingNudge.allowed(context)) {
            WalkingNudge.clearPrompt(context);
            if (TrackingService.running()) return;
            try { context.startForegroundService(new Intent(context, TrackingService.class)); }
            catch (IllegalStateException | SecurityException e) {
                Notices.send(context, WalkingNudge.CHANNEL, WalkingNudge.ID,
                        "Step tracking didn’t start", "Open Fitness and tap Start step tracking.");
            }
        }
    }
}
