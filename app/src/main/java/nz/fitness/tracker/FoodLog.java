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
  JSONArray list=entries(LocalDate.now());int n=total(list),ref=target();
  LinearLayout panel=a.panel(host,0xff6f5b50),row=a.row(),left=a.col();
  left.addView(a.text("Food log",17,a.PEACH));a.space(left,6);
  left.addView(a.text(known(list,"kcal")>0?amount(n)+" logged today":"No calories entered today",16,a.WHITE));
  a.space(left,6);left.addView(a.text(ref>0?"Reference: "+amount(ref):"No calorie reference set",13,a.MUTED));
  row.addView(left,new LinearLayout.LayoutParams(0,-2,1));
  MainActivity.Ring ring=a.new Ring(a.PEACH,ref>0?Math.min(1f,n/(float)ref):0,"•");
  ring.setContentDescription(ref>0?amount(n)+" logged, reference "+amount(ref):"Calorie reference not set");
  row.addView(ring,new LinearLayout.LayoutParams(a.dp(64),a.dp(64)));panel.addView(row);
  a.button(panel,"Open food log",()->a.show(6));
 }
 void render(){
  a.heading("Food & training");
  a.root.addView(a.text("Your log stays on this device. It never changes your reps.",14,a.MUTED));a.space(a.root,15);
  a.button(a.root,"Program in food  ›",a.program::open);a.space(a.root,10);
  LocalDate date=LocalDate.now();JSONArray list=entries(date);int n=total(list);
  proteinCard(a.root,true);
  LinearLayout summary=a.panel(a.root,0);summary.addView(a.text(known(list,"kcal")>0?"Today · "+amount(n):"Today · no calories entered",23,a.PEACH));a.space(summary,8);summary.addView(a.text(known(list,"kcal")>0?TrainingCoach.energy(n,known(list,"kcal"),target()):"Add calories if you know them.",15,a.WHITE));
  long watered=a.p().getLong("last_water_at",0);
  if(watered>0&&java.time.Instant.ofEpochMilli(watered).atZone(java.time.ZoneId.systemDefault()).toLocalDate().equals(date)){
   summary.addView(a.text("Water logged at "+java.time.Instant.ofEpochMilli(watered).atZone(java.time.ZoneId.systemDefault())
      .format(java.time.format.DateTimeFormatter.ofLocalizedTime(java.time.format.FormatStyle.SHORT)),14,a.MINT));
  }
  a.button(summary,"Log 250 mL water",()->a.wellness.addWater(250,6));
  a.button(summary,"Log a meal or snack",()->edit(date,-1));a.button(summary,target()>0?"Change calorie reference":"Set an optional calorie reference",this::reference);
  a.shakes.card(a.root);
  for(int i=list.length()-1;i>=0;i--){
   JSONObject x=list.optJSONObject(i);if(x==null)continue;final int j=i;
   LinearLayout row=a.panel(a.root,0);row.addView(a.text(describe(x),16,a.WHITE));
   a.button(row,"Edit entry",()->edit(date,j));
  }
  a.coachCard(a.root);
  a.label("Previous 6 days · food & protein");
  for(int i=1;i<=6;i++){LocalDate day=date.minusDays(i);JSONArray old=entries(day);LinearLayout row=a.panel(a.root,0);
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
  return x.optString("name","Food entry")+(x.has("protein")?" · "+Shakes.grams(x.optDouble("protein",0))+" protein":"")+(x.has("kcal")?" · "+amount(x.optInt("kcal")):"");
 }
 void edit(LocalDate date,int index){edit(date,index,"","",FitnessRoutes.FOOD);}
 void editPlanned(LocalDate date,String name,String id){edit(date,-1,name,id,FitnessRoutes.FOOD_PROGRAM);}
 private void edit(LocalDate date,int index,String prefill,String plannedId,int targetPage){
  JSONArray list=entries(date);JSONObject x=list.optJSONObject(index);
  String plan=x==null?plannedId:x.optString("planned_id");if(Shakes.isShake(x)){a.shakes.edit(date,index,targetPage);return;}LinearLayout content=a.form();
  content.addView(a.text(date.format(DateTimeFormatter.ofPattern("EEE, d MMM uuuu",Locale.getDefault())),14,a.MINT));
  EditText name=a.field(content,"Meal or snack",x==null?prefill:x.optString("name"),false);
  EditText kcal=a.field(content,"Calories (kcal, optional)",x==null||!x.has("kcal")?"":String.valueOf(x.optInt("kcal")),true);
  EditText grams=a.field(content,"Protein grams (optional)",x==null||!x.has("protein")?"":String.valueOf(x.optDouble("protein")),true);
  grams.setInputType(8194);
  AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle(index<0?"Add a food entry":"Edit food entry").setView(a.wrap(content)).setNegativeButton("Cancel",null).setPositiveButton("Save",null);
  if(index>=0)b.setNeutralButton("Delete",(dialog,which)->{list.remove(index);store(date,list);a.show(targetPage);});
  AlertDialog dlg=b.create();dlg.setOnShowListener(v->dlg.getButton(-1).setOnClickListener(w->{
   int c=-1;double g=-1;
   if(!kcal.getText().toString().trim().isEmpty())try{c=a.number(kcal,0,10000);}catch(Exception ex){kcal.setError("Enter whole calories or leave blank.");return;}
   if(!grams.getText().toString().trim().isEmpty())try{g=ProteinMath.grams(grams.getText().toString(),false);}catch(Exception ex){grams.setError("Enter protein grams or leave blank.");return;}
   if(c<0&&g<0&&plan.isEmpty()){grams.setError("Enter calories or protein to log this entry.");return;}
   String title=name.getText().toString().trim();if(title.isEmpty()){name.setError("Enter a meal or snack name");return;}
   try{JSONObject next=new JSONObject();next.put("name",title.substring(0,Math.min(100,title.length())));if(c>=0)next.put("kcal",c);if(g>=0)next.put("protein",g);if(!plan.isEmpty())next.put("planned_id",plan);next.put("logged_at",ProteinMath.loggedAt(x!=null,x==null?0:x.optLong("logged_at",0),date,LocalDate.now(),System.currentTimeMillis()));if(index<0)list.put(next);else list.put(index,next);store(date,list);dlg.dismiss();a.show(targetPage);if(targetPage==FitnessRoutes.PROTEIN_LOG)a.toast(index<0?"Protein entry logged":"Protein entry updated");}catch(Exception ex){a.toast("Could not save this entry");}
  }));dlg.show();
 }
 void reference(){
  LinearLayout content=a.form();content.addView(a.text("Optional. Enter a reference you already use. The app won’t suggest a calorie target.",14,a.MUTED));a.space(content,10);
  EditText field=a.field(content,"Daily reference (kcal)",target()>0?String.valueOf(target()):"",true);
  AlertDialog dlg=new AlertDialog.Builder(a).setTitle("Calorie reference").setView(content).setNeutralButton("Clear reference",(d,w)->{a.p().edit().remove("food_reference").apply();a.show(6);}).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
  dlg.setOnShowListener(v->dlg.getButton(-1).setOnClickListener(w->{try{int goal=a.number(field,1,10000);a.p().edit().putInt("food_reference",goal).apply();dlg.dismiss();a.show(6);}catch(Exception e){field.setError("Use a positive whole number or clear the reference");}}));dlg.show();
 }
}
