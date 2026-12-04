package nz.fitness.tracker;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.widget.*;
import java.time.*;
import java.util.*;
import org.json.*;

final class SmartPlan {
    static boolean enabled(Context c){return Store.p(c).getBoolean("smart_enabled",false);}
    static void skip(Context c,LocalDate date){
        // Copy the preference set before editing it.
        SharedPreferences p=Store.p(c);
        Set<String> set=new HashSet<>(p.getStringSet("smart_skip",Collections.emptySet()));
        set.add(date.toString());
        String cutoff=LocalDate.now().minusWeeks(5).toString();
        set.removeIf(day->day.compareTo(cutoff)<0);
        p.edit().putStringSet("smart_skip",set).apply();
    }
    static void refresh(Context c){
        SharedPreferences p=Store.p(c);
        LocalDateTime now=LocalDateTime.now();
        ZoneId zone=ZoneId.systemDefault();
        List<WorkoutSlot> old=WorkoutCalendar.all(c),fixed=new ArrayList<>();
        for(WorkoutSlot w:old)
            if(!SmartWeek.automatic(w)||!w.date.atStartOfDay().plusMinutes(w.minute).isAfter(now))fixed.add(w);
        if(!enabled(c)){if(fixed.size()!=old.size())WorkoutCalendar.save(c,fixed);return;}
        int pick=Math.max(1,Math.min(5,p.getInt("smart_goal",3)));
        int len=Math.max(15,Math.min(60,p.getInt("smart_len",30)));
        int minute=Math.max(0,Math.min(1440-len,p.getInt("smart_minute",1080)));
        List<SmartWeek.Session> sessions=new ArrayList<>();
        boolean tired=false;
        long check=p.getLong("smart_check_at",0),since=System.currentTimeMillis()-check;
        if(check>0 && since>=0 && since<24*60*60*1000L)tired=p.getInt("smart_exhaustion",0)>=8;
        JSONArray logs=Store.logs(c);
        for(int i=0;i<logs.length();i++){
            JSONObject entry=logs.optJSONObject(i);
            if(entry==null)continue;
            String kind=entry.optString("kind");
            if(!Arrays.asList("Strength","Cardio","Line dancing","Mobility","Partial workout").contains(kind)||
                (entry.optInt("sets")==0&&entry.optInt("minutes")==0&&entry.optInt("dances")==0))continue;
            try{
                LocalDate date=LocalDate.parse(entry.optString("date"));
                sessions.add(new SmartWeek.Session(date,WorkoutSlot.category(entry.optString("exercise",kind))));
            }catch(DateTimeException ignored){}
        }
        Set<LocalDate> skipped=new HashSet<>();
        for(String date:p.getStringSet("smart_skip",Collections.emptySet()))
            try{skipped.add(LocalDate.parse(date));}catch(DateTimeException ignored){}
        fixed.addAll(SmartWeek.plan(now,zone,p.getInt("smart_mask",SmartWeek.DEFAULT_DAYS),pick,minute,len,
            p.getInt("smart_focus",SmartWeek.BALANCED),p.getBoolean("smart_dance",true),p.getBoolean("smart_run",false)?p.getInt("runner_days",1):0,
            p.getInt("runner_minutes",0),p.getInt("walker_minutes",0),
            p.getBoolean("smart_alert",true),tired,fixed,sessions,skipped));
        if(!same(old,fixed))WorkoutCalendar.save(c,fixed);
    }
    private static boolean same(List<WorkoutSlot> a,List<WorkoutSlot> b){
        if(a.size()!=b.size())return false;
        for(int i=0;i<a.size();i++){
            WorkoutSlot x=a.get(i),y=b.get(i);
            if(!x.id.equals(y.id)||!x.title.equals(y.title)||!x.date.equals(y.date)||x.minute!=y.minute||
                x.duration!=y.duration||x.weekly!=y.weekly||x.alert!=y.alert||!x.notes.equals(y.notes))return false;
        }
        return true;
    }
    static void recordCheckIn(Context c,int fatigue){
        if(!enabled(c))return;
        Store.p(c).edit().putLong("smart_check_at",System.currentTimeMillis()).putInt("smart_exhaustion",fatigue).apply();
        Reminders.schedule(c);
    }
    private static boolean untouchedStarter(Context c,WorkoutSlot slot){
        if(!slot.id.matches("legacy-[0-6]"))return false;
        int i=slot.id.charAt(7)-'0';
        SharedPreferences p=Store.p(c);
        return slot.title.equals(Store.defaults[i])&&slot.minute==1080&&slot.weekly&&slot.alert&&slot.notes.isEmpty()&&
            slot.duration==WorkoutSlot.DURATIONS[WorkoutSlot.category(slot.title)]&&
            !p.contains("plan"+i)&&!p.contains("hour"+i)&&!p.contains("minute"+i)&&!p.contains("enabled"+i);
    }
    static void settings(MainActivity a){
        a.show(4);a.heading("Smart Plan");
        SharedPreferences p=a.p();boolean on=enabled(a);
        LinearLayout guide=a.panel(a.root,0xff49645a);
        guide.addView(a.text(on?"On · fills gaps around your bookings":"Turn on automatic planning",18,a.MINT));
        a.space(guide,5);
        guide.addView(a.text("Set your availability once. Fitness keeps the next few weeks filled in, uses your recent workouts to vary the mix, and never moves a workout you booked yourself.",14,a.MUTED));
        LinearLayout form=a.panel(a.root,0xff645370);
        EditText days=a.field(form,"Workout days per week (1–5)",String.valueOf(p.getInt("smart_goal",3)),true);
        EditText duration=a.field(form,"Minutes to reserve (15–60)",String.valueOf(p.getInt("smart_len",30)),true);
        int[] minute={p.getInt("smart_minute",1080)};
        TextView time=a.button(form,"Usual start · "+ScheduleBoard.hour(a,minute[0]),()->{});
        time.setOnClickListener(v->new TimePickerDialog(a,(picker,h,m)->{minute[0]=h*60+m;time.setText("Usual start · "+ScheduleBoard.hour(a,minute[0]));},
            minute[0]/60,minute[0]%60,android.text.format.DateFormat.is24HourFormat(a)).show());
        Spinner focus=new Spinner(a);
        focus.setAdapter(new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,new String[]{"Balanced mix","More strength","More movement"}));
        focus.setSelection(p.getInt("smart_focus",0));focus.setContentDescription("Workout mix");form.addView(focus);
        a.space(form,6);form.addView(a.text("Available days",15,a.LILAC));
        CheckBox[] available=new CheckBox[7];
        int mask=p.getInt("smart_mask",SmartWeek.DEFAULT_DAYS);
        for(int i=0;i<7;i++)available[i]=box(a,form,Store.days[i],(mask&(1<<i))!=0);
        CheckBox dance=box(a,form,"Include one dancing session if there’s space",p.getBoolean("smart_dance",true));
        CheckBox run=box(a,form,"Include running (otherwise, use walks)",p.getBoolean("smart_run",false));
        CheckBox alert=box(a,form,"Notify me at the start of automatic workouts",p.getBoolean("smart_alert",true));
        long starters=WorkoutCalendar.all(a).stream().filter(x->untouchedStarter(a,x)).count();
        CheckBox clearStarter=starters>0?box(a,form,"Replace the "+starters+" untouched starter workouts",true):null;
        TextView error=a.text("",14,a.PINK);form.addView(error);
        a.button(a.root,on?"Save Smart Plan":"Turn on Smart Plan",()->{
            int allowed=0;for(int i=0;i<7;i++)if(available[i].isChecked())allowed|=1<<i;
            int goal,len;
            try{goal=a.number(days,1,5);}catch(Exception e){days.setError("Enter 1–5.");return;}
            try{len=a.number(duration,15,60);}catch(Exception e){duration.setError("Enter 15–60 minutes.");return;}
            if(Integer.bitCount(allowed)<goal){error.setText("Select at least "+goal+" available days, or lower your workout day target.");return;}
            if(minute[0]+len>1440){error.setText("Choose a start time that leaves room before midnight.");return;}
            if(clearStarter!=null&&clearStarter.isChecked()){
                List<WorkoutSlot> rows=WorkoutCalendar.all(a);
                rows.removeIf(x->untouchedStarter(a,x));WorkoutCalendar.save(a,rows);
            }
            p.edit().putBoolean("smart_enabled",true).putInt("smart_goal",goal).putInt("smart_len",len)
                .putInt("smart_minute",minute[0]).putInt("smart_mask",allowed).putInt("smart_focus",focus.getSelectedItemPosition())
                .putBoolean("smart_dance",dance.isChecked()).putBoolean("smart_run",run.isChecked())
                .putBoolean("smart_alert",alert.isChecked()).apply();
            Reminders.schedule(a);
            a.board.openToday();a.show(1);
            if(alert.isChecked()&&!p.getBoolean("reminders",true))a.toast("Plan saved. Workout reminders are turned off in Settings.");
            else if(alert.isChecked()&&!Notices.enabled(a,"reminders"))a.toast("Plan saved. Allow Workout reminders in Android settings for alerts.");
            else a.toast("Smart Plan updated.");
        });
        if(on)a.button(a.root,"Turn off Smart Plan",()->new AlertDialog.Builder(a).setTitle("Turn off Smart Plan?")
            .setMessage("Future automatic blocks will be removed. Workouts you booked yourself and activity logs stay in place.")
            .setNegativeButton("Keep it on",null).setPositiveButton("Turn off",(dialog,w)->{
                p.edit().putBoolean("smart_enabled",false).apply();Reminders.schedule(a);a.show(1);
            }).show());
        a.button(a.root,"Back to schedule",()->a.show(1));
    }
    private static CheckBox box(MainActivity a,LinearLayout f,String label,boolean selected){
        CheckBox b=new CheckBox(a);b.setText(label);b.setTextColor(a.WHITE);b.setChecked(selected);f.addView(b);return b;
    }
}
