package nz.fitness.tracker;
import android.app.*;import android.content.*;import android.os.*;import android.widget.*;import android.view.*;import org.json.*;import java.util.*;
final class Guided {
 static final String[] NAMES={"Bench press","Chest press","Incline press","Triceps pushdown","Lat pulldown","Seated row","Biceps curl","Hammer curl","Leg press","Leg extension","Leg curl","Calf raise","Shoulder press","Lateral raise","Cable crunch","Squat","Dumbbell row","Hip thrust","Pec deck","Cable fly","Romanian deadlift","Rear delt fly","Assisted pull-up","Triceps extension","Glute kickback","Abductor machine"};
 static final String[] TYPES={"Chest & triceps","Back & biceps","Legs & core","Shoulders & arms","Full body","Walking / cardio","Line dancing","Focus","Mobility","Rest"};
 static final String[][] ROUTINES={{"Bench press","Chest press","Triceps pushdown"},{"Lat pulldown","Seated row","Biceps curl"},{"Leg press","Leg curl","Leg extension","Calf raise","Cable crunch"},{"Shoulder press","Lateral raise","Biceps curl","Triceps extension"},{"Leg press","Chest press","Seated row"}};
 final MainActivity a; TextView timer; Handler h=new Handler(Looper.getMainLooper());
 Guided(MainActivity a){this.a=a;}
 android.content.SharedPreferences p(){return a.p();}
 JSONObject state(){try{return new JSONObject(p().getString("guided","{}"));}catch(Exception e){return new JSONObject();}}
 void save(JSONObject j){p().edit().putString("guided",j.toString()).commit();}
 void set(JSONObject j,String k,Object v){try{j.put(k,v);}catch(Exception e){throw new IllegalStateException(e);}}
 boolean active(){return state().has("routine");}
 void setup(boolean initial){a.show(4);a.heading(initial?"Set up your fitness profile":"Strength profile");a.root.addView(a.text("Enter a comfortable working weight in kg for roughly 8–12 controlled reps. Skip unknown or unavailable equipment. Never test a maximum lift.",15,a.MUTED));a.space(a.root,12);EditText name=a.field(a.root,"Display name",p().getString("name",""),false);if(initial)a.button(a.root,"Start without entering weights",()->{p().edit().putBoolean("onboarded",true).apply();a.show(1);EditText[] values=new EditText[NAMES.length];for(int i=0;i<NAMES.length;i++){String n=NAMES[i];values[i]=a.field(a.root,n+(n.equals("Biceps curl")||n.equals("Hammer curl")||n.equals("Lateral raise")||n.equals("Dumbbell row")?" (per dumbbell)":" (kg)"),savedKg(n),true);values[i].setInputType(8194);values[i].setHint("Unknown / skip");}a.button(a.root,"Save strength profile",()->{android.content.SharedPreferences.Editor ed=p().edit().putString("name",name.getText().toString().trim().isEmpty()?"Your profile":name.getText().toString().trim()).putBoolean("onboarded",true);for(int i=0;i<NAMES.length;i++){String v=values[i].getText().toString().trim();if(!v.isEmpty()&&!validKg(v)){values[i].setError("Enter a non-negative kg value");return;}if(!v.equals(savedKg(NAMES[i])))ed.putString("kg_"+NAMES[i],v).remove("last_kg_"+NAMES[i])
       .remove("steady_kg_"+NAMES[i]).remove("steady_days_"+NAMES[i]).remove("steady_day_"+NAMES[i]);}ed.apply();a.show(initial?1:0);});});}
 static boolean validKg(String s){try{double v=Double.parseDouble(s);return Double.isFinite(v)&&v>=0&&v<=1000;}catch(Exception e){return false;}}
 int type(String title){String t=title.toLowerCase(Locale.ROOT);if(t.contains("rest")||t.contains("recovery"))return 9;if(t.contains("chest"))return 0;if(t.contains("back"))return 1;if(t.contains("leg"))return 2;if(t.contains("arm")||t.contains("shoulder"))return 3;if(t.contains("dance"))return 6;if(t.contains("focus"))return 7;if(t.contains("mobility"))return 8;if(t.contains("walk")||t.contains("cardio"))return 5;return 4;}
 void pickMachine(){
  if(active()){a.show(5);return;}
  a.show(4);a.heading("Choose a machine");
  a.root.addView(a.text("Your last logged weight is remembered for each machine.",15,a.MUTED));
  a.button(a.root,"Add a machine",()->{
   LinearLayout form=a.form();EditText field=a.field(form,"Machine name","",false);
   AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Add a machine").setView(form).setNegativeButton("Cancel",null).setPositiveButton("Add",null).create();
   dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(w->{
    String name=field.getText().toString().trim();
    if(name.isEmpty()||name.length()>50||name.indexOf('\n')>=0||name.indexOf('\r')>=0){field.setError("Use a name of 1–50 characters.");return;}
    for(String n:machines())if(n.equalsIgnoreCase(name)){dialog.dismiss();preview(n,4,new String[]{n});return;}
    Set<String> custom=new TreeSet<>(p().getStringSet("custom_machines",Collections.emptySet()));
    custom.add(name);p().edit().putStringSet("custom_machines",custom).apply();
    dialog.dismiss();preview(name,4,new String[]{name});
   }));
   dialog.show();
  });
  for(String n:machines())a.button(a.root,n+" · "+load(n),()->preview(n,4,new String[]{n}));
  a.button(a.root,"Back",()->a.show(0));
 }
 List<String> machines(){
  List<String> all=new ArrayList<>(Arrays.asList(NAMES));
  all.addAll(new TreeSet<>(p().getStringSet("custom_machines",Collections.emptySet())));
  return all;
 }
 void begin(String title){
  if(active()){a.show(5);return;}
  int t=type(title);if(t==9){a.toast("Rest day — no workout required.");return;}
  preview(title,t,t<5?ROUTINES[t]:new String[]{TYPES[t]});
 }
 void preview(String title,int t,String[] ex){
  a.show(4);a.heading(title);
  int goal=a.trainingGoal(),base=TrainingCoach.reps(goal);JSONObject targets=new JSONObject();
  for(String n:ex){
   int target=Progression.repTarget(goal,p().getInt("walk_xp",0),p().getInt("steady_days_"+n,0));
   set(targets,n,target);
   LinearLayout l=a.panel(a.root,0);l.addView(a.text(n,18,a.WHITE));
   l.addView(a.text(t<5?"2 sets × "+target+" reps • "+load(n):"10 minutes, adjustable",14,a.MUTED));
   if(t<5&&target>base)l.addView(a.text("Optional rep unlocked. Keep "+base+" if that feels better.",13,a.LILAC));
  }
  a.button(a.root,"Begin workout",()->{
   JSONObject j=new JSONObject();set(j,"routine",title);set(j,"type",t);set(j,"exercises",new JSONArray(Arrays.asList(ex)));
   set(j,"targetReps",base);set(j,"machineTargets",targets);set(j,"trainingGoal",goal);
   set(j,"index",0);set(j,"set",0);set(j,"records",new JSONArray());set(j,"started",System.currentTimeMillis());
   set(j,"rest",0);set(j,"timedEnd",0);save(j);a.show(5);
  });a.button(a.root,"Back",()->a.show(0));
 }
 String savedKg(String n){return p().getString("last_kg_"+n,p().getString("kg_"+n,""));}
 String load(String n){String v=savedKg(n);return v.isEmpty()?"Weight not recorded yet":v+" kg last used";}
 void learn(String n,String kg,int reps,int goal,boolean comfortable){
  if(reps<=0||!validKg(kg))return;
  String day=Store.day(), old=p().getString("steady_kg_"+n,"");
  boolean same=validKg(old)&&Double.parseDouble(old)==Double.parseDouble(kg);
  android.content.SharedPreferences.Editor edit=p().edit().putString("last_kg_"+n,kg);
  if(!same||comfortable){
   boolean qualifying=comfortable&&reps>=TrainingCoach.reps(goal);
   int days=Progression.observedDays(p().getInt("steady_days_"+n,0),same,
     day.equals(p().getString("steady_day_"+n,"")),qualifying);
   edit.putString("steady_kg_"+n,kg).putInt("steady_days_"+n,days);
   if(qualifying)edit.putString("steady_day_"+n,day);
   else edit.remove("steady_day_"+n);
  }
  edit.apply();
 }
 String current(JSONObject j){return j.optJSONArray("exercises").optString(j.optInt("index"));}
 void render(){h.removeCallbacks(tick);h.removeCallbacks(activityTick);timer=null;JSONObject j=state();if(!j.has("routine")){a.button(a.root,"Start today's workout",()->begin(Store.plan(a,java.time.LocalDate.now().getDayOfWeek().getValue()-1)));return;}a.heading(j.optString("routine"));JSONArray ex=j.optJSONArray("exercises");int ix=j.optInt("index"),s=j.optInt("set"),t=j.optInt("type");if(ix>=ex.length()){summary(j,true);return;}String n=current(j);a.root.addView(a.text("Exercise "+(ix+1)+" of "+ex.length(),14,a.MUTED));long end=j.optLong("rest");if(end>System.currentTimeMillis()){a.heading("Rest time");timer=a.text("",48,a.MINT);a.root.addView(timer);a.root.addView(a.text("Up next: "+n+" · set "+(s+1),17,a.WHITE));a.button(a.root,"+ 15 seconds",()->adjust(15));a.button(a.root,"+ 30 seconds",()->adjust(30));a.button(a.root,"− 15 seconds",()->adjust(-15));a.button(a.root,"Skip rest",()->adjust(-99999));h.post(tick);}else{if(end>0){set(j,"rest",0);save(j);}a.heading(n);if(t<5){a.root.addView(a.text("SET "+(s+1)+" OF 2",17,a.PINK));int base=j.optInt("targetReps",10);JSONObject targets=j.optJSONObject("machineTargets");
 int target=targets==null?base:targets.optInt(n,base);
 a.root.addView(a.text(target+" REPS SUGGESTED",34,a.PINK));
 if(target>base)a.root.addView(a.text("Optional unlock · "+base+" reps is still fine",15,a.LILAC));EditText reps=a.field(a.root,"Actual repetitions",String.valueOf(target),true);String known=savedKg(n);
 EditText kg=a.field(a.root,known.isEmpty()?"What kg are you working with today?":"Working weight today (kg)",known,true);
 kg.setInputType(8194);kg.setHint("Leave blank if unknown");
 a.root.addView(a.text(known.isEmpty()?"I’ll remember this for "+n+". Use 0 if unloaded.":"Prefilled from your last logged weight. Change it if today is different.",13,a.MUTED));
 CheckBox comfort=new CheckBox(a);comfort.setText("This set felt comfortable");comfort.setTextColor(a.WHITE);a.root.addView(comfort);a.button(a.root,"Finished set",()->{try{int r=a.number(reps,0,1000);String k=kg.getText().toString().trim();if(!k.isEmpty()&&!validKg(k)){kg.setError("Invalid weight");return;}complete(j,r,k,0,comfort.isChecked());}catch(Exception e){reps.setError("Enter actual repetitions");}});a.button(a.root,"Skip set",()->complete(j,0,"",0,false));}else{a.root.addView(a.text("10 MINUTES",34,a.MINT));long timed=j.optLong("timedEnd");if(timed==0){a.button(a.root,"Start 10-minute timer",()->{JSONObject f=state();set(f,"timedEnd",System.currentTimeMillis()+600000);save(f);a.show(5);});}else{timer=a.text("",40,a.MINT);a.root.addView(timer);h.post(activityTick);}EditText mins=a.field(a.root,"Actual minutes","10",true);a.button(a.root,"Finished activity",()->{try{complete(j,0,"",a.number(mins,1,1440),false);}catch(Exception e){mins.setError("Enter minutes");}});}}a.button(a.root,"Resume later",()->a.show(0));a.button(a.root,"Quit workout",()->new AlertDialog.Builder(a).setTitle("End workout?").setMessage("Save completed sets as a partial session, or continue later.").setPositiveButton("Save partial",(d,w)->summary(state(),false)).setNegativeButton("Keep workout",null).show());}
 void complete(JSONObject j,int reps,String kg,int mins,boolean comfortable){JSONObject fresh=state();if(!fresh.has("routine")||fresh.optInt("index")!=j.optInt("index")||fresh.optInt("set")!=j.optInt("set")||fresh.optLong("rest")>System.currentTimeMillis())return;JSONObject r=new JSONObject();String n=current(fresh);set(r,"exercise",n);set(r,"reps",reps);set(r,"kg",kg);set(r,"minutes",mins);fresh.optJSONArray("records").put(r);int i=fresh.optInt("index"),s=fresh.optInt("set")+1;if(s>=2||fresh.optInt("type")>=5){i++;s=0;}set(fresh,"index",i);set(fresh,"set",s);learn(n,kg,reps,fresh.optInt("trainingGoal",0),comfortable);if(i<fresh.optJSONArray("exercises").length()){set(fresh,"rest",System.currentTimeMillis()+90000);save(fresh);RestAlarm.schedule(a,fresh.optLong("rest"));a.show(5);}else{save(fresh);a.show(5);}}
 void adjust(int secs){JSONObject j=state();long end=Math.max(System.currentTimeMillis(),j.optLong("rest")+secs*1000L);set(j,"rest",end);save(j);RestAlarm.schedule(a,end);a.show(5);}
 Runnable activityTick=new Runnable(){public void run(){if(a.page!=5||timer==null)return;long left=Math.max(0,(state().optLong("timedEnd")-System.currentTimeMillis()+999)/1000);timer.setText(left==0?"Time complete":String.format(Locale.ROOT,"%d:%02d",left/60,left%60));if(left>0)h.postDelayed(this,250);}};
 Runnable tick=new Runnable(){public void run(){if(a.page!=5)return;long left=Math.max(0,(state().optLong("rest")-System.currentTimeMillis()+999)/1000);if(left==0){a.show(5);return;}if(timer!=null)timer.setText(String.format(Locale.ROOT,"%d:%02d",left/60,left%60));h.postDelayed(this,200);}};
 void summary(JSONObject j,boolean finished){a.show(4);a.heading(finished?"Workout summary":"Partial workout");JSONArray records=j.optJSONArray("records");int total=0,done=0,mins=0;for(int i=0;i<records.length();i++){JSONObject r=records.optJSONObject(i);int reps=r.optInt("reps"),m=r.optInt("minutes");total+=reps;mins+=m;if(reps>0||m>0)done++;a.root.addView(a.text(r.optString("exercise")+" • "+(m>0?m+" min":reps+" reps")+" "+r.optString("kg"),15,a.WHITE));}a.space(a.root,12);a.root.addView(a.text(done+" recorded sets / activities · "+total+" reps",20,a.MINT));EditText energy=a.field(a.root,"Stamina after workout (optional 0–10)","",true);final int count=done,all=total,minutes=mins;a.button(a.root,"Save workout",()->{String v=energy.getText().toString().trim();if(!v.isEmpty()){try{p().edit().putInt("stamina",a.number(energy,0,10)).apply();}catch(Exception e){energy.setError("Enter 0–10");return;}}JSONObject l=new JSONObject();int t=j.optInt("type");set(l,"kind",finished&&count>0?(t<5?"Strength":t==6?"Line dancing":t==7?"Focus":t==8?"Mobility":"Cardio"):"Partial workout");set(l,"date",Store.day());set(l,"exercise",j.optString("routine"));set(l,"sets",count);set(l,"reps",all);set(l,"minutes",minutes);set(l,"records",records);Store.log(a,l);p().edit().remove("guided").commit();RestAlarm.schedule(a,0);a.show(0);});}
}
