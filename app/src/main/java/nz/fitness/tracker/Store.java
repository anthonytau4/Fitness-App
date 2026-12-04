package nz.fitness.tracker;
import android.content.*; import java.time.*; import org.json.*;
final class Store {
 static android.content.SharedPreferences p(Context c){return c.getSharedPreferences("fitness",0);}
 static String day(){return LocalDate.now().toString();}
 static int steps(Context c){return p(c).getInt("steps_"+day(),0);}
 static int goal(Context c){return p(c).getInt("goal",Progression.STARTER_STEPS);}
 static String[] days={"Monday","Tuesday","Wednesday","Thursday","Friday","Saturday","Sunday"};
 static String[] defaults={"Full body","Walking / cardio","Rest","Full body","Line dancing","Mobility","Rest"};
 static String plan(Context c,int d){return p(c).getString("plan"+d,defaults[d]);}
 static JSONArray logs(Context c){try{return new JSONArray(p(c).getString("logs","[]"));}catch(Exception e){return new JSONArray();}}
 static void log(Context c,JSONObject obj){JSONArray a=logs(c); a.put(obj);p(c).edit().putString("logs",a.toString()).apply();TabAlerts.workoutSaved(c,obj);if(SmartPlan.enabled(c))Reminders.schedule(c);}
 static int sessions(Context c,String kind){JSONArray a=logs(c);int n=0;for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null&&kind.equals(o.optString("kind")))n++;}return n;}
}
