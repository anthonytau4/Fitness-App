package nz.fitness.tracker;

import android.graphics.*;
import android.view.*;
import android.widget.TextView;
import java.util.Locale;
import org.json.*;

final class CardioGraph extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final MainActivity a;
    private final JSONArray points;
    private final long seconds;
    private final String unit;
    private final TextView label;
    private int selected=-1;
    private float max=1;
    CardioGraph(MainActivity a,JSONArray points,long seconds,String unit,TextView label){
        super(a);this.a=a;this.points=points;this.seconds=Math.max(1,seconds);this.unit=unit;this.label=label;
        for(int i=0;i<points.length();i++)max=Math.max(max,(float)points.optJSONObject(i).optDouble("y",0));
        setContentDescription("Workout "+unit+" by elapsed time");setClickable(true);
    }
    private float x(double t){return a.dp(38)+(float)(getWidth()-a.dp(50))*Math.max(0,Math.min(1,(float)(t/seconds)));}
    private float y(double value){return getHeight()-a.dp(23)-(float)(getHeight()-a.dp(40))*Math.max(0,Math.min(1,(float)(value/max)));}
    @Override protected void onDraw(Canvas c){
        if(getWidth()<a.dp(55))return;
        paint.setTextSize(a.dp(10));paint.setStrokeWidth(a.dp(1));
        for(int i=0;i<=4;i++){
            float value=max*i/4f,h=y(value);
            paint.setColor(0xff403645);c.drawLine(x(0),h,x(seconds),h,paint);
            paint.setColor(a.MUTED);c.drawText(String.format(Locale.getDefault(),"%.0f",value),a.dp(2),h+3,paint);
        }
        c.drawText("0:00",x(0),getHeight()-a.dp(4),paint);
        String time=CardioData.clock(seconds);c.drawText(time,x(seconds)-paint.measureText(time),getHeight()-a.dp(4),paint);
        double lastT=-1,lastY=0;
        paint.setStrokeWidth(a.dp(2));paint.setColor(a.MINT);
        for(int i=0;i<points.length();i++){
            JSONObject point=points.optJSONObject(i);double t=point.optDouble("t"),v=point.optDouble("y");
            if(lastT>=0&&t-lastT<=CardioMath.BIN_SECONDS*2)c.drawLine(x(lastT),y(lastY),x(t),y(v),paint);
            c.drawCircle(x(t),y(v),a.dp(i==selected?5:2),paint);
            lastT=t;lastY=v;
        }
    }
    @Override public boolean onTouchEvent(android.view.MotionEvent e){
        if(e.getAction()==MotionEvent.ACTION_DOWN)return true;
        if(e.getAction()!=MotionEvent.ACTION_UP)return super.onTouchEvent(e);
        float best=Float.MAX_VALUE;
        for(int i=0;i<points.length();i++){
            float delta=Math.abs(e.getX()-x(points.optJSONObject(i).optDouble("t")));
            if(delta<best){best=delta;selected=i;}
        }
        if(selected>=0){
            JSONObject p=points.optJSONObject(selected);
            label.setText(String.format(Locale.getDefault(),"%s · %.1f %s",CardioData.clock(p.optLong("t")),p.optDouble("y"),unit));
        }
        invalidate();performClick();return true;
    }
    @Override public boolean performClick(){return super.performClick();}
}
