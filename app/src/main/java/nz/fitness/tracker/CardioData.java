package nz.fitness.tracker;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import java.util.Locale;
import org.json.*;

final class CardioData {
    static final String ID="cx_id";
    static int boot(Context c){
        return android.provider.Settings.Global.getInt(c.getContentResolver(),android.provider.Settings.Global.BOOT_COUNT,-1);
    }
    static boolean active(Context c){
        return !Store.p(c).getString(ID,"").isEmpty();
    }
    static long elapsed(Context c){
        SharedPreferences p=Store.p(c);
        long elapsed=SystemClock.elapsedRealtime()-p.getLong("cx_mono",SystemClock.elapsedRealtime());
        if(elapsed<0||p.getInt("cx_boot",-2)!=boot(c))
            elapsed=System.currentTimeMillis()-p.getLong("cx_wall",System.currentTimeMillis());
        return Math.max(0,elapsed/1000);
    }
    static String clock(long sec){
        return String.format(Locale.getDefault(),"%d:%02d",sec/60,sec%60);
    }
    static void start(Context c,String id){
        SharedPreferences p=Store.p(c);SharedPreferences.Editor e=p.edit();
        clear(p,e);
        e.putString(ID,id).putLong("cx_mono",SystemClock.elapsedRealtime()).putLong("cx_wall",System.currentTimeMillis())
            .putInt("cx_boot",boot(c)).apply();
    }
    static void clear(SharedPreferences p,SharedPreferences.Editor e){
        for(String key:p.getAll().keySet())if(key.startsWith("cx_"))e.remove(key);
    }
    static void creditSteps(Context c,SharedPreferences p,SharedPreferences.Editor edit,int delta,long sensorNanos,boolean counter){
        String session=p.getString(ID,"");
        if(session.isEmpty())return;
        long sensorMillis=sensorNanos/1_000_000;
        long start=p.getLong("cx_mono",Long.MAX_VALUE);
        int storedBoot=p.getInt("cx_boot",-2);
        if(sensorMillis<start||storedBoot!=boot(c))return;
        // A counter batch can straddle the start. Discard its first delta only for the session.
        if(counter&&!p.getBoolean("cx_counter_seen",false)){edit.putBoolean("cx_counter_seen",true);return;}
        int steps=p.getInt("cx_steps",0)+delta;
        int bin=CardioMath.bin((sensorMillis-start)/1000);
        edit.putInt("cx_steps",steps).putInt("cx_last_step_bin",Math.max(bin,p.getInt("cx_last_step_bin",0)))
            .putInt("cx_s_"+bin,p.getInt("cx_s_"+bin,0)+delta);
    }
    static JSONArray series(Context c,boolean speed,long seconds){
        SharedPreferences p=Store.p(c);JSONArray result=new JSONArray();
        int limit=speed?p.getInt("cx_last_gps_bin",-1):Math.max(CardioMath.bin(seconds),p.getInt("cx_last_step_bin",0));
        try{
            for(int i=0;i<=limit&&i<CardioMath.MAX_BINS;i++){
                int t=i*CardioMath.BIN_SECONDS;
                if(speed){
                    int n=p.getInt("cx_n_"+i,0);
                    if(n==0)continue;
                    result.put(new JSONObject().put("t",Math.min(seconds,t+CardioMath.BIN_SECONDS/2))
                        .put("y",CardioMath.kmh(p.getFloat("cx_v_"+i,0)/n)));
                }else{
                    if(!p.contains("cx_s_"+i))continue;
                    long length=Math.max(1,Math.min(CardioMath.BIN_SECONDS,seconds-t));
                    result.put(new JSONObject().put("t",Math.min(seconds,t+length/2))
                        .put("y",CardioMath.cadence(p.getInt("cx_s_"+i,0),length)));
                }
            }
        }catch(JSONException ignored){}
        return result;
    }
}
