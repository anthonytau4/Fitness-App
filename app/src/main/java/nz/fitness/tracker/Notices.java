package nz.fitness.tracker;
import android.app.*;
import android.content.*;
import android.os.*;
final class Notices {
 static void channels(Context c){NotificationManager m=c.getSystemService(NotificationManager.class);m.createNotificationChannel(new NotificationChannel("tracking","Live activity",NotificationManager.IMPORTANCE_LOW));m.createNotificationChannel(new NotificationChannel("reminders","Workout reminders",NotificationManager.IMPORTANCE_DEFAULT));m.createNotificationChannel(new NotificationChannel(CheckIns.CHANNEL,"Daily check-ins",NotificationManager.IMPORTANCE_DEFAULT));m.createNotificationChannel(new NotificationChannel("milestones","Achievements",NotificationManager.IMPORTANCE_DEFAULT));}
 static boolean enabled(Context c,String channel){
  NotificationManager m=c.getSystemService(NotificationManager.class);
  if(Build.VERSION.SDK_INT>=33&&c.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)!=0)return false;
  NotificationChannel ch=m.getNotificationChannel(channel);
  return m.areNotificationsEnabled()&&(ch==null||ch.getImportance()!=NotificationManager.IMPORTANCE_NONE);
 }
 static PendingIntent open(Context c){return PendingIntent.getActivity(c,0,new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static Notification make(Context c,String channel,String title,String message,boolean ongoing){return new Notification.Builder(c,channel).setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle(title).setContentText(message).setStyle(new Notification.BigTextStyle().bigText(message)).setContentIntent(open(c)).setVisibility(Notification.VISIBILITY_PRIVATE).setOngoing(ongoing).setAutoCancel(!ongoing).setOnlyAlertOnce(ongoing).build();}
 static void workout(Context c,String title,boolean test){workout(c,title,test,null);}
 static void workout(Context c,String title,boolean test,WorkoutSlot auto){
  channels(c);if(!enabled(c,"reminders"))return;
  int code=test?919:932;boolean hasRoutine=title!=null&&!title.isEmpty();
  Intent intent=new Intent(c,MainActivity.class).setAction("nz.fitness.tracker.WORKOUT."+code).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
  if(hasRoutine)intent.putExtra("workout_title",title);
  PendingIntent start=PendingIntent.getActivity(c,code,intent,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
  String message=hasRoutine?title+(test?" · Tap to preview the routine.":" · Your scheduled session is ready."):"Notifications are working. Add a workout to your schedule.";
  Notification.Builder b=new Notification.Builder(c,"reminders").setSmallIcon(android.R.drawable.ic_dialog_info).setCategory(Notification.CATEGORY_REMINDER).setVisibility(Notification.VISIBILITY_PRIVATE).setContentTitle(test?"Fitness · test workout reminder":"Workout time").setContentText(message).setStyle(new Notification.BigTextStyle().bigText(message)).setContentIntent(start).setAutoCancel(true);
  if(hasRoutine)b.addAction(new Notification.Action.Builder(android.R.drawable.ic_media_play,test?"Preview routine":"Start workout",start).build());
  if(auto!=null)b.addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel,"Skip today",Reminders.skipAction(c,auto)).build());
  c.getSystemService(NotificationManager.class).notify(code,b.build());
 }
 static void send(Context c,String channel,int id,String title,String message){channels(c);if(enabled(c,channel))c.getSystemService(NotificationManager.class).notify(id,make(c,channel,title,message,false));}
}
