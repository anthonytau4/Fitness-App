package nz.fitness.tracker;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.SystemClock;

final class WalkingNudgePreview {
    static final String FIRE="nz.fitness.tracker.WALK_NUDGE_PREVIEW";
    static final String CLOSE="nz.fitness.tracker.CLOSE_WALK_NUDGE_PREVIEW";
    static final int ID=979;
    private WalkingNudgePreview() {}

    static boolean later(Context c){
        long due=SystemClock.elapsedRealtime()+15_000L;
        return Reminders.alarm(c,AlarmManager.ELAPSED_REALTIME_WAKEUP,due,action(c,FIRE,ID,due));
    }
    private static PendingIntent action(Context c,String action,int number,long due){
        return PendingIntent.getBroadcast(c,number,new Intent(c,WalkingNudgeAction.class)
                .setAction(action).putExtra("preview_due",due),
                PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static void receive(Context c,Intent intent){
        if(CLOSE.equals(intent.getAction())){
            c.getSystemService(NotificationManager.class).cancel(ID);
            return;
        }
        long due=intent.getLongExtra("preview_due",0),now=SystemClock.elapsedRealtime();
        if(due>0&&now>=due&&now-due<120_000L)show(c);
    }
    static void show(Context c){
        WalkingNudge.channel(c);
        if(!Notices.enabled(c,WalkingNudge.CHANNEL))return;
        String message="Test only. These buttons won’t start tracking or snooze walking nudges.";
        PendingIntent close=action(c,CLOSE,ID+1,0);
        Notification card=new Notification.Builder(c,WalkingNudge.CHANNEL)
                .setSmallIcon(R.drawable.fitness_alert).setColor(AlertCopy.MINT)
                .setSubText("FITNESS · TEST").setContentTitle("Turn on step tracking?")
                .setContentText(message).setStyle(new Notification.BigTextStyle().bigText(message))
                .setContentIntent(Notices.open(c)).setAutoCancel(true).setTimeoutAfter(5*60_000L)
                .setVisibility(Notification.VISIBILITY_PRIVATE).setCategory(Notification.CATEGORY_REMINDER)
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_media_play,"Yeah bruh",close).build())
                .addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel,"Nah cuh",close).build())
                .build();
        c.getSystemService(NotificationManager.class).notify(ID,card);
    }
}
