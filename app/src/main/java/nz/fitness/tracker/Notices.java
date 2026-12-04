package nz.fitness.tracker;
import android.app.*;
import android.content.*;
import android.os.*;
final class Notices {
 static final int EARLY_ID=937;
 static final String WORKOUT_CHANNEL="reminders";
 static void channels(Context c){NotificationManager m=c.getSystemService(NotificationManager.class);m.createNotificationChannel(new NotificationChannel("tracking","Live activity",NotificationManager.IMPORTANCE_LOW));m.createNotificationChannel(new NotificationChannel(WORKOUT_CHANNEL,"Workout reminders",NotificationManager.IMPORTANCE_DEFAULT));m.createNotificationChannel(new NotificationChannel(CheckIns.CHANNEL,"Daily check-ins",NotificationManager.IMPORTANCE_DEFAULT));m.createNotificationChannel(new NotificationChannel("milestones","Achievements",NotificationManager.IMPORTANCE_DEFAULT));}
 static boolean enabled(Context c,String channel){
  NotificationManager m=c.getSystemService(NotificationManager.class);
  if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0)return false;
  NotificationChannel ch=m.getNotificationChannel(channel);
  return m.areNotificationsEnabled()&&(ch==null||ch.getImportance()!=NotificationManager.IMPORTANCE_NONE);
 }
 static PendingIntent open(Context c){return PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static Notification make(Context c,String channel,String title,String message,boolean ongoing){return new Notification.Builder(c,channel).setSmallIcon(R.drawable.fitness_alert).setContentTitle(title).setContentText(message).setStyle(new Notification.BigTextStyle().bigText(message)).setContentIntent(open(c)).setVisibility(Notification.VISIBILITY_PRIVATE).setOngoing(ongoing).setAutoCancel(!ongoing).setOnlyAlertOnce(ongoing).build();}
 private static Notification.Builder brief(Context c,String channel,AlertCopy copy,PendingIntent action){
  return new Notification.Builder(c,channel).setSmallIcon(R.drawable.fitness_alert)
      .setColor(copy.color).setSubText(copy.tag)
      .setContentTitle(copy.title).setContentText(copy.body)
      .setStyle(new Notification.BigTextStyle().bigText(copy.body))
      .setContentIntent(action).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PRIVATE);
 }
 static void post(Context c,String channel,int id,Notification notice){
  if(!enabled(c,channel))return;
  c.getSystemService(NotificationManager.class).notify(id,notice);
  SilentAlertSound.afterNotification(c,channel,id);
 }
 static void sendBrief(Context c,String channel,int id,AlertCopy copy){
  TabAlerts.notice(c,id,copy);
  channels(c);post(c,channel,id,brief(c,channel,copy,open(c)).setCategory(Notification.CATEGORY_REMINDER).build());
 }
 static void workout(Context c,String title,boolean test){workout(c,title,test,null);}
 static void workout(Context c,String title,boolean test,WorkoutSlot auto){
  channels(c);
  int code=test?919:932;boolean hasRoutine=title!=null&&!title.isEmpty();
  Intent intent=new Intent(c,MainActivity.class).setAction("nz.fitness.tracker.WORKOUT."+code).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
  if(hasRoutine)intent.putExtra("workout_title",title);
  PendingIntent start=PendingIntent.getActivity(c,code,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  AlertCopy copy=AlertCopy.start(title,test);
  if(test&&!hasRoutine)copy=new AlertCopy(copy.tag,copy.title,
       "Balanced is on deck. Preview only; no workout booked.",copy.color);
  TabAlerts.notice(c,code,copy.title,hasRoutine&&!test?title+" is on the schedule.":copy.body);
  if(!enabled(c,WORKOUT_CHANNEL))return;
  Notification.Builder b=brief(c,WORKOUT_CHANNEL,copy,start).setCategory(Notification.CATEGORY_REMINDER);
  if(hasRoutine)b.addAction(new Notification.Action.Builder(android.R.drawable.ic_media_play,test?"Preview routine":"Start workout",start).build());
  if(auto!=null)b.addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel,"Skip today",Reminders.skipAction(c,auto)).build());
  post(c,WORKOUT_CHANNEL,code,b.build());
 }
 static void early(Context c,WorkoutSlot slot,java.time.LocalDate date,long start,long now,boolean test){
  channels(c);
  int id=test?938:EARLY_ID;
  long mins=WorkoutAlert.minutesLeft(start,now);
  java.time.LocalTime time=test?java.time.LocalTime.of(18,0):
      java.time.Instant.ofEpochMilli(start).atZone(java.time.ZoneId.systemDefault()).toLocalTime();
  AlertCopy copy=AlertCopy.advance(slot!=null?slot.title:"Legs",
      ScheduleBoard.hour(c,time.getHour()*60+time.getMinute()),test?15:mins,test);
  Intent in=new Intent(c,MainActivity.class).setAction("nz.fitness.tracker.REMINDER."+id)
      .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
  if(date!=null)in.putExtra("workout_date",date.toString());
  PendingIntent open=PendingIntent.getActivity(c,id,in,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  TabAlerts.notice(c,test?938:EARLY_ID,copy);
  if(!enabled(c,WORKOUT_CHANNEL))return;
  Notification.Builder b=brief(c,WORKOUT_CHANNEL,copy,open).setCategory(Notification.CATEGORY_REMINDER);
  if(slot!=null&&SmartWeek.automatic(slot))b.addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel,
      "Skip today",Reminders.skipAction(c,slot)).build());
  post(c,WORKOUT_CHANNEL,id,b.build());
 }
 static void walkPrompt(Context c,long at,int steps,int minutes,boolean approximate){
  channels(c);
  Intent in=new Intent(c,MainActivity.class).setAction("nz.fitness.tracker.WALK_LOG")
      .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP).putExtra("walk_prompt_at",at);
  PendingIntent tap=PendingIntent.getActivity(c,WalkPrompt.NOTICE_ID,in,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  String message=String.format(java.util.Locale.getDefault(),"About %d min · %s%,d steps. Add to stamina?",minutes,approximate?"~":"",steps);
  AlertCopy copy=new AlertCopy("FITNESS · CARDIO","Walk detected",message,AlertCopy.MINT);
  TabAlerts.notice(c,WalkPrompt.NOTICE_ID,copy);
  if(!enabled(c,CheckIns.CHANNEL))return;
  Notification.Builder card=brief(c,CheckIns.CHANNEL,copy,tap).setCategory(Notification.CATEGORY_REMINDER);
  card.addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_edit,"Review walk",tap).build());
  post(c,CheckIns.CHANNEL,WalkPrompt.NOTICE_ID,card.build());
 }
 static void send(Context c,String channel,int id,String title,String message){channels(c);post(c,channel,id,make(c,channel,title,message,false));}
}
