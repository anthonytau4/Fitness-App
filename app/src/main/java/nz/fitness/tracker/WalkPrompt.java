package nz.fitness.tracker;

import android.app.*;
import android.content.*;
import android.os.SystemClock;
import android.widget.*;
import java.util.Locale;
import org.json.*;

final class WalkPrompt {
    static final String ENABLED="unlogged_walk_prompts";
    static final int NOTICE_ID=964;
    private static final long MAX_AGE=4*60*60_000L;
    private static final String KEY="walk_prompt";
    static boolean allowed(Context c){
        return Store.p(c).getBoolean(ENABLED,true)&&!Store.p(c).contains("guided")&&!TravelGpsService.fast();
    }
    static void post(Context c,UnloggedWalk.Bout bout){
        if(!allowed(c)||bout==null)return;
        SharedPreferences p=Store.p(c);
        String today=Store.day();
        if(today.equals(p.getString("walk_prompt_last_day","")))return;
        long wall=System.currentTimeMillis(), age=Math.max(0,SystemClock.elapsedRealtime()-bout.ended);
        long id=wall-age;
        try{
            JSONObject item=new JSONObject().put("id",id).put("steps",bout.steps).put("minutes",bout.minutes).put("estimated",bout.estimated);
            p.edit().putString(KEY,item.toString()).putString("walk_prompt_last_day",today).apply();
        }catch(JSONException e){return;}
        Notices.walkPrompt(c,id,bout.steps,bout.minutes,bout.estimated);
    }
    static JSONObject current(Context c){
        try{
            JSONObject rec=new JSONObject(Store.p(c).getString(KEY,"{}"));
            long id=rec.optLong("id",0), age=System.currentTimeMillis()-id;
            return id>0&&age>=0&&age<=MAX_AGE?rec:null;
        }catch(JSONException e){return null;}
    }
    static void clear(Context c){
        Store.p(c).edit().remove(KEY).apply();
        TabAlerts.removeNotice(c,NOTICE_ID);
        c.getSystemService(NotificationManager.class).cancel(NOTICE_ID);
    }
    static void review(MainActivity a,long id){
        JSONObject item=current(a);
        if(item==null||item.optLong("id")!=id){a.toast("That walking suggestion has expired.");return;}
        int steps=item.optInt("steps"), minutes=item.optInt("minutes");
        String body=String.format(Locale.getDefault(),"About %d min · %s%,d steps. Was this a walk you want to log?",
                minutes,item.optBoolean("estimated")?"~":"",steps);
        LinearLayout form=a.form();
        form.addView(a.text(body,16,a.WHITE));a.space(form,8);
        EditText stamina=a.field(form,"Stamina 0–10 (optional)","",true);
        form.addView(a.text("Your rating is yours to enter. Daily steps were already counted and won’t be added twice.",13,a.MUTED));
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Add to stamina?").setView(form)
            .setNegativeButton("Not now",null)
            .setNeutralButton("Dismiss",(d,w)->{clear(a);if(a.page==0||a.page==FitnessRoutes.HEALTH)a.show(a.page);})
            .setPositiveButton("Log walk",null).create();
        dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(w->{
            JSONObject now=current(a);
            if(now==null||now.optLong("id")!=id){dialog.dismiss();return;}
            int value=-1;
            if(stamina.length()>0){
                try{value=a.number(stamina,0,10);}
                catch(Exception e){stamina.setError("Use a rating from 0 to 10.");return;}
            }
            try{
                JSONObject log=new JSONObject().put("kind","Cardio").put("exercise","Walk")
                    .put("date",java.time.Instant.ofEpochMilli(id).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toString())
                    .put("minutes",minutes).put("steps",steps).put("walk_prompt",true).put("estimated",item.optBoolean("estimated"));
                if(value>=0){log.put("stamina",value);Store.p(a).edit().putInt("stamina",value).apply();}
                Store.log(a,log);clear(a);dialog.dismiss();
                a.toast("Walk logged. Your daily step total is unchanged.");
                if(a.page==0||a.page==2||a.page==FitnessRoutes.HEALTH)a.show(a.page);
            }catch(JSONException e){a.toast("Couldn’t save this walk.");}
        }));
        dialog.show();
    }
}
