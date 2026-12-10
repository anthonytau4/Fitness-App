package nz.fitness.tracker;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class FoodLog {
 final MainActivity a;
 private LocalDate proteinDay=LocalDate.now();
 private LocalDate foodDay=LocalDate.now();
 final ProteinTrend trend;
 FoodLog(MainActivity a){this.a=a;trend=new ProteinTrend(a);}
 int target(){return a.p().getInt("food_reference",0);}
 String key(LocalDate date){return "intake_"+date;}
 JSONArray entries(LocalDate date){try{return new JSONArray(a.p().getString(key(date),"[]"));}catch(Exception e){return new JSONArray();}}
 void store(LocalDate date,JSONArray entries){if(entries.length()==0)a.p().edit().remove(key(date)).apply();else a.p().edit().putString(key(date),entries.toString()).apply();}
 int total(JSONArray logs){long n=0;for(int i=0;i<logs.length();i++){JSONObject x=logs.optJSONObject(i);if(x!=null)n+=Math.max(0,x.optInt("kcal"));}return (int)Math.min(n,Integer.MAX_VALUE);}
 String amount(int n){return String.format(Locale.getDefault(),"%,d kcal",n);}
 double proteinTarget(){return Double.longBitsToDouble(a.p().getLong("food_protein_target",0));}
 int known(JSONArray rows,String key){int n=0;for(int i=0;i<rows.length();i++){JSONObject x=rows.optJSONObject(i);if(x!=null&&x.has(key))n++;}return n;}
 double protein(JSONArray rows){
  double total=0;
  for(int i=0;i<rows.length();i++){JSONObject x=rows.optJSONObject(i);if(x!=null)total+=Math.max(0,x.optDouble("protein",0));}
  return total;
 }
 void proteinCard(LinearLayout host,boolean detailed){
  JSONArray list=entries(LocalDate.now());double amount=protein(list),goal=proteinTarget();
  LinearLayout panel=a.panel(host,0xff49645a),row=a.row(),left=a.col();
  left.addView(a.text("Daily protein",17,a.MINT));a.space(left,6);
  left.addView(a.text(known(list,"protein")==0?"Nothing logged today":Shakes.grams(amount)+" logged today",17,a.WHITE));
  a.space(left,6);left.addView(a.text(goal>0?"Your target: "+Shakes.grams(goal):"Meals, snacks and shakes",13,a.MUTED));
  row.addView(left,new LinearLayout.LayoutParams(0,-2,1));
  MainActivity.Ring ring=a.new Ring(a.MINT,ProteinMath.progress(amount,goal),"P");
  ring.setContentDescription(goal>0?Shakes.grams(amount)+" of "+Shakes.grams(goal)+" logged":Shakes.grams(amount)+" logged");
  row.addView(ring,new LinearLayout.LayoutParams(a.dp(66),a.dp(66)));panel.addView(row);
  if(detailed){
   a.button(panel,"Protein log: edit or backfill  ›",this::openProteinLog);
   a.button(panel,"Log protein from a meal or snack",()->edit(LocalDate.now(),-1));
   a.button(panel,goal>0?"Edit my protein target":"Set an optional protein target",this::proteinReference);
  }else a.button(panel,"Open protein log",this::openProteinLog);
 }
 void openProteinLog(){showProteinDay(LocalDate.now());}
 private void showProteinDay(LocalDate date){
  if(!ProteinMath.canLog(date,LocalDate.now()))return;
  proteinDay=date;a.show(FitnessRoutes.PROTEIN_LOG);
 }
 private void selectProteinDate(){
  LocalDate date=proteinDay;
  DatePickerDialog picker=new DatePickerDialog(a,(view,y,m,d)->showProteinDay(LocalDate.of(y,m+1,d)),
    date.getYear(),date.getMonthValue()-1,date.getDayOfMonth());
  picker.getDatePicker().setMaxDate(System.currentTimeMillis());
  picker.show();
 }
 void renderProteinLog(){
  a.heading("Protein log");
  LocalDate day=proteinDay, today=LocalDate.now();
  JSONArray list=entries(day);
  LinearLayout summary=a.panel(a.root,0xff49645a);
  String selected=day.format(DateTimeFormatter.ofPattern("EEE, d MMM uuuu",Locale.getDefault()));
  summary.addView(a.text(known(list,"protein")==0?"No protein logged":Shakes.grams(protein(list))+" protein logged",22,a.MINT));
  a.space(summary,6);
  summary.addView(a.text("Pick a day to correct an entry or log one you missed.",14,a.MUTED));
  a.button(summary,(day.equals(today)?"Today · ":"")+selected+"  ▾",this::selectProteinDate);
  if(!day.equals(today))a.backButton(summary,"Back to today",()->showProteinDay(LocalDate.now()));
  a.button(summary,"Log a meal or snack",()->edit(day,-1,"","",FitnessRoutes.PROTEIN_LOG));
  a.button(summary,"Log a protein shake",()->a.shakes.edit(day,-1,FitnessRoutes.PROTEIN_LOG));
  trend.render(a.root);
  a.label("Entries on "+selected);
  if(list.length()==0)a.root.addView(a.text("Nothing logged for this date yet.",14,a.MUTED));
  for(int i=list.length()-1;i>=0;i--){
   JSONObject entry=list.optJSONObject(i);if(entry==null)continue;final int index=i;
   LinearLayout row=a.panel(a.root,0);
   row.addView(a.text(describe(entry),16,a.WHITE));
   TextView action=a.button(row,entry.has("protein")?"Edit protein entry":"Add protein to this entry",
     ()->edit(day,index,"","",FitnessRoutes.PROTEIN_LOG));
   action.setContentDescription(action.getText()+" · "+describe(entry));
  }
 }
 void proteinReference(){
  LinearLayout form=a.form();
  form.addView(a.text("Enter a daily target you already use. Fitness doesn’t prescribe how much protein to eat.",14,a.MUTED));
  double previous=proteinTarget();EditText field=a.field(form,"Daily protein grams",previous>0?String.valueOf(previous):"",true);field.setInputType(8194);
  AlertDialog dialog=new AlertDialog.Builder(a).setTitle("My protein target").setView(form)
    .setNeutralButton("Clear target",(d,w)->{a.p().edit().remove("food_protein_target").apply();a.show(6);})
    .setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
  dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(w->{
   try{double goal=ProteinMath.grams(field.getText().toString(),true);if(goal<=0)throw new IllegalArgumentException();
    a.p().edit().putLong("food_protein_target",Double.doubleToLongBits(goal)).apply();dialog.dismiss();a.show(6);
   }catch(IllegalArgumentException ex){field.setError("Enter a positive number of grams.");}
  }));
  dialog.show();
 }
 void card(LinearLayout host){
  daily(host,LocalDate.now());
 }
 private void daily(LinearLayout host,LocalDate date){
  JSONArray list=entries(date);int kcal=total(list),ref=target();
  double grams=protein(list),proteinGoal=proteinTarget();
  LinearLayout panel=a.panel(host,0xff6f5b50),row=a.row();
  panel.addView(a.text(date.equals(LocalDate.now())?"Today’s nutrition":date.format(DateTimeFormatter.ofPattern("EEE, d MMM",Locale.getDefault())),20,a.WHITE));
  a.space(panel,8);
  metric(row,"Calories",known(list,"kcal")>0?amount(kcal):"Not logged",a.PEACH,ref>0?Math.min(1f,kcal/(float)ref):0,"C");
  metric(row,"Protein",known(list,"protein")>0?Shakes.grams(grams):"Not logged",a.MINT,ProteinMath.progress(grams,proteinGoal),"P");
  panel.addView(row);
  if(a.page!=FitnessRoutes.FOOD){
   a.button(panel,"Log meal photo",()->a.meals.choose(date));
   a.button(panel,"Open daily food log",()->{foodDay=LocalDate.now();a.show(FitnessRoutes.FOOD);});
   a.button(panel,"Protein history and corrections",this::openProteinLog);
  }else{
   a.button(panel,"Log meal photo",()->a.meals.choose(date));
   a.button(panel,"Log a meal or snack manually",()->edit(date,-1));
   a.button(panel,"Log a protein shake",()->a.shakes.edit(date,-1,FitnessRoutes.FOOD));
  }
 }
 private void metric(LinearLayout row,String label,String value,int tone,float progress,String mark){
  LinearLayout box=a.col();box.setGravity(android.view.Gravity.CENTER_HORIZONTAL);
  MainActivity.Ring ring=a.new Ring(tone,progress,mark);
  ring.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO);
  box.addView(ring,new LinearLayout.LayoutParams(a.dp(62),a.dp(62)));
  a.space(box,4);box.addView(a.text(label,14,tone));box.addView(a.text(value,17,a.WHITE));
  row.addView(box,new LinearLayout.LayoutParams(0,-2,1));
 }
 private void pickFoodDay(){
  DatePickerDialog picker=new DatePickerDialog(a,(v,y,m,d)->{foodDay=LocalDate.of(y,m+1,d);a.show(FitnessRoutes.FOOD);},
      foodDay.getYear(),foodDay.getMonthValue()-1,foodDay.getDayOfMonth());
  picker.getDatePicker().setMaxDate(System.currentTimeMillis());picker.show();
 }
 void render(){
  a.heading("Daily nutrition");
  a.root.addView(a.text("Your log stays on this device. It never changes your reps.",14,a.MUTED));a.space(a.root,15);
  a.button(a.root,"Program in food  ›",a.program::open);a.space(a.root,10);
  LocalDate date=foodDay;JSONArray list=entries(date);int n=total(list);
  a.button(a.root,"Choose day · "+date.format(DateTimeFormatter.ofPattern("EEE, d MMM",Locale.getDefault())),this::pickFoodDay);
  if(!date.equals(LocalDate.now()))a.backButton(a.root,"Back to today",()->{foodDay=LocalDate.now();a.show(FitnessRoutes.FOOD);});
  daily(a.root,date);
  LinearLayout summary=a.panel(a.root,0);summary.addView(a.text("Food log settings",16,a.PEACH));a.space(summary,8);
  if(date.equals(LocalDate.now())&&known(list,"kcal")>0)summary.addView(a.text(TrainingCoach.energy(n,known(list,"kcal"),target()),14,a.MUTED));
  long watered=a.p().getLong("last_water_at",0);
  if(watered>0&&java.time.Instant.ofEpochMilli(watered).atZone(java.time.ZoneId.systemDefault()).toLocalDate().equals(date)){
   summary.addView(a.text("Water logged at "+java.time.Instant.ofEpochMilli(watered).atZone(java.time.ZoneId.systemDefault())
      .format(java.time.format.DateTimeFormatter.ofLocalizedTime(java.time.format.FormatStyle.SHORT)),14,a.MINT));
  }
  if(date.equals(LocalDate.now()))a.button(summary,"Log 250 mL water",()->a.wellness.addWater(250,6));
  a.button(summary,"Protein history and corrections",this::openProteinLog);a.button(summary,proteinTarget()>0?"Edit my protein target":"Set an optional protein target",this::proteinReference);a.button(summary,target()>0?"Change calorie reference":"Set an optional calorie reference",this::reference);
  if(date.equals(LocalDate.now()))a.shakes.card(a.root);
  a.label("Logged entries");
  if(list.length()==0)a.root.addView(a.text("Nothing logged for this day yet.",14,a.MUTED));
  for(int i=list.length()-1;i>=0;i--){
   JSONObject x=list.optJSONObject(i);if(x==null)continue;final int j=i;
   LinearLayout row=a.panel(a.root,0);row.addView(a.text(describe(x),16,a.WHITE));
   a.button(row,"Edit entry",()->edit(date,j));
  }
  a.coachCard(a.root);
  a.label("Previous 6 days · food & protein");
  for(int i=1;i<=6;i++){LocalDate day=LocalDate.now().minusDays(i);JSONArray old=entries(day);LinearLayout row=a.panel(a.root,0);
   row.addView(a.text(day+"  ·  "+(known(old,"kcal")==0?"No calories entered":amount(total(old))),14,a.MUTED));
   row.addView(a.text(known(old,"protein")==0?"No protein entered":Shakes.grams(protein(old))+" protein",14,a.MINT));
   for(int j=0;j<old.length();j++){JSONObject x=old.optJSONObject(j);if(x==null)continue;final int index=j;
    a.button(row,describe(x),()->edit(day,index));
   }
  }
 }
 String describe(JSONObject x){
  if(Shakes.isShake(x))return x.optString("name","Protein shake")+" · "+Shakes.grams(x.optDouble("protein",0))+" protein"+
       (x.has("kcal")?" · "+amount(x.optInt("kcal")):"");
  return x.optString("name","Food entry")+(x.optBoolean("estimate")?" · photo estimate":"")+(x.has("protein")?" · "+Shakes.grams(x.optDouble("protein",0))+" protein":"")+(x.has("kcal")?" · "+amount(x.optInt("kcal")):"");
 }
 void edit(LocalDate date,int index){edit(date,index,"","",FitnessRoutes.FOOD);}
 void editPlanned(LocalDate date,String name,String id){edit(date,-1,name,id,FitnessRoutes.FOOD_PROGRAM);}
 void editEstimate(LocalDate date,String name,Integer kcal,Double protein){
  foodDay=date;
  edit(date,-1,name,"",FitnessRoutes.FOOD,kcal,protein);
 }
 private void edit(LocalDate date,int index,String prefill,String plannedId,int targetPage){
  edit(date,index,prefill,plannedId,targetPage,null,null);
 }
 private void edit(LocalDate date,int index,String prefill,String plannedId,int targetPage,Integer guessedKcal,Double guessedProtein){
  JSONArray list=entries(date);JSONObject x=list.optJSONObject(index);
  String plan=x==null?plannedId:x.optString("planned_id");if(Shakes.isShake(x)){a.shakes.edit(date,index,targetPage);return;}LinearLayout content=a.form();
  content.addView(a.text(date.format(DateTimeFormatter.ofPattern("EEE, d MMM uuuu",Locale.getDefault())),14,a.MINT));
  EditText name=a.field(content,"Meal or snack",x==null?prefill:x.optString("name"),false);
  if(guessedKcal!=null)content.addView(a.text("Rough estimate. Check or change the numbers before saving.",14,a.MUTED));
  EditText kcal=a.field(content,"Calories (kcal, optional)",guessedKcal!=null?guessedKcal.toString():x==null||!x.has("kcal")?"":String.valueOf(x.optInt("kcal")),true);
  EditText grams=a.field(content,"Protein grams (optional)",guessedProtein!=null?guessedProtein.toString():x==null||!x.has("protein")?"":String.valueOf(x.optDouble("protein")),true);
  grams.setInputType(8194);
  AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle(index<0?"Add a food entry":"Edit food entry").setView(a.wrap(content)).setNegativeButton("Cancel",null).setPositiveButton("Save",null);
  if(index>=0)b.setNeutralButton("Delete",(dialog,which)->{list.remove(index);store(date,list);a.show(targetPage);});
  AlertDialog dlg=b.create();dlg.setOnShowListener(v->dlg.getButton(-1).setOnClickListener(w->{
   int c=-1;double g=-1;
   if(!kcal.getText().toString().trim().isEmpty())try{c=a.number(kcal,0,10000);}catch(Exception ex){kcal.setError("Enter whole calories or leave blank.");return;}
   if(!grams.getText().toString().trim().isEmpty())try{g=ProteinMath.grams(grams.getText().toString(),false);}catch(Exception ex){grams.setError("Enter protein grams or leave blank.");return;}
   if(c<0&&g<0&&plan.isEmpty()){grams.setError("Enter calories or protein to log this entry.");return;}
   String title=name.getText().toString().trim();if(title.isEmpty()){name.setError("Enter a meal or snack name");return;}
   try{JSONObject next=new JSONObject();next.put("name",title.substring(0,Math.min(100,title.length())));if(c>=0)next.put("kcal",c);if(g>=0)next.put("protein",g);if(guessedKcal!=null||x!=null&&x.optBoolean("estimate"))next.put("estimate",true);if(!plan.isEmpty())next.put("planned_id",plan);next.put("logged_at",ProteinMath.loggedAt(x!=null,x==null?0:x.optLong("logged_at",0),date,LocalDate.now(),System.currentTimeMillis()));if(index<0)list.put(next);else list.put(index,next);store(date,list);dlg.dismiss();a.show(targetPage);if(targetPage==FitnessRoutes.PROTEIN_LOG)a.toast(index<0?"Protein entry logged":"Protein entry updated");}catch(Exception ex){a.toast("Could not save this entry");}
  }));dlg.show();
 }
 void reference(){
  LinearLayout content=a.form();content.addView(a.text("Optional. Enter a reference you already use. The app won’t suggest a calorie target.",14,a.MUTED));a.space(content,10);
  EditText field=a.field(content,"Daily reference (kcal)",target()>0?String.valueOf(target()):"",true);
  AlertDialog dlg=new AlertDialog.Builder(a).setTitle("Calorie reference").setView(content).setNeutralButton("Clear reference",(d,w)->{a.p().edit().remove("food_reference").apply();a.show(6);}).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
  dlg.setOnShowListener(v->dlg.getButton(-1).setOnClickListener(w->{try{int goal=a.number(field,1,10000);a.p().edit().putInt("food_reference",goal).apply();dlg.dismiss();a.show(6);}catch(Exception e){field.setError("Use a positive whole number or clear the reference");}}));dlg.show();
 }
}
