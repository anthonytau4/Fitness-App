package nz.fitness.tracker;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.location.*;
import android.os.*;

public final class TravelGpsService extends Service implements LocationListener {
    static final String PREF="travel_filter";
    private static final int NOTICE=989;
    private static TravelMode mode;
    private LocationManager manager;
    private boolean registered;
    private int lastShown=-1;

    static boolean granted(Context c){
        return c.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
    }
    static boolean running(){return mode!=null;}
    static int state(){return mode==null?TravelMode.UNKNOWN:mode.state(SystemClock.elapsedRealtime());}
    static boolean fast(){return state()==TravelMode.FAST_TRAVEL;}
    static boolean filterSteps(long time,int steps){
        if(mode==null)return false;
        long now=SystemClock.elapsedRealtime();
        int state=mode.state(now);
        if(now-time<=15_000L)mode.steps(time,steps);
        return state==TravelMode.FAST_TRAVEL;
    }
    static void ifReady(MainActivity a){
        if(running()||!TrackingService.running()||!Store.p(a).getBoolean(PREF,false)||!granted(a))return;
        LocationManager m=a.getSystemService(LocationManager.class);
        if(m==null||!m.isProviderEnabled(LocationManager.GPS_PROVIDER))return;
        try{a.startForegroundService(new Intent(a,TravelGpsService.class));}
        catch(IllegalStateException|SecurityException ignored){}
    }
    static String status(Context c){
        if(!Store.p(c).getBoolean(PREF,false))return "Travel filter off";
        if(!granted(c))return "Travel filter needs precise location";
        if(!TrackingService.running())return "Travel filter starts with step tracking";
        if(!running())return "Travel filter waiting for GPS";
        int s=state();
        return s==TravelMode.FAST_TRAVEL?"Vehicle-like travel · step credits paused":
            s==TravelMode.ON_FOOT?"Footsteps detected":"Travel filter on · checking motion";
    }
    @Override public void onCreate(){
        super.onCreate();manager=getSystemService(LocationManager.class);Notices.channels(this);
    }
    private Notification notice(int motion){
        String text=motion==TravelMode.FAST_TRAVEL?"Possible vehicle travel · step credits paused":
            "Uses GPS speed while steps are on. No route is saved.";
        return Notices.make(this,"tracking","Fitness · Travel filter",text,true);
    }
    @Override public int onStartCommand(Intent i,int flags,int startId){
        try{
            Notification n=notice(TravelMode.UNKNOWN);
            if(Build.VERSION.SDK_INT>=29)startForeground(NOTICE,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            else startForeground(NOTICE,n);
            if(!granted(this)||!TrackingService.running()||!Store.p(this).getBoolean(PREF,false)||
                    manager==null||!manager.isProviderEnabled(LocationManager.GPS_PROVIDER)){
                stopSelf();return START_NOT_STICKY;
            }
            if(!registered){
                manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,4_000L,0f,this,Looper.getMainLooper());
                mode=new TravelMode();registered=true;
            }
            lastShown=TravelMode.UNKNOWN;
        }catch(RuntimeException e){stopSelf();}
        return START_NOT_STICKY;
    }
    @Override public void onLocationChanged(Location fix){
        if(mode==null||!fix.hasSpeed()||!fix.hasAccuracy())return;
        long time=fix.getElapsedRealtimeNanos()/1_000_000L, now=SystemClock.elapsedRealtime();
        if(time>now+1000L||now-time>14_000L)return;
        float speedAccuracy=fix.hasSpeedAccuracy()?fix.getSpeedAccuracyMetersPerSecond():2.0f;
        mode.speed(time,fix.getSpeed(),fix.getAccuracy(),speedAccuracy);
        int next=mode.state(now);
        int visible=next==TravelMode.FAST_TRAVEL?next:TravelMode.UNKNOWN;
        if(visible!=lastShown){
            lastShown=visible;
            getSystemService(NotificationManager.class).notify(NOTICE,notice(visible));
        }
    }
    @Override public void onProviderEnabled(String provider){}
    @Override public void onProviderDisabled(String provider){mode=null;stopSelf();}
    @Override public void onStatusChanged(String provider,int status,Bundle extras){}
    @Override public IBinder onBind(Intent intent){return null;}
    @Override public void onDestroy(){
        if(manager!=null&&registered)manager.removeUpdates(this);
        mode=null;stopForeground(STOP_FOREGROUND_REMOVE);super.onDestroy();
    }
}
