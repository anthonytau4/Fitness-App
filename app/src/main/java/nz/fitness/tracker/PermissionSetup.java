package nz.fitness.tracker;

import android.Manifest;
import android.app.AlarmManager;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.LinearLayout;
import android.widget.TextView;

final class PermissionSetup {
    static final int PAGE=FitnessRoutes.PERMISSIONS;
    static final String SEEN="permission_setup_seen_v10";
    private static final int RESPONSE=60;
    private static final String[] TITLE={"Notifications","Physical activity","Precise GPS","Exact reminders"};
    private static final String[] WHY={
        "For your 15-minute heads-ups, workout starts, and rest-timer alerts.",
        "For phone step counting and step goals during walks and runs.",
        "For speed and estimated distance when you turn on GPS during a run or walk.",
        "Optional. Android’s Alarms & reminders setting lets Fitness schedule alerts more precisely."
    };
    private final MainActivity a;
    private boolean active,first,queue,attempted,resumed,returnedFromSettings;
    private int cursor,pending=-1;
    PermissionSetup(MainActivity app){a=app;}
    boolean visible(){return active&&a.page==PAGE;}
    void open(boolean firstStart){
        active=true;first=firstStart;queue=false;attempted=false;cursor=0;pending=-1;returnedFromSettings=false;
        a.show(PAGE);
    }
    boolean restore(Bundle b){
        if(b==null||!b.getBoolean("perm_visible"))return false;
        active=true;first=b.getBoolean("perm_first");queue=b.getBoolean("perm_queue");attempted=b.getBoolean("perm_attempted");
        cursor=b.getInt("perm_cursor",0);pending=b.getInt("perm_pending",-1);
        // A settings screen returns through onResume rather than a permission result.
        returnedFromSettings=b.getBoolean("perm_return")||pending==PermissionQueue.EXACT;
        a.show(PAGE);
        return true;
    }
    void save(Bundle b){
        if(!visible())return;
        b.putBoolean("perm_visible",true);b.putBoolean("perm_first",first);b.putBoolean("perm_queue",queue);
        b.putBoolean("perm_attempted",attempted);b.putInt("perm_cursor",cursor);b.putInt("perm_pending",pending);
        b.putBoolean("perm_return",returnedFromSettings);
    }
    private boolean granted(String permission){return a.checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED;}
    private boolean exact(){
        if(Build.VERSION.SDK_INT<31)return true;
        AlarmManager m=a.getSystemService(AlarmManager.class);
        return m!=null&&m.canScheduleExactAlarms();
    }
    private int missing(){
        return PermissionQueue.missing(Build.VERSION.SDK_INT,granted(Manifest.permission.POST_NOTIFICATIONS),
             granted(Manifest.permission.ACTIVITY_RECOGNITION),granted(Manifest.permission.ACCESS_FINE_LOCATION),exact());
    }
    void render(){
        a.heading("Set up permissions");
        LinearLayout intro=a.panel(a.root,0xff49645a);
        intro.addView(a.text("Choose what Fitness can use",18,a.MINT));a.space(intro,6);
        intro.addView(a.text("You can ask for every permission below in order, choose them one at a time, or skip. This doesn’t turn on step tracking or GPS.",14,a.WHITE));
        if(pending>=0){
            a.button(intro,"Waiting for "+TITLE[pending]+"…",()->{}).setEnabled(false);
            a.button(intro,"Skip remaining permissions",this::finish);
        }else{
            if(missing()!=0&&!queue)a.button(intro,attempted?"Ask for remaining permissions":"Ask for all permissions",()->{
                queue=true;attempted=true;cursor=0;advance();
            });
            a.button(intro,first&&!attempted&&missing()!=0?"Skip for now":"Continue",this::finish);
        }
        for(int i=0;i<PermissionQueue.COUNT;i++){
            final int kind=i;
            LinearLayout card=a.panel(a.root,i==PermissionQueue.LOCATION?0xff645370:0);
            card.addView(a.text(TITLE[i],17,i==PermissionQueue.LOCATION?a.LILAC:a.MINT));
            a.space(card,5);card.addView(a.text(WHY[i],14,a.WHITE));
            a.space(card,5);card.addView(a.text(status(i),13,a.MUTED));
            if(!queue&&pending<0){
                if((missing()&(1<<i))!=0)a.button(card,i==PermissionQueue.EXACT?"Open alarm settings":"Ask Android",()->request(kind));
                else if(i==PermissionQueue.NOTIFICATIONS&&!Notices.enabled(a,Notices.WORKOUT_CHANNEL))
                    a.button(card,"Open workout notification settings",()->ReminderSound.openChannel(a));
            }
        }
        a.root.addView(a.text("Photos and custom sounds use Android’s file picker when you choose a file. No library-wide access or background location permission is requested.",13,a.MUTED));
        if(attempted&&pending<0&&missing()!=0)a.button(a.root,"Manage permissions in Android",this::appSettings);
    }
    private String status(int option){
        switch(option){
            case PermissionQueue.NOTIFICATIONS:
                return Notices.enabled(a,Notices.WORKOUT_CHANNEL)?"Allowed":
                    granted(Manifest.permission.POST_NOTIFICATIONS)||Build.VERSION.SDK_INT<33?"Workout alerts off in Android":"Not allowed yet";
            case PermissionQueue.ACTIVITY:
                return Build.VERSION.SDK_INT<29?"No prompt on this Android version":
                    granted(Manifest.permission.ACTIVITY_RECOGNITION)?"Allowed":"Not allowed yet";
            case PermissionQueue.LOCATION:
                return granted(Manifest.permission.ACCESS_FINE_LOCATION)?"Precise location allowed":
                    granted(Manifest.permission.ACCESS_COARSE_LOCATION)?"Approximate only · GPS speed needs precise location":"Not allowed yet";
            default:
                return Build.VERSION.SDK_INT<31?"No prompt on this Android version":exact()?"Allowed":"Not allowed · reminders may be late";
        }
    }
    private void appSettings(){
        try{a.startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+a.getPackageName())));}
        catch(ActivityNotFoundException e){a.toast("Open Android Settings → Apps → Fitness.");}
    }
    private void advance(){
        if(!visible()||!queue||pending>=0||!resumed)return;
        int next=PermissionQueue.next(cursor,missing());
        if(next<0){queue=false;a.show(PAGE);return;}
        cursor=next+1;request(next);
    }
    private void request(int kind){
        if(pending>=0||!visible()||!resumed)return;
        if((missing()&(1<<kind))==0){if(queue)advance();return;}
        attempted=true;pending=kind;returnedFromSettings=false;
        a.show(PAGE);
        try{
            if(kind==PermissionQueue.EXACT){
                a.startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,Uri.parse("package:"+a.getPackageName())));
            }else if(kind==PermissionQueue.LOCATION){
                a.requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},RESPONSE+kind);
            }else{
                String name=kind==PermissionQueue.NOTIFICATIONS?Manifest.permission.POST_NOTIFICATIONS:Manifest.permission.ACTIVITY_RECOGNITION;
                a.requestPermissions(new String[]{name},RESPONSE+kind);
            }
        }catch(SecurityException|ActivityNotFoundException|IllegalStateException e){
            a.toast("Android couldn’t open that prompt. You can manage it later in Settings.");
            complete();
        }
    }
    boolean result(int code){
        if(code<RESPONSE||code>=RESPONSE+PermissionQueue.COUNT)return false;
        if(active&&pending==code-RESPONSE)complete();
        return true;
    }
    void paused(){
        resumed=false;
        if(active&&pending==PermissionQueue.EXACT)returnedFromSettings=true;
    }
    void resumed(){
        resumed=true;
        if(!visible())return;
        if(pending==PermissionQueue.EXACT&&returnedFromSettings){complete();return;}
        // Also refresh the status after returning from Android app or notification settings.
        if(pending<0&&!queue)a.show(PAGE);
        else if(pending<0)a.handler.post(this::advance);
    }
    private void complete(){
        pending=-1;returnedFromSettings=false;
        if(!visible())return;
        a.show(PAGE);
        // Let the system dismiss one prompt before opening the next one.
        if(queue)a.handler.postDelayed(this::advance,200);
    }
    void finish(){
        boolean wasFirst=first;active=false;queue=false;pending=-1;
        if(wasFirst){
            a.p().edit().putBoolean(SEEN,true).apply();
            a.finishStartup();
        }else a.show(3);
    }
}
