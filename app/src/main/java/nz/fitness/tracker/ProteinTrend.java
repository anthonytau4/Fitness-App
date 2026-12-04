package nz.fitness.tracker;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

final class ProteinTrend {
    private static final String[] WINDOWS={"3 hours","24 hours","7 days","1 month"};
    private final MainActivity a;
    private int selected=2;

    ProteinTrend(MainActivity app){a=app;}

    void render(LinearLayout host) {
        LinearLayout card=a.panel(host,0xff49645a);
        card.addView(a.text("Recent protein trend",19,a.MINT));
        LinearLayout controls=a.row();
        for(int i=0;i<WINDOWS.length;i++){
            final int index=i;
            TextView option=a.button(controls,WINDOWS[i],()->{selected=index;a.show(a.page);});
            LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(0,-2,1);
            size.setMargins(a.dp(2),a.dp(7),a.dp(2),0);
            option.setLayoutParams(size);option.setPadding(a.dp(2),a.dp(8),a.dp(2),a.dp(8));
            option.setTextSize(12);option.setMinHeight(a.dp(48));
            option.setSelected(i==selected);
            option.setContentDescription(WINDOWS[i]+(i==selected?", selected":""));
            option.setBackground(a.bg(i==selected?0xff24483c:0xff272228,i==selected?a.MINT:0xff514651,8));
        }
        card.addView(controls);
        Instant now=Instant.now();
        ZoneId zone=ZoneId.systemDefault();
        LocalDate today=now.atZone(zone).toLocalDate();
        ProteinSeries.Series series;
        String startLabel,endLabel,description;
        boolean timed=selected<2;
        if(timed){
            long end=now.toEpochMilli(), start=end-(selected==0?3:24)*ProteinSeries.HOUR_MS;
            Instant from=Instant.ofEpochMilli(start);
            ArrayList<ProteinSeries.Entry> entries=new ArrayList<>();
            for(LocalDate day=from.atZone(zone).toLocalDate();!day.isAfter(today);day=day.plusDays(1)){
                JSONArray rows=a.food.entries(day);
                for(int i=0;i<rows.length();i++){
                    JSONObject row=rows.optJSONObject(i);
                    if(row!=null&&row.has("protein"))
                        entries.add(new ProteinSeries.Entry(row.optLong("logged_at"),row.optDouble("protein",Double.NaN)));
                }
            }
            series=ProteinSeries.timed(start,end,entries);
            startLabel=selected==0?"3 hours ago":"24 hours ago";
            endLabel="Now";
            description="Running total. Entries logged for a date without a time appear in daily ranges only.";
        }else{
            LocalDate first=selected==2?today.minusDays(6):ProteinSeries.monthStart(today);
            double[] totals=new double[(int)ChronoUnit.DAYS.between(first,today)+1];
            for(int i=0;i<totals.length;i++){
                JSONArray rows=a.food.entries(first.plusDays(i));
                totals[i]=a.food.known(rows,"protein")>0?a.food.protein(rows):Double.NaN;
            }
            series=ProteinSeries.daily(totals);
            DateTimeFormatter date=DateTimeFormatter.ofPattern("d MMM",Locale.getDefault());
            startLabel=first.format(date);endLabel=today.format(date);
            description="Total per day. Gaps mean nothing was logged. Today includes entries so far.";
        }
        a.space(card,10);
        String summary=series.hasData?Shakes.grams(series.total)+" logged in this range":
            timed?"No timed protein entries in this range":"No protein entries in this range";
        card.addView(a.text(summary,15,a.WHITE));
        if(series.hasData){
            Line line=new Line(series,timed);
            line.setContentDescription("Protein line graph, "+WINDOWS[selected]+". "+summary);
            card.addView(line,new LinearLayout.LayoutParams(-1,a.dp(132)));
            LinearLayout labels=a.row();
            labels.addView(a.text(startLabel,12,a.MUTED),new LinearLayout.LayoutParams(0,-2,1));
            labels.addView(a.text(endLabel,12,a.MUTED));card.addView(labels);
        }
        a.space(card,8);
        card.addView(a.text(description,13,a.MUTED));
    }

    private final class Line extends View {
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final ProteinSeries.Series series;
        private final boolean timed;
        private final double scale;
        private final String topLabel;

        Line(ProteinSeries.Series value,boolean isTimed){
            super(a);series=value;timed=isTimed;
            double max=0;
            for(ProteinSeries.Point p:series.points)if(Double.isFinite(p.grams))max=Math.max(max,p.grams);
            double step=max>40?25:max>10?10:5;
            scale=Math.max(step,Math.ceil(max/step)*step);topLabel=Shakes.grams(scale);
        }

        @Override protected void onDraw(Canvas c){
            float top=a.dp(16),bottom=getHeight()-a.dp(14),right=getWidth()-a.dp(6);
            paint.setTextSize(a.dp(11));paint.setColor(a.MUTED);paint.setStrokeWidth(1);
            float left=Math.max(a.dp(35),paint.measureText(topLabel)+a.dp(9));
            if(right<=left||bottom<=top)return;
            c.drawText(topLabel,0,top+a.dp(4),paint);c.drawText("0 g",0,bottom,paint);
            paint.setColor(0xff4c464d);
            for(int i=0;i<3;i++){
                float y=top+(bottom-top)*i/2f;
                c.drawLine(left,y,right,y,paint);
            }
            paint.setColor(a.MINT);paint.setStrokeWidth(a.dp(2));paint.setStrokeCap(Paint.Cap.ROUND);
            float oldX=0,oldY=0;boolean connected=false;
            for(ProteinSeries.Point p:series.points){
                if(!Double.isFinite(p.grams)){connected=false;continue;}
                float x=left+(right-left)*(float)p.position,y=bottom-(bottom-top)*(float)(p.grams/scale);
                if(connected)c.drawLine(oldX,oldY,x,y,paint);
                if(!timed)c.drawCircle(x,y,a.dp(2.5f),paint);
                oldX=x;oldY=y;connected=true;
            }
        }
    }
}
