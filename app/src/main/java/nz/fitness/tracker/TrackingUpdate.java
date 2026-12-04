package nz.fitness.tracker;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public final class TrackingUpdate extends BroadcastReceiver {
    static final String WANTED="tracking_requested", PENDING="tracking_update_pending";
    private static final String SEEN="tracking_package_last_update";

    @Override public void onReceive(Context context,Intent intent) {
        if(Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction()))resume(context);
    }

    // Also checked from the foreground in case the phone blocked background startup.
    static boolean resume(Context context) {
        SharedPreferences prefs=Store.p(context);
        boolean legacy=prefs.getBoolean("tracking",false);
        Boolean saved=prefs.contains(WANTED)?prefs.getBoolean(WANTED,false):null;
        boolean wanted=TrackingUpdateRules.wantsTracking(saved,legacy);
        boolean pending=prefs.getBoolean(PENDING,false);
        long seen=prefs.getLong(SEEN,0), current=packageTime(context);
        boolean resume=TrackingUpdateRules.needsResume(wanted,pending,seen,current,legacy);
        if(saved==null||current>0&&current!=seen||resume!=pending){
            SharedPreferences.Editor edit=prefs.edit().putBoolean(WANTED,wanted).putBoolean(PENDING,resume);
            if(current>0)edit.putLong(SEEN,current);
            edit.commit();
        }
        if(!resume)return false;
        if(TrackingService.running()){
            prefs.edit().remove(PENDING).apply();
            return true;
        }
        if(WalkingNudge.granted(context)&&TrackingService.supported(context)){
            try {
                context.startForegroundService(new Intent(context,TrackingService.class).setAction(TrackingService.RESUME_UPDATE));
            }catch(IllegalStateException|SecurityException ignored) {
                // Keep the pending flag. Reopen Fitness or use Resume step tracking.
            }
        }
        return true;
    }

    private static long packageTime(Context c){
        try{return c.getPackageManager().getPackageInfo(c.getPackageName(),0).lastUpdateTime;}
        catch(android.content.pm.PackageManager.NameNotFoundException ignored){return 0;}
    }
    static boolean pending(Context c){
        return Store.p(c).getBoolean(PENDING,false)&&Store.p(c).getBoolean(WANTED,false);
    }
    static void turnOff(Context c){
        Store.p(c).edit().putBoolean(WANTED,false).remove(PENDING).commit();
    }
}
