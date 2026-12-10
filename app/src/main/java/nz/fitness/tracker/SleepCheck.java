package nz.fitness.tracker;

import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.res.ColorStateList;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class SleepCheck {
    private final MainActivity a;
    SleepCheck(MainActivity a) { this.a = a; }
    private String key(LocalDate d) { return "sleep_minutes_" + d; }
    boolean has(LocalDate d) { return a.p().contains(key(d)); }
    int minutes(LocalDate d) { return SleepRecovery.length(a.p().getInt(key(d),0)); }

    String duration(int minutes) {
        if (minutes < 60) return minutes + " min";
        return (minutes / 60) + " hr" + (minutes % 60 == 0 ? "" : " " + minutes % 60 + " min");
    }
    String summary(LocalDate d) {
        if (!has(d)) return "No sleep logged";
        return duration(minutes(d))+" sleep · "+SleepRecovery.durationLabel(minutes(d));
    }
    void card(LinearLayout parent) {
        LocalDate day=LocalDate.now();
        LinearLayout card=a.panel(parent,0xff655570);
        a.sectionBackdrop(card,0xff292237,0xff201a29,0xff655570);
        card.addView(a.text("SLEEP & RECOVERY",12,a.LILAC));a.space(card,6);
        card.addView(a.text(summary(day),19,a.WHITE));a.space(card,6);
        card.addView(a.text(has(day)?SleepRecovery.durationNote(minutes(day)):
                "Log your hours to see where the night lands. No rating needed.",14,a.MUTED));
        int total=0,count=0;
        for(int i=0;i<7;i++){LocalDate d=day.minusDays(i);if(has(d)){total+=minutes(d);count++;}}
        if(count>0){
            a.space(card,6);
            card.addView(a.text("7-day view · "+duration(Math.round(total/(float)count))+
                " average across "+count+(count==1?" logged night":" logged nights"),14,a.LILAC));
        }
        a.button(card,has(day)?"Edit sleep check-in":"Log hours slept",()->edit(day,FitnessRoutes.HEALTH));
        a.button(card,"Last seven nights",this::history);
    }
    private void history() {
        LinearLayout form=a.form();
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Last seven nights")
            .setView(a.wrap(form)).setPositiveButton("Done",null).create();
        LocalDate today=LocalDate.now();
        for(int i=0;i<7;i++){
            LocalDate day=today.minusDays(i);
            String date=i==0?"Today":day.format(DateTimeFormatter.ofPattern("EEE, d MMM",Locale.getDefault()));
            a.button(form,date+" · "+summary(day),()->{dialog.dismiss();edit(day,FitnessRoutes.HEALTH);});
        }
        dialog.show();
    }
    void workoutHint(LinearLayout parent) {
        LocalDate day=LocalDate.now();
        if(!has(day))return;
        String hint=SleepRecovery.durationNote(minutes(day));
        a.space(parent,9);
        parent.addView(a.text("Sleep check-in · "+summary(day),14,a.LILAC));
        a.space(parent,4);
        parent.addView(a.text(hint,14,a.MUTED));
    }

    private SeekBar slider(String caption, int max, int progress) {
        SeekBar s=new SeekBar(a);
        s.setMax(max);s.setProgress(progress);s.setMinHeight(a.dp(48));
        s.setThumbTintList(ColorStateList.valueOf(a.LILAC));
        s.setProgressTintList(ColorStateList.valueOf(a.LILAC));
        s.setContentDescription(caption);return s;
    }
    void edit(LocalDate d,int page) {
        LinearLayout form=a.form();
        String day=d.format(DateTimeFormatter.ofPattern("EEE, d MMM",Locale.getDefault()));
        form.addView(a.text("For the sleep that ended "+day+". Self-reported; the phone doesn’t measure your sleep.",14,a.MUTED));
        a.space(form,12);
        int[] sleep={has(d)?minutes(d):-1};
        TextView time=a.text("",20,a.WHITE);
        time.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);form.addView(time);
        SeekBar hours=slider("Time asleep in 15-minute steps",96,Math.max(0,Math.round(sleep[0]/15f)));
        form.addView(hours);
        LinearLayout clockRow=a.row();form.addView(clockRow);
        a.button(form,"Enter bedtime and wake time",()->clockEntry(d,result->{
            sleep[0]=result;hours.setProgress(Math.round(result/15f));
            time.setText("Time asleep · "+duration(result));
        }));
        for(int step:new int[]{-15,15}){
            TextView b=a.text(step<0?"−15 min":"+15 min",14,a.WHITE);
            b.setGravity(android.view.Gravity.CENTER);b.setMinHeight(a.dp(48));b.setBackground(a.bg(0xff302734,0xff5e4e66,12));
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);if(step>0)lp.setMarginStart(a.dp(8));
            clockRow.addView(b,lp);b.setOnClickListener(v->{
                int old=sleep[0];
                sleep[0]=SleepRecovery.length(Math.max(0,old)+step);
                hours.setProgress(Math.round(sleep[0]/15f));time.setText("Time asleep · "+duration(sleep[0]));
            });
        }
        a.button(form,"I didn’t sleep",()->{sleep[0]=0;hours.setProgress(0);time.setText("Time asleep · 0 min");});
        a.space(form,14);
        if(sleep[0]>=0)time.setText("Time asleep · "+duration(sleep[0]));else time.setText("Time asleep · Not entered");
        hours.setOnSeekBarChangeListener(new Changes(){
            @Override public void onProgressChanged(SeekBar b,int value,boolean fromUser){
                if(fromUser){sleep[0]=value*15;time.setText("Time asleep · "+duration(sleep[0]));}
            }
        });
        AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Sleep check-in").setView(a.wrap(form))
                .setNegativeButton("Cancel",null)
                .setNeutralButton("Clear entry",(v,w)->{a.p().edit().remove(key(d)).remove("sleep_rested_"+d).apply();a.show(page);})
                .setPositiveButton("Save",null).create();
        dialog.setOnShowListener(v->dialog.getButton(-1).setOnClickListener(w->{
            if(sleep[0]<0){a.toast("Move the sleep slider or enter bedtime and wake time first.");return;}
            a.p().edit().putInt(key(d),sleep[0]).apply();
            dialog.dismiss();a.show(page);
        }));
        dialog.show();
    }
    private void clockEntry(LocalDate d,java.util.function.IntConsumer result) {
        boolean clock24=android.text.format.DateFormat.is24HourFormat(a);
        TimePickerDialog bed = new TimePickerDialog(a,(view,bh,bm)->{
            TimePickerDialog wake = new TimePickerDialog(a,(picker,wh,wm)->{
                int estimate=SleepRecovery.timeInBed(d,LocalTime.of(bh,bm),LocalTime.of(wh,wm),ZoneId.systemDefault());
                if(estimate<0){a.toast("Choose different bedtime and wake times.");return;}
                result.accept(estimate);
                a.toast("Time in bed estimated. Adjust the slider for time spent awake.");
            },7,0,clock24);
            wake.setTitle("Wake time");wake.show();
        },22,30,clock24);
        bed.setTitle("Bedtime");bed.show();
    }
    private abstract static class Changes implements SeekBar.OnSeekBarChangeListener {
        @Override public void onStartTrackingTouch(SeekBar b) {}
        @Override public void onStopTrackingTouch(SeekBar b) {}
    }
}
