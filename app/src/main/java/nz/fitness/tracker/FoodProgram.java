package nz.fitness.tracker;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.text.format.DateFormat;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class FoodProgram {
    final MainActivity a;
    private LocalDate day=LocalDate.now();

    FoodProgram(MainActivity a){this.a=a;}
    void open(){day=LocalDate.now();a.show(FitnessRoutes.FOOD_PROGRAM);}
    private String key(LocalDate d){return "planned_meals_"+d;}
    private JSONArray read(LocalDate d){
        try{return new JSONArray(a.p().getString(key(d),"[]"));}
        catch(JSONException ignored){return new JSONArray();}
    }
    private void save(LocalDate d,JSONArray rows){
        android.content.SharedPreferences.Editor p=a.p().edit();
        if(rows.length()==0)p.remove(key(d));else p.putString(key(d),rows.toString());
        p.apply();
    }
    int todayCount(){return read(LocalDate.now()).length();}
    private String title(LocalDate d){return d.format(DateTimeFormatter.ofPattern("EEE, d MMM uuuu",Locale.getDefault()));}

    void render(){
        a.heading("Program in food");
        LinearLayout top=a.panel(a.root,0xff6f5b50);
        top.addView(a.text("Plan meals and snacks ahead",19,a.PEACH));a.space(top,6);
        top.addView(a.text("Pick a date and time for each meal. Planning doesn’t add it to your food totals or send a reminder.",14,a.MUTED));
        a.button(top,"+ Plan a meal or snack",()->edit(day,null));
        a.button(top,"Open food log",()->a.show(FitnessRoutes.FOOD));
        LinearLayout dateCard=a.panel(a.root,0);LinearLayout row=a.row();
        dateButton(row,"‹","Previous day",.8f,()->move(day.minusDays(1)));
        dateButton(row,title(day),"Pick a date, "+title(day),2.8f,this::datePicker);
        dateButton(row,"›","Next day",.8f,()->move(day.plusDays(1)));dateCard.addView(row);
        if(!day.equals(LocalDate.now()))a.backButton(dateCard,"Back to today",()->move(LocalDate.now()));
        JSONArray raw=read(day);ArrayList<JSONObject> sorted=new ArrayList<>();
        for(int i=0;i<raw.length();i++){JSONObject item=raw.optJSONObject(i);if(item!=null)sorted.add(item);}
        sorted.sort(Comparator.comparingInt(x->x.optInt("minute",720)));
        if(sorted.isEmpty())dateCard.addView(a.text("Nothing planned for this day.",14,a.MUTED));
        Set<String> logged=loggedIds(day);
        for(JSONObject item:sorted)mealCard(day,item,logged.contains(item.optString("id")));
    }
    private Set<String> loggedIds(LocalDate d){
        Set<String> ids=new HashSet<>();
        JSONArray food=a.food.entries(d);
        for(int i=0;i<food.length();i++){
            JSONObject meal=food.optJSONObject(i);
            if(meal!=null&&!meal.optString("planned_id").isEmpty())ids.add(meal.optString("planned_id"));
        }
        return ids;
    }
    private void dateButton(LinearLayout row,String text,String spoken,float weight,Runnable action){
        TextView t=a.text(text,15,a.PEACH);t.setGravity(Gravity.CENTER);
        t.setMinHeight(a.dp(48));t.setPadding(a.dp(4),a.dp(7),a.dp(4),a.dp(7));t.setContentDescription(spoken);
        row.addView(t,new LinearLayout.LayoutParams(0,-2,weight));t.setOnClickListener(v->action.run());
    }
    private void move(LocalDate date){day=date;a.show(FitnessRoutes.FOOD_PROGRAM);}
    private void datePicker(){
        new DatePickerDialog(a,(picker,y,m,d)->move(LocalDate.of(y,m+1,d)),
                day.getYear(),day.getMonthValue()-1,day.getDayOfMonth()).show();
    }
    private void mealCard(LocalDate date,JSONObject item,boolean logged){
        String id=item.optString("id"),name=item.optString("name","Meal");
        LinearLayout card=a.panel(a.root,0xff6f5b50);
        card.addView(a.text(ScheduleBoard.hour(a,item.optInt("minute",720)),13,a.PEACH));a.space(card,5);
        card.addView(a.text(name,18,a.WHITE));
        if(logged){a.space(card,5);card.addView(a.text("Already in your food log",13,a.MINT));}
        else if(MealPlanRules.canLog(date,LocalDate.now(),false))a.button(card,"Log as eaten",()->{
            if(loggedIds(date).contains(id)){a.show(FitnessRoutes.FOOD_PROGRAM);return;}
            a.food.editPlanned(date,name,id);
        });
        a.button(card,"Edit plan",()->edit(date,item));
    }
    private void edit(LocalDate d,JSONObject existing){
        JSONArray rows=read(d);
        if(existing==null&&rows.length()>=MealPlanRules.DAILY_LIMIT){a.toast("You’ve reached the limit for this day.");return;}
        LinearLayout form=a.form();
        form.addView(a.text(title(d),14,a.MUTED));a.space(form,8);
        EditText name=a.field(form,"Meal or snack",existing==null?"":existing.optString("name"),false);
        name.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(MealPlanRules.NAME_LIMIT)});
        int[] minute={existing==null?720:existing.optInt("minute",720)};
        TextView time=a.button(form,"Time · "+ScheduleBoard.hour(a,minute[0]),()->{});
        time.setOnClickListener(v->new TimePickerDialog(a,(picker,h,m)->{
            minute[0]=h*60+m;time.setText("Time · "+ScheduleBoard.hour(a,minute[0]));
        },minute[0]/60,minute[0]%60,DateFormat.is24HourFormat(a)).show());
        AlertDialog.Builder b=new AlertDialog.Builder(a).setTitle(existing==null?"Plan a meal":"Edit planned meal")
                .setView(a.wrap(form)).setNegativeButton("Cancel",null).setPositiveButton("Save",null);
        if(existing!=null)b.setNeutralButton("Remove plan",(v,w)->new AlertDialog.Builder(a).setTitle("Remove planned meal?")
                .setMessage("This won’t remove anything you’ve already added to your food log.")
                .setNegativeButton("Keep it",null).setPositiveButton("Remove",(x,y)->{
                    JSONArray current=read(d);int i=index(current,existing.optString("id"));
                    if(i>=0){current.remove(i);save(d,current);}move(d);
                }).show());
        AlertDialog dialog=b.create();dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(w->{
            String value=name.getText().toString().trim();
            if(!MealPlanRules.validName(value)){name.setError("Enter a meal or snack name");return;}
            if(!MealPlanRules.validMinute(minute[0])){a.toast("Choose a time first.");return;}
            try{
                JSONArray current=read(d);
                String id=existing==null?UUID.randomUUID().toString():existing.optString("id");
                JSONObject meal=new JSONObject().put("id",id).put("name",value).put("minute",minute[0]);
                if(existing!=null){
                    int i=index(current,id);if(i<0){dialog.dismiss();move(d);return;}
                    current.put(i,meal);
                }else if(current.length()<MealPlanRules.DAILY_LIMIT)current.put(meal);
                else {a.toast("You’ve reached the limit for this day.");return;}
                save(d,current);dialog.dismiss();move(d);
            }catch(JSONException e){a.toast("Couldn’t save that plan.");}
        }));dialog.show();
    }
    private int index(JSONArray rows,String id){
        for(int i=0;i<rows.length();i++){JSONObject row=rows.optJSONObject(i);if(row!=null&&id.equals(row.optString("id")))return i;}
        return -1;
    }
}
