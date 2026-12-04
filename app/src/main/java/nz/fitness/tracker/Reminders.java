package nz.fitness.tracker;
import android.app.*;
import android.content.*;
import android.os.Build;
import java.time.*;
import java.time.temporal.TemporalAdjusters;

public class Reminders extends BroadcastReceiver {
 private static final String WORKOUT="fitness.reminder", TEST="fitness.reminder.TEST";
 static PendingIntent pending(Context c,int day){
  return PendingIntent.getBroadcast(c,100+day,new Intent(c,Reminders.class).setAction(WORKOUT).putExtra("day",day),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
 }
 static boolean enabled(Context c,int day){
  return day>=0&&day<7&&Store.p(c).getBoolean("enabled"+day,true)&&!Store.plan(c,day).trim().equalsIgnoreCase("Rest");
 }
 static ZonedDateTime occurrence(ZonedDateTime now,int day,int hour,int min){
  LocalDate date=now.toLocalDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.of(day+1)));
  ZonedDateTime upcoming=date.atTime(hour,min).atZone(now.getZone());
  return upcoming.isAfter(now)?upcoming:date.plusWeeks(1).atTime(hour,min).atZone(now.getZone());
 }
 static int nextWorkoutDay(Context c){
  ZonedDateTime now=ZonedDateTime.now(),first=null;int found=-1;
  for(int day=0;day<7;day++)if(enabled(c,day)){
   ZonedDateTime n=occurrence(now,day,Store.p(c).getInt("hour"+day,18),Store.p(c).getInt("minute"+day,0));
   if(first==null||n.isBefore(first)){first=n;found=day;}
  }
  return found;
 }
 static boolean alarm(Context c,int type,long when,PendingIntent pi){
  AlarmManager m=c.getSystemService(AlarmManager.class);if(m==null)return false;
  try{if(Build.VERSION.SDK_INT<31||m.canScheduleExactAlarms()){m.setExactAndAllowWhileIdle(type,when,pi);return true;}}
  catch(SecurityException e){}
  m.setAndAllowWhileIdle(type,when,pi);return false;
 }
 static boolean test(Context c){
  PendingIntent pi=PendingIntent.getBroadcast(c,919,new Intent(c,Reminders.class).setAction(TEST),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  return alarm(c,AlarmManager.ELAPSED_REALTIME_WAKEUP,android.os.SystemClock.elapsedRealtime()+15000,pi);
 }
 static void schedule(Context c){
  AlarmManager am=c.getSystemService(AlarmManager.class);if(am==null)return;
  ZonedDateTime now=ZonedDateTime.now();boolean reminders=Store.p(c).getBoolean("reminders",true);
  for(int day=0;day<7;day++){
   PendingIntent pi=pending(c,day);am.cancel(pi);if(!reminders||!enabled(c,day))continue;
   ZonedDateTime next=occurrence(now,day,Store.p(c).getInt("hour"+day,18),Store.p(c).getInt("minute"+day,0));
   alarm(c,AlarmManager.RTC_WAKEUP,next.toInstant().toEpochMilli(),pi);
  }
 }
 @Override public void onReceive(Context c,Intent i){
  String action=i.getAction();
  if(TEST.equals(action)){Notices.workout(c,nextWorkoutDay(c),true);return;}
  if(WORKOUT.equals(action)){
   int day=i.getIntExtra("day",-1);
   if(enabled(c,day)&&Store.p(c).getBoolean("reminders",true))Notices.workout(c,day,false);
  }
  schedule(c);
  CheckIns.schedule(c);
 }
}
