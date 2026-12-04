package nz.fitness.tracker;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.pm.ServiceInfo;
import android.location.*;
import android.os.*;

public final class CardioGpsService extends Service implements LocationListener {
    static final int NOTICE=988;
    static boolean running;
    private LocationManager manager;
    private long previousElapsed=-1;
    private String id;
    private boolean registered;
    static void enable(MainActivity a) {
        if(!CardioData.active(a))return;
        if(a.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            a.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},8);
            return;
        }
        if(a.getSystemService(LocationManager.class)==null||
           !a.getSystemService(LocationManager.class).isProviderEnabled(LocationManager.GPS_PROVIDER)){
            a.toast("Turn on location on your phone, then tap Enable GPS speed.");return;
        }
        try{a.startForegroundService(new Intent(a,CardioGpsService.class));}
        catch(IllegalStateException|SecurityException e){a.toast("GPS could not start. Open the workout and try again.");}
    }
    @Override public void onCreate(){super.onCreate();manager=getSystemService(LocationManager.class);Notices.channels(this);}
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        try{
            Notification n=Notices.make(this,"tracking","Fitness · GPS speed","Only speed and estimated distance are saved. No route is stored.",true);
            if(Build.VERSION.SDK_INT>=29)startForeground(NOTICE,n,ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION);
            else startForeground(NOTICE,n);
            String session=Store.p(this).getString(CardioData.ID,"");
            if(!session.equals(id)){id=session;previousElapsed=-1;}
            if(id.isEmpty()||manager==null||checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
                stopSelf();return START_NOT_STICKY;
            }
            if(!registered){
                manager.requestLocationUpdates(LocationManager.GPS_PROVIDER,2000,0f,this,Looper.getMainLooper());
                registered=true;
            }
            running=true;
        }catch(RuntimeException e){stopSelf();}
        return START_NOT_STICKY;
    }
    @Override public void onLocationChanged(Location fix){
        if(TravelGpsService.fast()){previousElapsed=-1;return;}
        if(TravelGpsService.fast()){previousElapsed=-1;return;}
        SharedPreferences p=Store.p(this);
        if(id==null||!id.equals(p.getString(CardioData.ID,""))){stopSelf();return;}
        long sample=fix.getElapsedRealtimeNanos()/1_000_000;
        if(sample<p.getLong("cx_mono",Long.MAX_VALUE)||SystemClock.elapsedRealtime()-sample>12_000||
           !fix.hasAccuracy()||fix.getAccuracy()>30f||!fix.hasSpeed()||!CardioMath.validSpeed(fix.getSpeed())||
           (Build.VERSION.SDK_INT>=26&&fix.hasSpeedAccuracy()&&fix.getSpeedAccuracyMetersPerSecond()>2.5f))return;
        long dt=previousElapsed<0?0:sample-previousElapsed;
        if(dt<0)return;
        previousElapsed=sample;
        float speed=fix.getSpeed()<0.25f?0:fix.getSpeed();
        int bin=CardioMath.bin((sample-p.getLong("cx_mono",sample))/1000);
        float dist=p.getFloat("cx_distance",0);
        if(dt>0&&dt<15_000)dist+=speed*dt/1000f;
        p.edit().putFloat("cx_current_speed",speed).putLong("cx_speed_at",sample).putFloat("cx_distance",dist)
                .putInt("cx_last_gps_bin",Math.max(bin,p.getInt("cx_last_gps_bin",-1)))
                .putFloat("cx_v_"+bin,p.getFloat("cx_v_"+bin,0)+speed).putInt("cx_n_"+bin,p.getInt("cx_n_"+bin,0)+1).apply();
    }
    @Override public void onProviderEnabled(String provider){}
    @Override public void onProviderDisabled(String provider){}
    @Override public void onStatusChanged(String provider,int status,Bundle extras){}
    @Override public IBinder onBind(Intent intent){return null;}
    @Override public void onDestroy(){
        if(manager!=null&&registered)manager.removeUpdates(this);
        running=false;
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
}
