package nz.fitness.tracker;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

/** Small, filled glyphs inside the existing circular progress outlines. */
final class SquircleArt {
    private SquircleArt() {}

    static Glyph icon(MainActivity a,int kind,int color,float progress) {
        Glyph art=new Glyph(a,kind,color,Math.max(0,Math.min(1,progress)));
        art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return art;
    }

    static final class Glyph extends View {
        final int kind,color;
        private float progress;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path=new Path();

        Glyph(MainActivity a,int kind,int color,float progress){
            super(a);this.kind=kind;this.color=color;this.progress=progress;
        }

        void progress(float value) {
            float bounded=Math.max(0,Math.min(1,value));
            if(progress!=bounded){progress=bounded;invalidate();}
        }
        @Override protected void onDraw(Canvas c){
            float scale=Math.min(getWidth(),getHeight())/44f;
            c.save();c.translate((getWidth()-44*scale)/2f,(getHeight()-44*scale)/2f);c.scale(scale,scale);
            p.setStrokeCap(Paint.Cap.BUTT);
            p.setStyle(Paint.Style.FILL);p.setColor(0xff171417);c.drawCircle(22,22,17.2f,p);
            p.setStyle(Paint.Style.STROKE);p.setColor(0xff3c383b);p.setStrokeWidth(4.6f);
            c.drawCircle(22,22,17.6f,p);
            if(progress>0){
                p.setColor(kind==FitnessRoutes.FOCUS?0xffd8b2ef:kind==FitnessRoutes.HEALTH?0xffa9e8d3:0xfff5eee4);
                c.drawArc(4.4f,4.4f,39.6f,39.6f,-90,360*progress,false,p);
            }
            p.setColor(color);p.setStyle(Paint.Style.FILL);path.reset();
            switch(kind){
                case FitnessRoutes.HEALTH:
                    p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
                    p.setStrokeJoin(Paint.Join.ROUND);p.setStrokeWidth(1.65f);
                    path.moveTo(15,22);path.lineTo(19,22);path.lineTo(21,18.2f);
                    path.lineTo(23,25.5f);path.lineTo(25,22);path.lineTo(29,22);c.drawPath(path,p);
                    break;
                case FitnessRoutes.STRENGTH:
                    path.moveTo(22,27.7f);
                    path.cubicTo(20.8f,26.7f,16.4f,23.2f,16.4f,20.6f);
                    path.cubicTo(16.4f,17.3f,20.1f,16.5f,22,19);
                    path.cubicTo(23.9f,16.5f,27.6f,17.3f,27.6f,20.6f);
                    path.cubicTo(27.6f,23.2f,23.2f,26.7f,22,27.7f);
                    path.close();c.drawPath(path,p);
                    break;
                case FitnessRoutes.STAMINA:
                    path.moveTo(24,16.2f);path.lineTo(16.7f,23.1f);path.lineTo(21.2f,23.1f);
                    path.lineTo(19.8f,28);path.lineTo(27.9f,20.8f);path.lineTo(23.1f,20.8f);
                    path.close();c.drawPath(path,p);break;
                case FitnessRoutes.FOOD_PROGRAM:
                    p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.55f);p.setStrokeCap(Paint.Cap.ROUND);
                    c.drawCircle(22,22,6f,p);c.drawCircle(22,22,3.6f,p);
                    c.drawLine(12.7f,17.5f,12.7f,27f,p);c.drawLine(31.3f,17.5f,31.3f,27f,p);break;
                default:
                    path.moveTo(15.3f,22);path.quadTo(22,13.4f,28.7f,22);
                    path.quadTo(22,30.6f,15.3f,22);path.close();c.drawPath(path,p);
                    p.setColor(0xff171417);c.drawCircle(22,22,2.05f,p);break;
            }
            c.restore();
        }
    }
}
