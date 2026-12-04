package nz.fitness.tracker;

import android.app.*;
import android.content.Context;
import android.graphics.*;
import android.text.InputFilter;
import android.view.*;
import android.widget.*;
import java.time.*;
import java.time.format.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

final class ScheduleBoard {
    private final MainActivity a;
    private LocalDate selected=LocalDate.now();
    private boolean agenda;
    private TextView clock;
    private NowLine nowLine;
    private ScrollView scroll;
    private LocalDate clockDay;
    private int ruler;
    private String calendarVersion;
    private float scale;
    private final int[] colors={0xffefb3c6,0xffc6a3e9,0xffedc28f,0xffa9e8d3,0xffa7cdf7,0xffc9dd9e,0xfff5b8e2};
    ScheduleBoard(MainActivity activity){a=activity;}
    void openToday(){openDay(LocalDate.now());}
    void openDay(LocalDate day){selected=day;agenda=false;}
    void unmount(){clock=null;nowLine=null;scroll=null;calendarVersion=null;}
    static String hour(Context c,int minute){
        if(minute==1440)return android.text.format.DateFormat.is24HourFormat(c)?"24:00":"12:00 AM";
        LocalTime time=LocalTime.of(minute/60,minute%60);
        String pattern=android.text.format.DateFormat.is24HourFormat(c)?"HH:mm":"h:mm a";
        return time.format(DateTimeFormatter.ofPattern(pattern,Locale.getDefault()));
    }
    private String shortDate(LocalDate day){return day.format(DateTimeFormatter.ofPattern("EEE, d MMM",Locale.getDefault()));}
    private TextView tap(LinearLayout row,String text,int color,float weight,Runnable action){
        TextView view=a.text(text,13,color);view.setGravity(Gravity.CENTER);view.setPadding(a.dp(3),a.dp(12),a.dp(3),a.dp(12));
        row.addView(view,new LinearLayout.LayoutParams(0,-2,weight));view.setOnClickListener(v->action.run());return view;
    }
    void render(){
        unmount();a.root.removeAllViews();
        List<WorkoutSlot> all=WorkoutCalendar.all(a);
        calendarVersion=a.p().getString("fitness_calendar_v1","");
        LinearLayout nav=a.row();
        tap(nav,"‹",a.MINT,0.65f,()->{selected=selected.minusWeeks(1);render();}).setContentDescription("Previous week");
        tap(nav,selected.format(DateTimeFormatter.ofPattern("MMM yyyy",Locale.getDefault()))+" ▾",a.WHITE,2f,this::jump);
        tap(nav,"›",a.MINT,0.65f,()->{selected=selected.plusWeeks(1);render();}).setContentDescription("Next week");
        tap(nav,"Today",a.MINT,1.2f,()->{openToday();render();});
        tap(nav,agenda?"Day":"Agenda",a.LILAC,1.2f,()->{agenda=!agenda;render();});
        a.root.addView(nav);
        LinearLayout week=a.row();
        LocalDate monday=selected.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        for(int i=0;i<7;i++){
            LocalDate day=monday.plusDays(i);
            String name=day.getDayOfWeek().getDisplayName(TextStyle.SHORT,Locale.getDefault());
            boolean has=!WorkoutCalendar.day(all,day).isEmpty(),picked=day.equals(selected),today=day.equals(LocalDate.now());
            TextView v=tap(week,name+"\n"+day.getDayOfMonth()+"\n"+(has?"●":"·"),picked?a.MINT:today?a.PEACH:a.MUTED,1f,()->{selected=day;render();});
            v.setTextSize(12);
            v.setContentDescription(shortDate(day)+(today?", today":"")+(has?", workouts booked":", no workouts"));
            if(picked){v.setBackground(a.bg(0xff1c2925,0xff49645a,12));v.setSelected(true);}
        }
        a.root.addView(week);
        List<WorkoutSlot> day=WorkoutCalendar.day(all,selected);
        LinearLayout strip=a.row(),left=a.col();
        TextView date=a.text(shortDate(selected),18,a.WHITE);date.setTypeface(null,Typeface.BOLD);left.addView(date);
        clock=a.text("",12,a.MINT);a.space(left,3);left.addView(clock);
        strip.addView(left,new LinearLayout.LayoutParams(0,-2,1));
        TextView add=a.text("+ Workout",14,a.WHITE);add.setPadding(a.dp(12),a.dp(11),a.dp(12),a.dp(11));
        add.setBackground(a.bg(0xff293933,0xff49645a,12));add.setOnClickListener(v->edit(null,selected,defaultMinute(selected)));
        TextView smart=a.text(SmartPlan.enabled(a)?"Auto on":"Smart plan",12,a.LILAC);
        smart.setPadding(a.dp(8),a.dp(11),a.dp(8),a.dp(11));smart.setBackground(a.bg(0xff2b2431,0xff645370,10));
        smart.setOnClickListener(v->SmartPlan.settings(a));smart.setContentDescription("Smart Plan settings");
        LinearLayout.LayoutParams smartPad=new LinearLayout.LayoutParams(-2,-2);smartPad.rightMargin=a.dp(6);
        strip.addView(smart,smartPad);strip.addView(add);a.space(a.root,9);a.root.addView(strip);a.space(a.root,9);
        scroll=new ScrollView(a);scroll.setVerticalScrollBarEnabled(true);
        a.root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        if(agenda)makeAgenda(all);
        else makeGrid(day);
        tick();
    }
    private void jump(){
        new DatePickerDialog(a,(picker,y,m,d)->{selected=LocalDate.of(y,m+1,d);render();},
                selected.getYear(), selected.getMonthValue()-1, selected.getDayOfMonth()).show();
    }
    private int defaultMinute(LocalDate day){
        LocalTime now=LocalTime.now();
        return day.equals(LocalDate.now())?Math.min(1410,WorkoutSlot.quarter(now.getHour()*60+now.getMinute()+15)):9*60;
    }
    private FrameLayout.LayoutParams place(int minute,int height,int offset){
        FrameLayout.LayoutParams p=new FrameLayout.LayoutParams(-1,height);
        p.topMargin=Math.round(minute*scale);p.leftMargin=offset;return p;
    }
    private int tinted(int color,int opacity){return (color&0x00ffffff)|(opacity<<24);}
    private void makeGrid(List<WorkoutSlot> day){
        ruler=a.dp(android.text.format.DateFormat.is24HourFormat(a)?54:66);scale=a.dp(30)/15f;
        FrameLayout grid=new FrameLayout(a);
        int height=Math.round(1440*scale)+a.dp(15);
        scroll.addView(grid,new ScrollView.LayoutParams(-1,height));
        for(int minute=0;minute<1440;minute+=15){
            final int slot=minute;
            TextView cell=a.text(minute%60==0?hour(a,minute):"",11,a.MUTED);
            cell.setPadding(a.dp(3),a.dp(4),0,0);
            cell.setContentDescription("Add a workout at "+hour(a,minute));
            cell.setOnClickListener(v->edit(null,selected,slot));
            if(minute%60==0)cell.setBackgroundColor(0xff191619);
            else if(minute%60==30)cell.setBackgroundColor(0xff151315);
            grid.addView(cell,place(minute,Math.round(15*scale),0));
            View line=new View(a);line.setBackgroundColor(minute%60==0?0xff403a42:0xff242024);
            line.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
            FrameLayout.LayoutParams lp=place(minute,a.dp(1),ruler);grid.addView(line,lp);
        }
        for(WorkoutSlot item:day){
            TextView pill=a.text(item.title+(item.duration>=25?"\n"+hour(a,item.minute)+" – "+hour(a,item.minute+item.duration):""),14,a.WHITE);
            int color=colors[WorkoutSlot.category(item.title)];
            pill.setBackground(a.bg(tinted(color,52),color,10));
            pill.setTypeface(null,Typeface.BOLD);
            pill.setGravity(Gravity.CENTER_VERTICAL);
            pill.setPadding(a.dp(9),0,a.dp(5),0);
            pill.setMaxLines(item.duration>=25?2:1);
            pill.setEllipsize(android.text.TextUtils.TruncateAt.END);
            pill.setContentDescription(item.title+" at "+hour(a,item.minute)+", "+item.duration+" minutes"+(item.weekly?", every week":""));
            pill.setOnClickListener(v->details(item,selected));
            FrameLayout.LayoutParams p=place(item.minute,Math.max(a.dp(14),Math.round(item.duration*scale)-a.dp(1)),ruler);
            p.rightMargin=a.dp(3);grid.addView(pill,p);
        }
        nowLine=new NowLine(a);int lineHeight=a.dp(18);
        grid.addView(nowLine,new FrameLayout.LayoutParams(-1,lineHeight));
        nowLine.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LocalTime local=LocalTime.now();
        int start=selected.equals(LocalDate.now())?Math.max(0,local.getHour()*60+local.getMinute()-60):
                day.isEmpty()?8*60:Math.max(0,day.get(0).minute-45);
        ScrollView view=scroll;
        view.post(()->view.scrollTo(0,Math.round(start*scale)));
    }
    private void makeAgenda(List<WorkoutSlot> all){
        LinearLayout list=a.col();
        scroll.addView(list,new ScrollView.LayoutParams(-1,-2));
        for(int n=0;n<7;n++){
            LocalDate day=selected.plusDays(n);
            a.space(list,7);list.addView(a.text(shortDate(day),15,a.MINT));a.space(list,6);
            List<WorkoutSlot> rows=WorkoutCalendar.day(all,day);
            if(rows.isEmpty()){
                a.button(list,"Free · add workout",()->edit(null,day,defaultMinute(day)));continue;
            }
            for(WorkoutSlot item:rows){
                int color=colors[WorkoutSlot.category(item.title)];LinearLayout card=a.panel(list,color);
                card.addView(a.text(item.title,17,color));a.space(card,6);
                card.addView(a.text(hour(a,item.minute)+" – "+hour(a,item.minute+item.duration)+(SmartWeek.automatic(item)?" · Auto":item.weekly?" · Weekly":""),14,a.WHITE));
                card.setOnClickListener(v->details(item,day));
                card.setContentDescription(item.title+" at "+hour(a,item.minute));
            }
        }
    }
    void tick(){
        if(clock==null||a.page!=1)return;
        if(!Objects.equals(calendarVersion,a.p().getString("fitness_calendar_v1",""))){render();return;}
        LocalDateTime local=LocalDateTime.now();
        clockDay=local.toLocalDate();
        int minute=local.getHour()*60+local.getMinute();
        String caption="Now · "+hour(a,minute);
        if(!caption.contentEquals(clock.getText()))clock.setText(caption);
        if(nowLine!=null){
            boolean today=selected.equals(clockDay);
            nowLine.setVisibility(today?View.VISIBLE:View.INVISIBLE);
            if(today)nowLine.setTranslationY((minute+local.getSecond()/60f)*scale-a.dp(9));
        }
    }
    private final class NowLine extends View{
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        NowLine(Context c){super(c);}
        @Override protected void onDraw(Canvas canvas){
            float y=getHeight()/2f;paint.setColor(a.PINK);paint.setStrokeWidth(a.dp(2));
            canvas.drawLine(ruler-a.dp(7),y,getWidth(),y,paint);canvas.drawCircle(ruler-a.dp(7),y,a.dp(4),paint);
        }
    }
    private void details(WorkoutSlot item,LocalDate day){
        new AlertDialog.Builder(a).setTitle(item.title)
            .setMessage(shortDate(day)+" · "+hour(a,item.minute)+"–"+hour(a,item.minute+item.duration)+
                "\n"+(SmartWeek.automatic(item)?"Automatically planned":item.weekly?"Repeats every week":"One-time workout")+
                (item.alert?" · Reminder on":"")+(item.notes.isEmpty()?"":"\n\n"+item.notes))
            .setPositiveButton("Start workout",(dialog,w)->a.guided.begin(item.title))
            .setNeutralButton(item.weekly?"Edit series":"Edit",(dialog,w)->edit(item,item.date,item.minute))
            .setNegativeButton("Close",null).show();
    }
    private void edit(WorkoutSlot existing,LocalDate day,int minute){
        LinearLayout form=a.form();
        final LocalDate[] date={day};final int[] start={minute};
        ArrayList<String> types=new ArrayList<>(Arrays.asList(WorkoutSlot.TYPES));
        if(existing!=null&&!types.contains(existing.title))types.add(existing.title);
        Spinner type=a.soundSpinner();
        ArrayAdapter<String> adapter=new ArrayAdapter<>(a,android.R.layout.simple_spinner_dropdown_item,types);
        type.setAdapter(adapter);type.setContentDescription("Workout type");
        int initial=existing==null?3:types.indexOf(existing.title);type.setSelection(initial);
        form.addView(a.text("Workout type",14,a.LILAC));form.addView(type);
        TextView dateButton=a.button(form,"Date · "+shortDate(day),()->{});
        dateButton.setOnClickListener(v->new DatePickerDialog(a,(picker,y,m,d)->{
            date[0]=LocalDate.of(y,m+1,d);dateButton.setText("Date · "+shortDate(date[0]));
        },date[0].getYear(),date[0].getMonthValue()-1,date[0].getDayOfMonth()).show());
        TextView timeButton=a.button(form,"Start · "+hour(a,minute),()->{});
        timeButton.setOnClickListener(v->new TimePickerDialog(a,(picker,h,m)->{
            start[0]=h*60+m;timeButton.setText("Start · "+hour(a,start[0]));
        },start[0]/60,start[0]%60,android.text.format.DateFormat.is24HourFormat(a)).show());
        int normal=existing==null?Math.min(1440-minute,WorkoutSlot.DURATIONS[initial]):existing.duration;
        EditText duration=a.field(form,"Duration (minutes)",String.valueOf(normal),true);
        type.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener(){
            int last=initial;
            @Override public void onItemSelected(AdapterView<?> parent,View v,int i,long id){
                if(i!=last&&i<WorkoutSlot.DURATIONS.length)duration.setText(String.valueOf(Math.min(1440-start[0],WorkoutSlot.DURATIONS[i])));
                last=i;
            }
            @Override public void onNothingSelected(AdapterView<?> parent){}
        });
        CheckBox repeat=a.soundCheck();repeat.setText("Repeat every week");repeat.setTextColor(a.WHITE);repeat.setChecked(existing!=null&&existing.weekly);form.addView(repeat);
        CheckBox alert=a.soundCheck();alert.setText("Remind me about this workout");alert.setTextColor(a.WHITE);alert.setChecked(existing==null||existing.alert);form.addView(alert);
        EditText notes=a.field(form,"Notes (optional)",existing==null?"":existing.notes,false);
        notes.setFilters(new InputFilter[]{new InputFilter.LengthFilter(300)});
        TextView error=a.text("",14,a.PINK);form.addView(error);
        AlertDialog.Builder builder=new AlertDialog.Builder(a)
                .setTitle(existing==null?"Add workout":existing.weekly?"Edit weekly series":"Edit workout")
                .setView(a.wrap(form)).setPositiveButton("Save",null).setNegativeButton("Cancel",null);
        if(existing!=null)builder.setNeutralButton(SmartWeek.automatic(existing)?"Skip workout":existing.weekly?"Delete series":"Delete",(dialog,w)->confirmDelete(existing));
        AlertDialog dialog=builder.create();
        dialog.setOnShowListener(d->dialog.getButton(-1).setOnClickListener(v->{
            try{
                WorkoutSlot candidate=new WorkoutSlot(existing==null||SmartWeek.automatic(existing)?UUID.randomUUID().toString():existing.id,
                    (String)type.getSelectedItem(),date[0],start[0],a.number(duration,5,720),
                    repeat.isChecked(),alert.isChecked(),notes.getText().toString().trim());
                if(ZoneId.systemDefault().getRules().getValidOffsets(date[0].atStartOfDay().plusMinutes(start[0])).isEmpty()){
                    error.setText("That start time is skipped by a clock change. Pick another time.");return;
                }
                List<WorkoutSlot> rows=WorkoutCalendar.all(a);
                for(WorkoutSlot other:rows)if((existing==null||!other.id.equals(existing.id))&&candidate.overlaps(other)){
                    error.setText("Overlaps "+other.title+" at "+hour(a,other.minute)+". Pick another time.");return;
                }
                if(existing!=null&&SmartWeek.automatic(existing))SmartPlan.skip(a,existing.date);
                rows.removeIf(x->x.id.equals(candidate.id)||(existing!=null&&x.id.equals(existing.id)));
                rows.add(candidate);WorkoutCalendar.save(a,rows);Reminders.schedule(a);
                selected=date[0];dialog.dismiss();render();
            }catch(IllegalArgumentException e){
                error.setText("Use a duration of 5–720 minutes and finish before midnight.");
            }
        }));
        dialog.show();
    }
    private void confirmDelete(WorkoutSlot item){
        if(SmartWeek.automatic(item)){
            new AlertDialog.Builder(a).setTitle("Skip this automatic workout?")
                .setMessage("Smart Plan won’t put another workout on this date.")
                .setNegativeButton("Keep it",null).setPositiveButton("Skip",(d,w)->{Reminders.skipWorkout(a,item);render();}).show();
            return;
        }
        new AlertDialog.Builder(a).setTitle(item.weekly?"Delete this weekly series?":"Delete this workout?")
            .setMessage(item.title).setNegativeButton("Keep it",null).setPositiveButton("Delete",(d,w)->{
                List<WorkoutSlot> rows=WorkoutCalendar.all(a);rows.removeIf(x->x.id.equals(item.id));
                WorkoutCalendar.save(a,rows);Reminders.schedule(a);render();
            }).show();
    }
}
