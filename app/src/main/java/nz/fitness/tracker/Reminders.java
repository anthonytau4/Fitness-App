package nz.fitness.tracker;

import android.app.*;
import android.content.*;
import android.os.Build;
import android.os.SystemClock;
import java.time.*;

public class Reminders extends BroadcastReceiver {
    private static final String LEGACY="fitness.reminder", TEST="fitness.reminder.TEST",
            CALENDAR="fitness.reminder.CALENDAR";
    private static final int GRACE=25;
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
    private static PendingIntent calendar(Context c,WorkoutCalendar.Occurrence next,int flags){
        Intent intent=new Intent(c,Reminders.class).setAction(CALENDAR);
        if(next!=null)intent.putExtra("slot",next.item.id).putExtra("date",next.day.toString()).putExtra("at",next.when);
        return PendingIntent.getBroadcast(c,931,intent,flags|PendingIntent.FLAG_IMMUTABLE);
    }
    static void schedule(Context c){
        AlarmManager m=c.getSystemService(AlarmManager.class);if(m==null)return;
        WorkoutCalendar.migrate(c);
        for(int i=0;i<7;i++){
            PendingIntent obsolete=PendingIntent.getBroadcast(c,100+i,new Intent(c,Reminders.class).setAction(LEGACY),
                    PendingIntent.FLAG_NO_CREATE|PendingIntent.FLAG_IMMUTABLE);
            if(obsolete!=null){m.cancel(obsolete);obsolete.cancel();}
        }
        PendingIntent previous=calendar(c,null,PendingIntent.FLAG_NO_CREATE);
        if(previous!=null)m.cancel(previous);
        if(!Store.p(c).getBoolean("reminders",true))return;
        ZonedDateTime now=ZonedDateTime.now();
        WorkoutCalendar.Occurrence next=WorkoutCalendar.next(c,now.minusMinutes(GRACE),true);
        if(next!=null)alarm(c,AlarmManager.RTC_WAKEUP,Math.max(System.currentTimeMillis()+1_000,next.when),
                calendar(c,next,PendingIntent.FLAG_UPDATE_CURRENT));
    }
    @Override public void onReceive(Context c,Intent i){
        String action=i.getAction();
        if(TEST.equals(action)){testNow(c);return;}
        if(CALENDAR.equals(action)){
            long when=i.getLongExtra("at",0),now=System.currentTimeMillis();
            if(Store.p(c).getBoolean("reminders",true)&&when<=now&&now-when<=GRACE*60_000L){
                try{
                    LocalDate date=LocalDate.parse(i.getStringExtra("date"));
                    for(WorkoutSlot slot:WorkoutCalendar.all(c)){
                        String key="calendar_sent_"+slot.id;
                        if(slot.id.equals(i.getStringExtra("slot"))&&slot.alert&&slot.occursOn(date)&&
                           slot.startOn(date,ZoneId.systemDefault()).toInstant().toEpochMilli()==when&&Store.p(c).getLong(key,0)<when){
                            Store.p(c).edit().putLong(key,when).apply();
                            Notices.workout(c,slot.title,false);
                            break;
                        }
                    }
                }catch(RuntimeException ignored){}
            }
        }
        schedule(c);
        if(!CALENDAR.equals(action))CheckIns.schedule(c);
    }
}
