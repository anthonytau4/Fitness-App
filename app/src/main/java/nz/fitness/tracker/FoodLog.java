package nz.fitness.tracker;

import android.app.AlertDialog;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.time.LocalDate;
import java.util.Locale;

final class FoodLog {
 final MainActivity a;
 FoodLog(MainActivity a){this.a=a;}
 int target(){return a.p().getInt("food_reference",0);}
 String key(LocalDate date){return "intake_"+date;}
 JSONArray entries(LocalDate date){try{return new JSONArray(a.p().getString(key(date),"[]"));}catch(Exception e){return new JSONArray();}}
 void store(LocalDate date,JSONArray entries){if(entries.length()==0)a.p().edit().remove(key(date)).apply();else a.p().edit().putString(key(date),entries.toString()).apply();}
 int total(JSONArray logs){long n=0;for(int i=0;i<logs.length();i++){JSONObject x=logs.optJSONObject(i);if(x!=null)n+=Math.max(0,x.optInt("kcal"));}return (int)Math.min(n,Integer.MAX_VALUE);}
 String amount(int n){return String.format(Locale.getDefault(),"%,d kcal",n);}
 void card(LinearLayout host){
  JSONArray list=entries(LocalDate.now());int n=total(list),ref=target();
  LinearLayout panel=a.panel(host,0xff6f5b50),row=a.row(),left=a.col();
  left.addView(a.text("Food log",17,a.PEACH));a.space(left,6);
  left.addView(a.text(list.length()>0?amount(n)+" logged today":"Nothing logged today",16,a.WHITE));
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
  LocalDate date=LocalDate.now();JSONArray list=entries(date);int n=total(list);
  LinearLayout summary=a.panel(a.root,0);summary.addView(a.text("Today · "+amount(n),23,a.PEACH));a.space(summary,8);summary.addView(a.text(TrainingCoach.energy(n,list.length(),target()),15,a.WHITE));
  long watered=a.p().getLong("last_water_at",0);
  if(watered>0&&java.time.Instant.ofEpochMilli(watered).atZone(java.time.ZoneId.systemDefault()).toLocalDate().equals(date)){
   summary.addView(a.text("Water logged at "+java.time.Instant.ofEpochMilli(watered).atZone(java.time.ZoneId.systemDefault())
      .format(java.time.format.DateTimeFormatter.ofLocalizedTime(java.time.format.FormatStyle.SHORT)),14,a.MINT));
  }
  a.button(summary,"Log a drink of water",()->{a.p().edit().putLong("last_water_at",System.currentTimeMillis()).apply();a.show(6);});
  a.button(summary,"Log a meal or snack",()->edit(date,-1));a.button(summary,target()>0?"Change calorie reference":"Set an optional calorie reference",this::reference);
  a.shakes.card(a.root);
  for(int i=list.length()-1;i>=0;i--){
   JSONObject x=list.optJSONObject(i);if(x==null)continue;final int j=i;
   LinearLayout row=a.panel(a.root,0);row.addView(a.text(describe(x),16,a.WHITE));
   a.button(row,"Edit entry",()->edit(date,j));
  }
  a.coachCard(a.root);
  a.label("Previous 6 days");
  for(int i=1;i<=6;i++){LocalDate day=date.minusDays(i);JSONArray old=entries(day);LinearLayout row=a.panel(a.root,0);
   row.addView(a.text(day+"  ·  "+(old.length()==0?"Not logged":amount(total(old))),14,a.MUTED));
   for(int j=0;j<old.length();j++){JSONObject x=old.optJSONObject(j);if(x==null)continue;final int index=j;
    a.button(row,describe(x),()->edit(day,index));
   }
  }
 }
 String describe(JSONObject x){
  if(Shakes.isShake(x))return x.optString("name","Protein shake")+" · "+Shakes.grams(x.optDouble("protein",0))+" protein"+
       (x.has("kcal")?" · "+amount(x.optInt("kcal")):"");
  return x.optString("name","Food entry")+" · "+amount(x.optInt("kcal"));
 }
 void edit(LocalDate date,int index){
  JSONArray list=entries(date);JSONObject x=list.optJSONObject(index);if(Shakes.isShake(x)){a.shakes.edit(date,index);return;}LinearLayout content=a.form();
  EditText name=a.field(content,"Meal or snack",x==null?"":x.optString("name"),false);
  EditText kcal=a.field(content,"Calories (kcal)",x==null?"":String.valueOf(x.optInt("kcal")),true);
  AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle(index<0?"Add a food entry":"Edit food entry").setView(content).setNegativeButton("Cancel",null).setPositiveButton("Save",null);
  if(index>=0)b.setNeutralButton("Delete",(dialog,which)->{list.remove(index);store(date,list);a.show(6);});
  AlertDialog dlg=b.create();dlg.setOnShowListener(v->dlg.getButton(-1).setOnClickListener(w->{
   int c;try{c=a.number(kcal,0,10000);}catch(Exception ex){kcal.setError("Enter a whole number from 0 to 10000");return;}
   String title=name.getText().toString().trim();if(title.isEmpty()){name.setError("Enter a meal or snack name");return;}
   try{JSONObject next=new JSONObject();next.put("name",title.substring(0,Math.min(100,title.length())));next.put("kcal",c);next.put("logged_at",x==null&&date.equals(LocalDate.now())?System.currentTimeMillis():x==null?0:x.optLong("logged_at",0));if(index<0)list.put(next);else list.put(index,next);store(date,list);dlg.dismiss();a.show(6);}catch(Exception ex){a.toast("Could not save this entry");}
  }));dlg.show();
 }
 void reference(){
  LinearLayout content=a.form();content.addView(a.text("Optional. Enter a reference you already use. The app won’t suggest a calorie target.",14,a.MUTED));a.space(content,10);
  EditText field=a.field(content,"Daily reference (kcal)",target()>0?String.valueOf(target()):"",true);
  AlertDialog dlg=new AlertDialog.Builder(a).setTitle("Calorie reference").setView(content).setNeutralButton("Clear reference",(d,w)->{a.p().edit().remove("food_reference").apply();a.show(6);}).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();
  dlg.setOnShowListener(v->dlg.getButton(-1).setOnClickListener(w->{try{int goal=a.number(field,1,10000);a.p().edit().putInt("food_reference",goal).apply();dlg.dismiss();a.show(6);}catch(Exception e){field.setError("Use a positive whole number or clear the reference");}}));dlg.show();
 }
}
