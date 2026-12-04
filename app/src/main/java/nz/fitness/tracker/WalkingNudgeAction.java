package nz.fitness.tracker;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/** Only the two immutable notification actions can reach this receiver. */
public final class WalkingNudgeAction extends BroadcastReceiver {
    @Override public void onReceive(Context context, Intent intent) {
        SharedPreferences p = Store.p(context);
        long now = System.currentTimeMillis();
        if (!WalkNudgeMath.valid(now, intent.getLongExtra("token", 0), p.getLong(WalkingNudge.ACTIVE, 0))) return;
        if (WalkingNudge.NO.equals(intent.getAction())) {
            p.edit().putLong(WalkingNudge.DECLINED, now).apply();
            WalkingNudge.clearPrompt(context);
        } else if (WalkingNudge.YES.equals(intent.getAction()) && WalkingNudge.allowed(context)) {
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
