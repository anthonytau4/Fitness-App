package nz.fitness.tracker;

import android.app.*;
import android.content.*;
import android.os.Build;
import android.os.SystemClock;
import java.time.*;

public class Reminders extends BroadcastReceiver {
    private static final String LEGACY="fitness.reminder", TEST="fitness.reminder.TEST",
            MAINTAIN="fitness.reminder.PLAN", SKIP="fitness.reminder.SKIP";
    static boolean alarm(Context c,int type,long when,PendingIntent pi) {
        AlarmManager m=c.getSystemService(AlarmManager.class);
        if(m==null)return false;
        try {
            if(Build.VERSION.SDK_INT<31||m.canScheduleExactAlarms()){m.setExactAndAllowWhileIdle(type,when,pi);return true;}
        }catch(SecurityException ignored){}
        m.setAndAllowWhileIdle(type,when,pi);
        return false;
    }
    static boolean test(Context c) {
        PendingIntent pi=PendingIntent.getBroadcast(c,919,new Intent(c,Reminders.class).setAction(TEST),
                PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        return alarm(c,AlarmManager.ELAPSED_REALTIME_WAKEUP,SystemClock.elapsedRealtime()+15_000,pi);
    }
    static void testNow(Context c) {
        WorkoutCalendar.Occurrence next=WorkoutCalendar.next(c,ZonedDateTime.now(),false);
        Notices.workout(c,next==null?null:next.item.title,true);
    }
    private static PendingIntent calendar(Context c,WorkoutAlert phase,WorkoutCalendar.Occurrence next,int flags){
        Intent intent=new Intent(c,Reminders.class).setAction(phase.action);
        if(next!=null)intent.putExtra("slot",next.item.id).putExtra("date",next.day.toString()).putExtra("at",next.when);
        return PendingIntent.getBroadcast(c,phase.requestCode,intent,flags|PendingIntent.FLAG_IMMUTABLE);
    }
    private static void maintenance(Context c,AlarmManager m){
        PendingIntent pi=PendingIntent.getBroadcast(c,934,new Intent(c,Reminders.class).setAction(MAINTAIN),
                PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        m.cancel(pi);
        if(!SmartPlan.enabled(c))return;
        ZonedDateTime now=ZonedDateTime.now();
        long when=CheckInClock.next(now,8*60).toInstant().toEpochMilli();
        m.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,when,pi);
    }
    static PendingIntent skipAction(Context c,WorkoutSlot slot){
        Intent intent=new Intent(c,Reminders.class).setAction(SKIP)
            .setData(android.net.Uri.parse("fitness://smart-plan/"+slot.date)).putExtra("id",slot.id);
        return PendingIntent.getBroadcast(c,935,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    static void skipWorkout(Context c,WorkoutSlot slot){
        SmartPlan.skip(c,slot.date);
        java.util.List<WorkoutSlot> rows=WorkoutCalendar.all(c);
        rows.removeIf(x->x.id.equals(slot.id));
        WorkoutCalendar.save(c,rows);
        schedule(c);
    }
    static void schedule(Context c){
        AlarmManager m=c.getSystemService(AlarmManager.class);if(m==null)return;
        WorkoutCalendar.migrate(c);
        SmartPlan.refresh(c);
        maintenance(c,m);
        for(int i=0;i<7;i++){
            PendingIntent obsolete=PendingIntent.getBroadcast(c,100+i,new Intent(c,Reminders.class).setAction(LEGACY),
                    PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
            if(obsolete!=null){m.cancel(obsolete);obsolete.cancel();}
        }
        android.content.SharedPreferences prefs=Store.p(c);
        long now=System.currentTimeMillis();
        ZoneId zone=ZoneId.systemDefault();
        for(WorkoutAlert phase:WorkoutAlert.values()){
            PendingIntent previous=calendar(c,phase,null,PendingIntent.FLAG_NO_CREATE);
            if(previous!=null)m.cancel(previous);
            if(!prefs.getBoolean("reminders",true)||!prefs.getBoolean(phase.preference,true))continue;
            ZonedDateTime earliest=Instant.ofEpochMilli(phase.eligibleStart(now)).atZone(zone);
            WorkoutCalendar.Occurrence next=WorkoutCalendar.next(c,earliest,true,phase);
            if(next!=null)alarm(c,AlarmManager.RTC_WAKEUP,Math.max(now+1_000L,phase.due(next.when)),
                    calendar(c,phase,next,PendingIntent.FLAG_UPDATE_CURRENT));
        }
    }
    @Override public void onReceive(Context c,Intent i){
        String action=i.getAction();
        if(TEST.equals(action)){testNow(c);SilentAlertSound.finishChime(this);return;}
        if(SKIP.equals(action)){
            for(WorkoutSlot slot:WorkoutCalendar.all(c))if(SmartWeek.automatic(slot)&&slot.id.equals(i.getStringExtra("id"))){
                skipWorkout(c,slot);
                NotificationManager manager=c.getSystemService(NotificationManager.class);
                manager.cancel(932);manager.cancel(Notices.EARLY_ID);
                break;
            }
            return;
        }
        WorkoutAlert phase=WorkoutAlert.START.action.equals(action)?WorkoutAlert.START:
                WorkoutAlert.EARLY.action.equals(action)?WorkoutAlert.EARLY:null;
        if(phase!=null){
            long start=i.getLongExtra("at",0),now=System.currentTimeMillis();
            android.content.SharedPreferences p=Store.p(c);
            if(p.getBoolean("reminders",true)&&p.getBoolean(phase.preference,true)&&phase.shouldSend(start,now)){
                try{
                    LocalDate date=LocalDate.parse(i.getStringExtra("date"));
                    for(WorkoutSlot slot:WorkoutCalendar.all(c)){
                        String key=phase.delivered+slot.id;
                        if(slot.id.equals(i.getStringExtra("slot"))&&slot.alert&&slot.occursOn(date)&&
                           slot.startOn(date,ZoneId.systemDefault()).toInstant().toEpochMilli()==start&&p.getLong(key,0)<start){
                            p.edit().putLong(key,start).apply();
                            if(phase.early)Notices.early(c,slot,date,start,now,false);
                            else Notices.workout(c,slot.title,false,SmartWeek.automatic(slot)?slot:null);
                            SilentAlertSound.finishChime(this);
                            break;
                        }
                    }
                }catch(RuntimeException ignored){}
            }
        }
        schedule(c);
        if(phase==null&&!MAINTAIN.equals(action))CheckIns.schedule(c);
    }
}
