package nz.fitness.tracker;

import android.app.AlertDialog;
import android.content.*;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import org.json.*;

final class CardioSession {
    private final Guided g;
    private final MainActivity a;
    private TextView amount, elapsed, pace, speed, targetFeedback, gpsButton, stepsButton;
    private MainActivity.Ring ring;
    CardioSession(Guided guided){g=guided;a=guided.a;}
    static String profile(boolean run){return run?"runner_":"walker_";}
    void setup(String title,int fatigue,int mode) {
        boolean run=WorkoutSlot.category(title)==4;
        String word=run?"Run":"Walk", key=profile(run);
        a.show(4);a.heading(word+" setup");
        LinearLayout base=a.panel(a.root,0xff49645a);
        base.addView(a.text("What do you usually do?",18,a.MINT));
        EditText usualDays=a.field(base,"How often? Days per week (0 if new)",a.p().contains(key+"days")?""+a.p().getInt(key+"days",0):"",true);
        EditText usualTime=a.field(base,"Usual session length in minutes (0 if new)",a.p().contains(key+"minutes")?""+a.p().getInt(key+"minutes",0):"",true);
        EditText usualSteps=a.field(base,"Rough steps in a session (optional)",a.p().contains(key+"steps")?""+a.p().getInt(key+"steps",0):"",true);
        base.addView(a.text("Start from what’s comfortable for you. Your usual minutes and run frequency also help shape Smart Plan.",14,a.MUTED));
        a.button(base,"Choose a goal",()->{
            int days,min,steps=0;
            try{days=a.number(usualDays,0,7);}catch(Exception e){usualDays.setError("Enter 0 to 7 days.");return;}
            try{min=a.number(usualTime,0,180);}catch(Exception e){usualTime.setError("Enter 0 to 180 minutes.");return;}
            if(usualSteps.length()>0)try{steps=a.number(usualSteps,1,50000);}catch(Exception e){usualSteps.setError("Enter your rough steps or leave blank.");return;}
            android.content.SharedPreferences.Editor edit=a.p().edit().putInt(key+"days",days).putInt(key+"minutes",min);
            if(steps>0)edit.putInt(key+"steps",steps);else edit.remove(key+"steps");
            edit.apply();if(SmartPlan.enabled(a))Reminders.schedule(a);
            choose(title,run,mode,fatigue,min,steps);
        });
        a.button(a.root,"Back to Fitness",()->a.show(0));
    }
    private int[] prior(boolean run,boolean stepMode){
        JSONArray logs=Store.logs(a);int achieved=0, last=0, sample=0;
        for(int i=logs.length()-1;i>=0&&sample<2;i--){
            JSONObject o=logs.optJSONObject(i);
            if(o==null||!o.optBoolean("cardio")||o.optBoolean("run")!=run||o.optBoolean("stepsMode")!=stepMode)continue;
            int goal=o.optInt("cardioGoal",0);if(goal==0)continue;
            if(last==0)last=goal;
            if(goal!=last)break;
            sample++;
            if(o.optBoolean("goalMet")&&o.optBoolean("comfortable"))achieved++;
        }
        return new int[]{last,achieved};
    }
    private void choose(String title,boolean run,int mode,int fatigue,int usualMinutes,int usualSteps){
        a.show(4);a.heading("Pick a goal");
        LinearLayout plan=a.panel(a.root,0xff49645a);
        RadioGroup choices=new RadioGroup(a);
        RadioButton duration=new RadioButton(a),steps=new RadioButton(a);
        duration.setId(View.generateViewId());steps.setId(View.generateViewId());
        duration.setText("Duration (minutes)");steps.setText("Step count");
        duration.setTextColor(a.WHITE);steps.setTextColor(a.WHITE);choices.addView(duration);choices.addView(steps);
        plan.addView(choices);
        EditText value=a.field(plan,"Your goal", "",true);
        TextView hint=a.text("",14,a.MINT);plan.addView(hint);
        boolean lighter=mode==WorkoutReadiness.LIGHT;
        choices.setOnCheckedChangeListener((group,id)->{
            boolean stepMode=id==steps.getId();
            int[] old=prior(run,stepMode);
            int usual=stepMode?(usualSteps>0?usualSteps:(run?500:350)):(usualMinutes>0?usualMinutes:(run?5:10));
            boolean steady=old[0]>0&&old[1]>=2&&!lighter;
            int base=old[0]>0?Math.min(old[0],usual):usual;
            if(old[0]>0&&((stepMode&&usualSteps==0)||(!stepMode&&usualMinutes==0)))base=old[0];
            int suggested=stepMode?CardioMath.stepGoal(base,lighter,steady):CardioMath.durationGoal(base,lighter,steady);
            value.setText(String.valueOf(suggested));
            hint.setText(lighter?"Lighter starting suggestion. Change it if needed.":
                steady?"You met this goal comfortably twice. Keep it, or try the small increase shown.":
                old[0]>0?"Based on your last goal. Repeat or adjust it.":
                "An editable starting point, not a requirement.");
        });
        choices.check(duration.getId());
        CheckBox gps=new CheckBox(a);gps.setText("Use precise GPS for speed and estimated distance");gps.setTextColor(a.WHITE);plan.addView(gps);
        plan.addView(a.text("GPS is optional. No route is stored. Without GPS, Fitness shows steps per minute, not speed.",13,a.MUTED));
        a.button(plan,"Start "+(run?"run":"walk"),()->{
            boolean stepMode=choices.getCheckedRadioButtonId()==steps.getId();int goal;
            try{goal=a.number(value,1,stepMode?50000:180);}catch(Exception e){value.setError("Enter a valid goal.");return;}
            JSONObject j=new JSONObject();String id=UUID.randomUUID().toString();
            g.set(j,"routine",title);g.set(j,"type",5);g.set(j,"cardio_v8",true);
            g.set(j,"id",id);g.set(j,"cardioGoal",goal);g.set(j,"stepsMode",stepMode);g.set(j,"run",run);
            g.set(j,"mode",mode);g.set(j,"exhaustion",fatigue);g.save(j);CardioData.start(a,id);
            a.show(5);
            if(gps.isChecked()){
                boolean already=a.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION)==android.content.pm.PackageManager.PERMISSION_GRANTED;
                CardioGpsService.enable(a);
                if(already&&!TrackingService.running())a.startTracking();
            }else if(!TrackingService.running())a.startTracking();
        });
        a.button(a.root,"Edit my usual session",()->setup(title,fatigue,mode));
    }
    void render(JSONObject j){
        LinearLayout panel=a.panel(a.root,0xff49645a),row=a.row(),left=a.col();
        amount=a.text("",22,a.MINT);elapsed=a.text("",15,a.WHITE);pace=a.text("",15,a.WHITE);
        speed=a.text("",15,a.LILAC);targetFeedback=a.text("",14,a.MUTED);
        for(TextView v:new TextView[]{amount,elapsed,pace,speed,targetFeedback}){left.addView(v);a.space(left,5);}
        row.addView(left,new LinearLayout.LayoutParams(0,-2,1));
        ring=a.new Ring(a.MINT,0f,"↟");ring.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(ring,new LinearLayout.LayoutParams(a.dp(72),a.dp(72)));panel.addView(row);
        stepsButton=a.button(panel,"Enable step tracking",()->a.startTracking());
        gpsButton=a.button(panel,"Enable GPS speed",()->CardioGpsService.enable(a));
        a.button(a.root,"End workout",()->end(j));
        a.button(a.root,"Keep recording in the background",()->a.show(0));
        a.root.addView(a.text("Take your phone with you. Step and GPS availability depend on your sensors and Android settings.",14,a.MUTED));
        refresh();
    }
    void refresh(){
        if(a.page!=5||amount==null||!CardioData.active(a))return;
        JSONObject j=g.state();if(!j.optBoolean("cardio_v8"))return;
        long time=CardioData.elapsed(a);
        int stepCount=a.p().getInt("cx_steps",0),goal=j.optInt("cardioGoal",1);
        boolean stepMode=j.optBoolean("stepsMode"),track=TrackingService.running(),gps=CardioGpsService.running;
        long age=SystemClock.elapsedRealtime()-a.p().getLong("cx_speed_at",0);
        format(amount,stepMode?stepCount+" / "+goal+" steps":CardioData.clock(time)+" / "+goal+" min");
        format(elapsed,stepMode?"Elapsed · "+CardioData.clock(time):stepCount+" steps recorded");
        format(pace,stepCount>0?"Average cadence · "+Math.round(CardioMath.cadence(stepCount,time))+" steps/min":"No session steps yet");
        format(speed,age>=0&&age<15_000&&a.p().contains("cx_speed_at")?String.format(Locale.getDefault(),
            "GPS speed · %.1f km/h",CardioMath.kmh(a.p().getFloat("cx_current_speed",0))):gps?"Waiting for GPS speed…":"GPS speed off");
        float progress=CardioMath.goalProgress(time,stepCount,goal,stepMode);
        format(targetFeedback,progress>=1f?"You reached your goal. End whenever you’re ready.":"");
        if(progress!=ring.progress){ring.progress=progress;ring.invalidate();}
        stepsButton.setVisibility(track?View.GONE:View.VISIBLE);
        gpsButton.setVisibility(gps?View.GONE:View.VISIBLE);
    }
    private void format(TextView t,String value){if(!value.contentEquals(t.getText()))t.setText(value);}
    private void end(JSONObject j){
        LinearLayout form=a.form();
        form.addView(a.text("How hard did it feel? Choose what you noticed during most of the session.",14,a.MUTED));
        RadioGroup report=new RadioGroup(a);
        String[] options={"Didn’t check","I could talk and sing","I could talk but not sing","Only a few words before a breath"};
        for(int i=0;i<options.length;i++){
            RadioButton b=new RadioButton(a);b.setId(800+i);b.setText(options[i]);b.setTextColor(a.WHITE);
            report.addView(b);
        }
        report.check(800);form.addView(report);
        CheckBox comfortable=new CheckBox(a);comfortable.setText("This goal felt comfortable to repeat");comfortable.setTextColor(a.WHITE);form.addView(comfortable);
        new AlertDialog.Builder(a).setTitle("End workout?").setView(form)
          .setNegativeButton("Keep going",null).setPositiveButton("End & save",(d,w)->finish(j,report.getCheckedRadioButtonId()-800,comfortable.isChecked())).show();
    }
    private void finish(JSONObject j,int effort,boolean comfortable){
        if(!j.optString("id").equals(a.p().getString(CardioData.ID,"")))return;
        long sec=CardioData.elapsed(a);
        int steps=a.p().getInt("cx_steps",0),goal=j.optInt("cardioGoal",1);
        boolean stepMode=j.optBoolean("stepsMode");
        JSONArray speed=CardioData.series(a,true,sec), cadence=CardioData.series(a,false,sec);
        JSONObject log=new JSONObject();
        g.set(log,"kind","Cardio");g.set(log,"exercise",j.optString("routine"));g.set(log,"date",Store.day());
        g.set(log,"id",j.optString("id"));g.set(log,"cardio",true);g.set(log,"run",j.optBoolean("run"));
        g.set(log,"stepsMode",stepMode);g.set(log,"cardioGoal",goal);g.set(log,"goalMet",CardioMath.goalProgress(sec,steps,goal,stepMode)>=1f);
        g.set(log,"comfortable",comfortable&&effort!=3);g.set(log,"talkTest",effort);
        g.set(log,"minutes",Math.min(1440,sec/60));g.set(log,"seconds",sec);g.set(log,"steps",steps);
        g.set(log,"speedSeries",speed);g.set(log,"cadenceSeries",cadence);g.set(log,"distanceMeters",a.p().getFloat("cx_distance",0));
        double average=average(speed);
        if(speed.length()>=Math.max(2,sec/(2*CardioMath.BIN_SECONDS)))g.set(log,"gpsAverage",average);
        g.set(log,"exhaustion",j.optInt("exhaustion"));g.set(log,"mode",j.optInt("mode"));
        describeComparison(log);
        a.stopService(new Intent(a,CardioGpsService.class));
        android.content.SharedPreferences.Editor edit=a.p().edit().remove("guided");
        CardioData.clear(a.p(),edit);edit.commit();
        Store.log(a,log);
        a.sparkles.play(log.optBoolean("goalMet")?Sparkles.GOAL:Sparkles.WORKOUT);
        summary(log);
    }
    private static double average(JSONArray series){
        if(series.length()==0)return 0;
        double n=0;
        for(int i=0;i<series.length();i++)n+=series.optJSONObject(i).optDouble("y",0);
        return n/series.length();
    }
    private void describeComparison(JSONObject log){
        if(!log.has("gpsAverage"))return;
        JSONArray all=Store.logs(a);
        ArrayList<Double> prior=new ArrayList<>();
        for(int i=all.length()-1;i>=0&&prior.size()<5;i--){
            JSONObject x=all.optJSONObject(i);
            if(x==null||!x.optBoolean("cardio")||!x.has("gpsAverage")||x.optBoolean("run")!=log.optBoolean("run"))continue;
            if(x.optLong("seconds")<log.optLong("seconds")/2||x.optLong("seconds")>log.optLong("seconds")*2)continue;
            prior.add(x.optDouble("gpsAverage"));
        }
        if(prior.size()<3)return;
        Collections.sort(prior);double usual=prior.get(prior.size()/2), current=log.optDouble("gpsAverage",0);
        if(usual>0)g.set(log,"comparison",current<usual*0.9?"Slower than your recent comparable sessions.":
                current>usual*1.1?"Faster than your recent comparable sessions.":"Close to your recent comparable sessions.");
    }
    void summary(JSONObject log){
        a.show(4);a.heading(log.optString("exercise","Cardio"));
        LinearLayout panel=a.panel(a.root,0xff49645a);
        panel.addView(a.text(CardioData.clock(log.optLong("seconds"))+" elapsed · "+log.optInt("steps")+" steps",21,a.MINT));
        panel.addView(a.text(log.optBoolean("goalMet")?"Personal goal reached":"Finished below your personal goal",15,a.WHITE));
        if(log.optInt("steps")>0)panel.addView(a.text("Average cadence: "+Math.round(CardioMath.cadence(log.optInt("steps"),log.optLong("seconds")))+" steps/min",14,a.MUTED));
        double meters=log.optDouble("distanceMeters",0);
        if(meters>0)panel.addView(a.text(String.format(Locale.getDefault(),"GPS recorded distance: %.2f km",meters/1000),14,a.LILAC));
        if(log.has("comparison"))panel.addView(a.text(log.optString("comparison"),14,a.LILAC));
        if(gpsSummary(log))panel.addView(a.text("Pace is a comparison, not a health score.",13,a.MUTED));
        a.space(panel,8);
        String effort;
        switch(log.optInt("talkTest")){
            case 1:effort="Easy effort. You said you could talk and sing.";break;
            case 2:effort="Moderate effort by your talk check. You could talk but not sing.";break;
            case 3:effort="Hard effort. If you meant to take it easy, pick a gentler pace next time.";break;
            default:effort="Effort not rated. Speed alone can’t tell whether a run was healthy.";
        }
        panel.addView(a.text(effort,15,a.WHITE));
        JSONArray gps=log.optJSONArray("speedSeries"),cadence=log.optJSONArray("cadenceSeries");
        boolean hasGps=gps!=null&&gps.length()>0;
        if(hasGps)chart(a.root,gps,log.optLong("seconds"),"GPS speed","km/h");
        if(cadence!=null&&cadence.length()>0)chart(a.root,cadence,log.optLong("seconds"),"Step cadence","steps/min");
        else if(!hasGps)a.root.addView(a.text("No GPS or step samples to graph for this workout.",14,a.MUTED));
        photoCard(log);
        a.button(a.root,"Back to workout history",()->a.show(2));
        a.button(a.root,"Back to Fitness",()->a.show(0));
    }
    private static boolean gpsSummary(JSONObject log){JSONArray speed=log.optJSONArray("speedSeries");return speed!=null&&speed.length()>0;}
    private void chart(LinearLayout parent,JSONArray points,long seconds,String title,String unit){
        LinearLayout panel=a.panel(parent,0xff645370);
        panel.addView(a.text(title,17,a.LILAC));
        TextView point=a.text("Tap the graph to read a sample.",13,a.MUTED);
        panel.addView(new CardioGraph(a,points,seconds,unit,point),new LinearLayout.LayoutParams(-1,a.dp(170)));
        panel.addView(point);
    }
    private static File photo(MainActivity a,String id){
        return id.matches("[0-9a-f-]{36}")?new File(a.getFilesDir(),"cardio-photo-"+id+".jpg"):null;
    }
    private JSONObject log(String id){
        JSONArray logs=Store.logs(a);
        for(int i=logs.length()-1;i>=0;i--){
            JSONObject x=logs.optJSONObject(i);if(x!=null&&x.optBoolean("cardio")&&id.equals(x.optString("id")))return x;
        }
        return null;
    }
    private void photoCard(JSONObject log){
        String id=log.optString("id");File file=photo(a,id);if(file==null)return;
        LinearLayout panel=a.panel(a.root,0xff645370);
        panel.addView(a.text("Workout photo · only on this phone",17,a.LILAC));
        if(file.isFile()){
            Bitmap image=BitmapFactory.decodeFile(file.getPath());
            if(image!=null){
                ImageView view=new ImageView(a);view.setImageBitmap(image);view.setContentDescription("Saved workout photo");
                view.setAdjustViewBounds(true);view.setMaxHeight(a.dp(300));panel.addView(view,new LinearLayout.LayoutParams(-1,-2));
            }
            a.button(panel,"Remove photo",()->new AlertDialog.Builder(a).setTitle("Remove this workout photo?")
                .setNegativeButton("Keep",null).setPositiveButton("Remove",(d,w)->{file.delete();summary(log);}).show());
        }
        a.button(panel,file.isFile()?"Replace workout photo":"Add workout photo",()->{
            a.p().edit().putString("cardio_photo_pending",id).apply();a.pick(23);
        });
    }
    void importPhoto(Intent data){
        String id=a.p().getString("cardio_photo_pending","");File file=photo(a,id);JSONObject log=log(id);
        a.p().edit().remove("cardio_photo_pending").apply();
        if(file==null||log==null||data==null||data.getData()==null)return;
        File temporary=new File(file.getPath()+".tmp");
        try{
            BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;
            try(InputStream in=a.getContentResolver().openInputStream(data.getData())){BitmapFactory.decodeStream(in,null,bounds);}
            if(bounds.outWidth<=0||bounds.outHeight<=0)throw new IOException();
            BitmapFactory.Options opts=new BitmapFactory.Options();opts.inSampleSize=1;
            while(Math.max(bounds.outWidth,bounds.outHeight)/opts.inSampleSize>1600)opts.inSampleSize*=2;
            Bitmap picture;
            try(InputStream in=a.getContentResolver().openInputStream(data.getData())){picture=BitmapFactory.decodeStream(in,null,opts);}
            if(picture==null)throw new IOException();
            try(FileOutputStream out=new FileOutputStream(temporary)){
                if(!picture.compress(Bitmap.CompressFormat.JPEG,88,out))throw new IOException();
            }finally{picture.recycle();}
            if(!temporary.renameTo(file))throw new IOException();
            summary(log);
        }catch(IOException|RuntimeException ex){temporary.delete();a.toast("Couldn’t save that workout photo.");}
    }
}
