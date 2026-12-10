package nz.fitness.tracker;
import android.app.*;import android.content.*;import android.os.*;import android.widget.*;import android.view.*;import org.json.*;import java.util.*;
final class Guided {
 static final String[] NAMES={"Bench press","Chest press","Incline press","Triceps pushdown","Lat pulldown","Seated row","Biceps curl","Hammer curl","Leg press","Leg extension","Leg curl","Calf raise","Shoulder press","Lateral raise","Cable crunch","Squat","Dumbbell row","Hip thrust","Pec deck","Cable fly","Romanian deadlift","Rear delt fly","Assisted pull-up","Triceps extension","Glute kickback","Abductor machine"};
 static final String[] TYPES={"Chest & triceps","Back & biceps","Legs & core","Shoulders & arms","Full body","Walking / cardio","Line dancing","Focus","Mobility","Rest"};
 static final String[][] ROUTINES={{"Bench press","Chest press","Triceps pushdown"},{"Lat pulldown","Seated row","Biceps curl"},{"Leg press","Leg curl","Leg extension","Calf raise","Cable crunch"},{"Shoulder press","Lateral raise","Biceps curl","Triceps extension"},{"Leg press","Chest press","Seated row"}};
 final MainActivity a; final CardioSession cardio; TextView timer; Handler h=new Handler(Looper.getMainLooper());
 Guided(MainActivity a){this.a=a;this.cardio=new CardioSession(this);}
 android.content.SharedPreferences p(){return a.p();}
 JSONObject state(){try{return new JSONObject(p().getString("guided","{}"));}catch(Exception e){return new JSONObject();}}
 void save(JSONObject j){p().edit().putString("guided",j.toString()).commit();}
 void set(JSONObject j,String k,Object v){try{j.put(k,v);}catch(Exception e){throw new IllegalStateException(e);}}
 boolean active(){return state().has("routine");}
 void setup(boolean initial){a.show(4);a.heading(initial?"Set up your fitness profile":"Strength profile");a.root.addView(a.text("Enter a comfortable working weight in kg for roughly 8–12 controlled reps. Skip unknown or unavailable equipment. Never test a maximum lift.",15,a.MUTED));a.space(a.root,12);EditText name=a.field(a.root,"Display name",p().getString("name",""),false);if(initial)a.button(a.root,"Start without entering weights",()->{p().edit().putBoolean("onboarded",true).apply();a.show(1);EditText[] values=new EditText[NAMES.length];for(int i=0;i<NAMES.length;i++){String n=NAMES[i];values[i]=a.field(a.root,n+(n.equals("Biceps curl")||n.equals("Hammer curl")||n.equals("Lateral raise")||n.equals("Dumbbell row")?" (per dumbbell)":" (kg)"),savedKg(n),true);values[i].setInputType(8194);values[i].setHint("Unknown / skip");}a.button(a.root,"Save strength profile",()->{android.content.SharedPreferences.Editor ed=p().edit().putString("name",name.getText().toString().trim().isEmpty()?"Your profile":name.getText().toString().trim()).putBoolean("onboarded",true);for(int i=0;i<NAMES.length;i++){String v=values[i].getText().toString().trim();if(!v.isEmpty()&&!validKg(v)){values[i].setError("Enter a non-negative kg value");return;}if(!v.equals(savedKg(NAMES[i])))ed.putString("kg_"+NAMES[i],v).remove("last_kg_"+NAMES[i])
       .remove("rep_observation_"+NAMES[i]).remove("steady_kg_"+NAMES[i]).remove("steady_days_"+NAMES[i]).remove("steady_day_"+NAMES[i]);}ed.apply();a.show(initial?1:0);});});}
 static boolean validKg(String s){try{double v=Double.parseDouble(s);return Double.isFinite(v)&&v>=0&&v<=1000;}catch(Exception e){return false;}}
 int type(String title){String t=title.toLowerCase(Locale.ROOT);if(t.contains("rest")||t.contains("recovery"))return 9;if(t.contains("chest"))return 0;if(t.contains("back"))return 1;if(t.contains("leg"))return 2;if(t.contains("arm")||t.contains("shoulder"))return 3;if(t.contains("danc"))return 6;if(t.contains("focus"))return 7;if(t.contains("mobility"))return 8;if(t.contains("walk")||t.contains("run")||t.contains("cardio"))return 5;return 4;}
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
  a.backButton(a.root,"Back",()->a.show(0));
 }
 List<String> machines(){
  List<String> all=new ArrayList<>(Arrays.asList(NAMES));
  all.addAll(new TreeSet<>(p().getStringSet("custom_machines",Collections.emptySet())));
  return all;
 }
 void begin(String title){
  if(active()){a.show(5);return;}
  int t=type(title);if(t==7){a.show(FitnessRoutes.FOCUS);return;}if(t==9){a.toast("Rest day — no workout required.");return;}
  preview(title,t,t<5?ROUTINES[t]:new String[]{TYPES[t]});
 }
 static final class RepPlan {
  final int target; final String reason;
  RepPlan(int target,String reason){this.target=target;this.reason=reason;}
 }
 RepPlan repsFor(String name,int goal,JSONArray logs){
  int unlocked=Progression.repTarget(goal,p().getInt("walk_xp",0),p().getInt("steady_days_"+name,0));
  String kg=savedKg(name);
  int base=TrainingCoach.reps(goal);
  if(kg.isEmpty())return new RepPlan(base,"Starting estimate. Log your working weight and actual reps to personalise it.");
  try {
   JSONObject o=new JSONObject(p().getString("rep_observation_"+name,"{}"));
   if(RepCoach.sameWeight(o.optString("kg"),kg)&&o.optInt("reps")>0)
    return new RepPlan(RepCoach.nextWorkout(unlocked,base,o.optInt("reps"),o.optBoolean("comfortable")),
     "Based on your last planned set: "+o.optInt("reps")+" reps at "+kg+" kg"
     +(o.optBoolean("comfortable")?" (comfortable).":" (not marked comfortable)."));
  } catch(JSONException ignored) {}
  for(int i=logs.length()-1;i>=0;i--) {
   JSONObject log=logs.optJSONObject(i);
   if(log==null||log.optInt("mode")!=WorkoutReadiness.PLANNED)continue;
   JSONArray sets=log.optJSONArray("records");
   if(sets!=null) {
    for(int j=sets.length()-1;j>=0;j--) {
     JSONObject set=sets.optJSONObject(j);
     if(set!=null&&name.equalsIgnoreCase(set.optString("exercise"))&&set.optInt("reps")>0
       &&RepCoach.sameWeight(set.optString("kg"),kg))
      return new RepPlan(Math.min(unlocked,set.optInt("reps")),"Based on your logged sets at "+kg+" kg.");
    }
   } else if("Strength".equals(log.optString("kind"))&&name.equalsIgnoreCase(log.optString("exercise"))
     &&log.optInt("sets")>0&&log.optInt("reps")>0&&RepCoach.sameWeight(log.optString("load"),kg)) {
    return new RepPlan(RepCoach.suggested(unlocked,log.optInt("reps"),log.optInt("effort")<8),
     "Based on your manually logged reps at "+kg+" kg.");
   }
  }
  return new RepPlan(base,"Starting estimate for this weight. Log a set to personalise it.");
 }
 void preview(String title,int t,String[] ex){
  a.show(4);a.heading(title);
  int goal=a.trainingGoal();JSONObject targets=new JSONObject();JSONArray history=t<5?Store.logs(a):new JSONArray();
  for(String n:ex){
   RepPlan plan=t<5?repsFor(n,goal,history):new RepPlan(TrainingCoach.reps(goal),"");
   int target=plan.target;set(targets,n,target);
   LinearLayout l=a.panel(a.root,0);l.addView(a.text(n,18,a.WHITE));
   l.addView(a.text(t<5?"2 sets × "+target+" reps • "+load(n):t==6?"Live elapsed time and dance counter":"10 minutes, adjustable",14,a.MUTED));
   if(t<5)l.addView(a.text(plan.reason,13,a.LILAC));
  }
  a.button(a.root,"Check how I feel  ›",()->readiness(title,t,ex,goal,targets));
  a.backButton(a.root,"Back",()->a.show(0));
 }
 void readiness(String title,int t,String[] ex,int goal,JSONObject targets){
  a.show(4);a.heading("Before you train");
  LinearLayout card=a.panel(a.root,0xff645370),line=a.row(),left=a.col();
  left.addView(a.text("How exhausted are you?",19,a.WHITE));
  a.space(left,6);TextView rating=a.text("Choose 0–10",15,a.LILAC);left.addView(rating);
  line.addView(left,new LinearLayout.LayoutParams(0,-2,1));
  MainActivity.Ring dial=a.new Ring(a.LILAC,0,"◉");
  dial.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  line.addView(dial,new LinearLayout.LayoutParams(a.dp(66),a.dp(66)));card.addView(line);
  EditText input=a.field(card,"0 = fresh · 10 = exhausted","",true);input.setHint("0–10");
  input.addTextChangedListener(new android.text.TextWatcher(){
   public void beforeTextChanged(CharSequence s,int a,int c,int f){}
   public void onTextChanged(CharSequence s,int start,int before,int count){
    int n=-1;try{n=Integer.parseInt(s.toString());}catch(NumberFormatException ignored){}
    rating.setText(n>=0&&n<=10?n+"/10 exhaustion":"Choose 0–10");
    dial.progress=n>=0&&n<=10?n/10f:0f;dial.invalidate();
   }
   public void afterTextChanged(android.text.Editable e){}
  });
  a.sleepCheck.workoutHint(card);
  long last=a.shakes.latest();
  if(last>0)card.addView(a.text("Last shake: "+Shakes.elapsed(System.currentTimeMillis(),last)
    +". The timer tracks time, not when you’re ready to train.",14,a.MUTED));
  CheckBox full=a.soundCheck();full.setText("I feel full or uncomfortable");full.setTextColor(a.WHITE);card.addView(full);
  a.button(card,"See my options",()->{
   int fatigue;try{fatigue=a.number(input,0,10);}catch(Exception e){input.setError("Enter an exhaustion rating from 0 to 10.");return;}
   boolean uncomfortable=full.isChecked();
   int mode=WorkoutReadiness.suggest(fatigue,uncomfortable);
   if(mode==WorkoutReadiness.PLANNED){
    new AlertDialog.Builder(a).setTitle("How would you like to train?")
      .setMessage("Start your planned session, or pick fewer sets and reps today.")
      .setPositiveButton("Start planned",(d,w)->startSession(title,t,ex,goal,targets,fatigue,uncomfortable,mode))
      .setNeutralButton("Go lighter",(d,w)->startSession(title,t,ex,goal,targets,fatigue,uncomfortable,WorkoutReadiness.LIGHT))
      .setNegativeButton("Not now",null).show();
   }else if(mode==WorkoutReadiness.LIGHT){
    new AlertDialog.Builder(a).setTitle("Try a lighter session?")
      .setMessage(t<5?"One set per exercise, fewer suggested reps, and more rest. The app won’t increase your weights.":t==6?"Dance at your own pace. You can end the recording whenever you want.":"A five-minute session instead of ten.")
      .setPositiveButton("Start lighter",(d,w)->startSession(title,t,ex,goal,targets,fatigue,uncomfortable,mode))
      .setNeutralButton("Keep original",(d,w)->startSession(title,t,ex,goal,targets,fatigue,uncomfortable,WorkoutReadiness.PLANNED))
      .setNegativeButton("Not now",null).show();
   }else{
    new AlertDialog.Builder(a).setTitle("Take a break or keep it gentle")
      .setMessage("You can pause for now or swap the planned exercises for five minutes of gentle mobility if that feels comfortable.")
      .setPositiveButton("Gentle mobility",(d,w)->startSession("Gentle mobility",8,new String[]{"Gentle mobility"},goal,new JSONObject(),fatigue,uncomfortable,mode))
      .setNegativeButton("Pause workout",(d,w)->a.show(0)).show();
   }
  });
  a.backButton(a.root,"Back to plan",()->preview(title,t,ex));
 }
 void startSession(String title,int t,String[] ex,int goal,JSONObject targets,int fatigue,boolean uncomfortable,int mode){
  SmartPlan.recordCheckIn(a,fatigue);
  if(t==5){cardio.setup(title,fatigue,mode);return;}
  JSONObject j=new JSONObject(), adjusted=new JSONObject();
  int base=TrainingCoach.reps(goal);
  for(String n:ex)set(adjusted,n,WorkoutReadiness.reps(targets.optInt(n,base),mode));
  set(j,"routine",title);set(j,"type",t);set(j,"exercises",new JSONArray(Arrays.asList(ex)));
  set(j,"targetReps",WorkoutReadiness.reps(base,mode));set(j,"machineTargets",adjusted);set(j,"trainingGoal",goal);
  set(j,"mode",mode);set(j,"exhaustion",fatigue);set(j,"uncomfortable",uncomfortable);
  set(j,"setsPerExercise",WorkoutReadiness.sets(mode));set(j,"activityMinutes",WorkoutReadiness.minutes(mode));
  set(j,"restSeconds",WorkoutReadiness.restSeconds(mode));set(j,"index",0);set(j,"set",0);
  set(j,"records",new JSONArray());set(j,"started",System.currentTimeMillis());
  if(t==6){set(j,"dances",0);set(j,"danceTarget",p().getInt("dance_target",0));}set(j,"rest",0);set(j,"timedEnd",0);
  save(j);a.show(5);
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
 void render(){h.removeCallbacks(tick);h.removeCallbacks(activityTick);h.removeCallbacks(danceTick);timer=null;JSONObject j=state();if(!j.has("routine")){a.button(a.root,"Start today's workout",()->begin(Store.plan(a,java.time.LocalDate.now().getDayOfWeek().getValue()-1)));return;}a.heading(j.optString("routine"));if(j.optBoolean("cardio_v8")){cardio.render(j);return;}if(j.optInt("type")==6){renderDance(j);return;}JSONArray ex=j.optJSONArray("exercises");int ix=j.optInt("index"),s=j.optInt("set"),t=j.optInt("type");if(ix>=ex.length()){summary(j,true);return;}String n=current(j);LinearLayout sessionCard=a.panel(a.root,0xff645370);
 a.root.addView(a.text("Exercise "+(ix+1)+" of "+ex.length(),14,a.MUTED));
 if(j.has("exhaustion"))sessionCard.addView(a.text("Started at "+j.optInt("exhaustion")+"/10 exhaustion · "+
  (j.optInt("mode")==WorkoutReadiness.LIGHT?"Lighter session":j.optInt("mode")==WorkoutReadiness.GENTLE?"Gentle mobility":"Planned session"),14,a.LILAC));long end=j.optLong("rest");if(end>System.currentTimeMillis()){a.heading("Rest time");timer=a.text("",48,a.MINT);a.root.addView(timer);a.root.addView(a.text("Up next: "+n+" · set "+(s+1),17,a.WHITE));a.button(a.root,"+ 15 seconds",()->adjust(15));a.button(a.root,"+ 30 seconds",()->adjust(30));a.button(a.root,"− 15 seconds",()->adjust(-15));a.button(a.root,"Skip rest",()->adjust(-99999));h.post(tick);}else{if(end>0){set(j,"rest",0);save(j);}a.heading(n);if(t<5){sessionCard.addView(a.text("SET "+(s+1)+" OF "+j.optInt("setsPerExercise",2),17,a.PINK));int base=j.optInt("targetReps",10);JSONObject targets=j.optJSONObject("machineTargets");
 int target=targets==null?base:targets.optInt(n,base);
 sessionCard.addView(a.text(target+" REPS SUGGESTED",30,a.PINK));
 a.root.addView(a.text("Log what you actually do. You can stop short of the suggestion.",14,a.LILAC));EditText reps=a.field(a.root,"Actual repetitions",String.valueOf(target),true);String known=savedKg(n);
 EditText kg=a.field(a.root,known.isEmpty()?"What kg are you working with today?":"Working weight today (kg)",known,true);
 kg.setInputType(8194);kg.setHint("Leave blank if unknown");
 a.root.addView(a.text(known.isEmpty()?"I’ll remember this for "+n+". Use 0 if unloaded.":"Prefilled from your last logged weight. Change it if today is different.",13,a.MUTED));
 CheckBox comfort=a.soundCheck();comfort.setText("This set felt comfortable");comfort.setTextColor(a.WHITE);a.root.addView(comfort);a.button(a.root,"Finished set",()->{try{int r=a.number(reps,0,1000);String k=kg.getText().toString().trim();if(!k.isEmpty()&&!validKg(k)){kg.setError("Invalid weight");return;}complete(j,r,k,0,comfort.isChecked());}catch(Exception e){reps.setError("Enter actual repetitions");}});a.button(a.root,"Skip set",()->complete(j,0,"",0,false));}else{int minutes=j.optInt("activityMinutes",10);sessionCard.addView(a.text(minutes+" MINUTES",34,a.MINT));long timed=j.optLong("timedEnd");if(timed==0){a.button(a.root,"Start "+minutes+"-minute timer",()->{JSONObject f=state();set(f,"timedEnd",System.currentTimeMillis()+minutes*60_000L);save(f);a.show(5);});}else{timer=a.text("",40,a.MINT);a.root.addView(timer);h.post(activityTick);}EditText mins=a.field(a.root,"Actual minutes",String.valueOf(minutes),true);a.button(a.root,"Finished activity",()->{try{complete(j,0,"",a.number(mins,1,1440),false);}catch(Exception e){mins.setError("Enter minutes");}});}}a.button(a.root,"Resume later",()->a.show(0));a.button(a.root,"Quit workout",()->new AlertDialog.Builder(a).setTitle("End workout?").setMessage("Save completed sets as a partial session, or continue later.").setPositiveButton("Save partial",(d,w)->summary(state(),false)).setNegativeButton("Keep workout",null).show());}
 static String danceTime(long seconds){
  return String.format(Locale.getDefault(),"%d:%02d",Math.max(0,seconds)/60,Math.max(0,seconds)%60);
 }
 long danceSeconds(JSONObject j){return Math.max(0,(System.currentTimeMillis()-j.optLong("started",System.currentTimeMillis()))/1000);}
 void renderDance(JSONObject j){
  LinearLayout panel=a.panel(a.root,0xff645370),row=a.row(),info=a.col();
  int count=j.optInt("dances"),target=j.optInt("danceTarget");
  TextView total=a.text(count+" dances",30,a.PINK);total.setTypeface(null,android.graphics.Typeface.BOLD);info.addView(total);
  a.space(info,6);timer=a.text("Elapsed · "+danceTime(danceSeconds(j)),16,a.MINT);info.addView(timer);
  a.space(info,5);info.addView(a.text(target>0?"Personal target: "+target:"No personal target set",13,a.MUTED));
  row.addView(info,new LinearLayout.LayoutParams(0,-2,1));
  MainActivity.Ring ring=a.new Ring(a.PINK,target>0?Math.min(1f,count/(float)target):0f,"♪");
  ring.setContentDescription(target>0?count+" out of "+target+" dances":"Dance counter");
  row.addView(ring,new LinearLayout.LayoutParams(a.dp(72),a.dp(72)));
  panel.addView(row);
  a.button(panel,"+ 1 dance",()->changeDances(1));
  a.button(panel,"− 1 dance",()->changeDances(-1));
  a.button(panel,target>0?"Edit dance target":"Set optional dance target",this::danceTarget);
  a.button(a.root,"End workout",this::endDance);
  a.button(a.root,"Keep recording in the background",()->a.show(0));
  a.root.addView(a.text("The timer keeps running while you’re away. Tap +1 after a dance, or enter the final total when you end.",14,a.MUTED));
  h.post(danceTick);
 }
 void changeDances(int delta){
  JSONObject j=state();if(j.optInt("type")!=6)return;
  set(j,"dances",Math.max(0,Math.min(999,j.optInt("dances")+delta)));save(j);a.show(5);
 }
 void danceTarget(){
  JSONObject current=state();
  LinearLayout f=a.form();EditText n=a.field(f,"Optional number of dances · 0 to clear",String.valueOf(current.optInt("danceTarget")),true);
  AlertDialog dialog=new AlertDialog.Builder(a).setTitle("My dance target").setView(f)
    .setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
  dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(w->{
   try{int goal=a.number(n,0,999);JSONObject j=state();if(j.optInt("type")!=6)return;
    set(j,"danceTarget",goal);save(j);p().edit().putInt("dance_target",goal).apply();dialog.dismiss();a.show(5);
   }catch(Exception e){n.setError("Enter 0 to 999.");}
  }));
  dialog.show();
 }
 void endDance(){
  JSONObject current=state();
  LinearLayout form=a.form();EditText count=a.field(form,"How many dances did you do?",String.valueOf(current.optInt("dances")),true);
  AlertDialog dialog=new AlertDialog.Builder(a).setTitle("End line dancing").setView(form)
    .setNegativeButton("Keep recording",null).setPositiveButton("End & save",null).create();
  dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(w->{
   int dances;
   try{dances=a.number(count,0,999);}catch(Exception e){count.setError("Enter 0 to 999 dances.");return;}
   JSONObject j=state();if(j.optInt("type")!=6)return;
   long seconds=danceSeconds(j);int target=j.optInt("danceTarget");
   JSONObject log=new JSONObject();
   set(log,"kind","Line dancing");set(log,"exercise","Line dancing");set(log,"date",Store.day());
   set(log,"minutes",Math.min(1440,seconds/60));set(log,"seconds",seconds);
   set(log,"dances",dances);set(log,"danceTarget",target);
   if(j.has("exhaustion")){set(log,"exhaustion",j.optInt("exhaustion"));set(log,"mode",j.optInt("mode"));}
   Store.log(a,log);p().edit().remove("guided").commit();RestAlarm.schedule(a,0);
   a.sparkles.play(target>0&&dances>=target?Sparkles.GOAL:Sparkles.WORKOUT);
   dialog.dismiss();a.show(4);a.heading("Dance workout saved");
   LinearLayout card=a.panel(a.root,0xff645370);
   card.addView(a.text(dances+" dances · "+danceTime(seconds),24,a.PINK));a.space(card,8);
   card.addView(a.text(WorkoutSlot.danceFeedback(dances,target),16,a.WHITE));
   a.button(a.root,"Open workout history",()->a.show(2));a.backButton(a.root,"Back to Fitness",()->a.show(0));
  }));
  dialog.show();
 }
 Runnable danceTick=new Runnable(){
  @Override public void run(){
   if(a.page!=5||timer==null)return;
   JSONObject j=state();if(j.optInt("type")!=6)return;
   timer.setText("Elapsed · "+danceTime(danceSeconds(j)));
   h.postDelayed(this,1000);
  }
 };
 void complete(JSONObject j,int reps,String kg,int mins,boolean comfortable){JSONObject fresh=state();if(!fresh.has("routine")||fresh.optInt("index")!=j.optInt("index")||fresh.optInt("set")!=j.optInt("set")||fresh.optLong("rest")>System.currentTimeMillis())return;JSONObject r=new JSONObject();String n=current(fresh);set(r,"exercise",n);set(r,"reps",reps);set(r,"kg",kg);set(r,"minutes",mins);set(r,"comfortable",comfortable);fresh.optJSONArray("records").put(r);
 int i=fresh.optInt("index"),s=fresh.optInt("set")+1;
 if(fresh.optInt("type")<5 && reps>0 && validKg(kg)){
  if(fresh.optInt("mode")==WorkoutReadiness.PLANNED){
   JSONObject observation=new JSONObject();set(observation,"reps",reps);set(observation,"kg",kg);set(observation,"comfortable",comfortable);
   p().edit().putString("rep_observation_"+n,observation.toString()).apply();
  }
  JSONObject targetMap=fresh.optJSONObject("machineTargets");
  if(targetMap!=null&&s<fresh.optInt("setsPerExercise",2)){
   set(targetMap,n,RepCoach.sameSession(targetMap.optInt(n,fresh.optInt("targetReps",10)),reps,comfortable));
  }
 }
 if(s>=fresh.optInt("setsPerExercise",2)||fresh.optInt("type")>=5){i++;s=0;}set(fresh,"index",i);set(fresh,"set",s);learn(n,kg,reps,fresh.optInt("trainingGoal",0),comfortable&&fresh.optInt("mode")==WorkoutReadiness.PLANNED);if(reps>0||mins>0)a.sparkles.play(Sparkles.SET);if(i<fresh.optJSONArray("exercises").length()){set(fresh,"rest",System.currentTimeMillis()+fresh.optInt("restSeconds",90)*1000L);save(fresh);RestAlarm.schedule(a,fresh.optLong("rest"));a.show(5);}else{save(fresh);a.show(5);}}
 void adjust(int secs){JSONObject j=state();long end=Math.max(System.currentTimeMillis(),j.optLong("rest")+secs*1000L);set(j,"rest",end);save(j);RestAlarm.schedule(a,end);a.show(5);}
 Runnable activityTick=new Runnable(){public void run(){if(a.page!=5||timer==null)return;long left=Math.max(0,(state().optLong("timedEnd")-System.currentTimeMillis()+999)/1000);timer.setText(left==0?"Time complete":String.format(Locale.ROOT,"%d:%02d",left/60,left%60));if(left>0)h.postDelayed(this,250);}};
 Runnable tick=new Runnable(){public void run(){if(a.page!=5)return;long left=Math.max(0,(state().optLong("rest")-System.currentTimeMillis()+999)/1000);if(left==0){a.show(5);return;}if(timer!=null)timer.setText(String.format(Locale.ROOT,"%d:%02d",left/60,left%60));h.postDelayed(this,200);}};
 void summary(JSONObject j,boolean finished){a.show(4);a.heading(finished?"Workout summary":"Partial workout");JSONArray records=j.optJSONArray("records");int total=0,done=0,mins=0;for(int i=0;i<records.length();i++){JSONObject r=records.optJSONObject(i);int reps=r.optInt("reps"),m=r.optInt("minutes");total+=reps;mins+=m;if(reps>0||m>0)done++;a.root.addView(a.text(r.optString("exercise")+" • "+(m>0?m+" min":reps+" reps")+" "+r.optString("kg"),15,a.WHITE));}a.space(a.root,12);a.root.addView(a.text(done+" recorded sets / activities · "+total+" reps",20,a.MINT));EditText energy=a.field(a.root,"Stamina after workout (optional 0–10)","",true);final int count=done,all=total,minutes=mins;a.button(a.root,"Save workout",()->{String v=energy.getText().toString().trim();if(!v.isEmpty()){try{p().edit().putInt("stamina",a.number(energy,0,10)).apply();}catch(Exception e){energy.setError("Enter 0–10");return;}}JSONObject l=new JSONObject();int t=j.optInt("type");set(l,"kind",finished&&count>0?(t<5?"Strength":t==6?"Line dancing":t==7?"Focus":t==8?"Mobility":"Cardio"):"Partial workout");set(l,"date",Store.day());set(l,"exercise",j.optString("routine"));set(l,"sets",count);set(l,"reps",all);set(l,"minutes",minutes);set(l,"records",records);if(j.has("exhaustion")){set(l,"exhaustion",j.optInt("exhaustion"));set(l,"mode",j.optInt("mode"));}Store.log(a,l);p().edit().remove("guided").commit();RestAlarm.schedule(a,0);a.show(0);if(count>0)a.sparkles.play(Sparkles.WORKOUT);});}
}
