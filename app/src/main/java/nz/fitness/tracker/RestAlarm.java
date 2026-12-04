package nz.fitness.tracker;
import android.app.*;import android.content.*;import org.json.*;
public class RestAlarm extends BroadcastReceiver {
 static void schedule(Context c,long end){AlarmManager am=c.getSystemService(AlarmManager.class);PendingIntent pi=PendingIntent.getBroadcast(c,811,new Intent(c,RestAlarm.class).putExtra("end",end),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);am.cancel(pi);if(end>System.currentTimeMillis())Reminders.alarm(c,AlarmManager.RTC_WAKEUP,end,pi);}
 public void onReceive(Context c,Intent i){try{JSONObject j=new JSONObject(Store.p(c).getString("guided","{}"));long end=i.getLongExtra("end",0);if(end>0&&j.optLong("rest")==end&&System.currentTimeMillis()>=end){
   JSONArray rows=j.optJSONArray("exercises");
   String next=rows==null?"":rows.optString(j.optInt("index"),"");
   Notices.sendBrief(c,Notices.WORKOUT_CHANNEL,811,AlertCopy.rest(next));
   SilentAlertSound.finishChime(this);
  };}catch(Exception e){}}
}
