package nz.fitness.tracker;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.view.View;

final class SquircleArt {
    private SquircleArt() {}

    static View icon(MainActivity a,int kind,int color) {
        View art=new Glyph(a,kind,color);
        art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return art;
    }

    private static class Glyph extends View {
        final int kind,color;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path=new Path();
        Glyph(MainActivity a,int kind,int color){super(a);this.kind=kind;this.color=color;}
        @Override protected void onDraw(Canvas c){
            float scale=Math.min(getWidth(),getHeight())/44f;
            c.save();c.translate((getWidth()-44*scale)/2f,(getHeight()-44*scale)/2f);c.scale(scale,scale);
            p.setStyle(Paint.Style.STROKE);
            p.setColor(0xff383137);p.setStrokeWidth(5.28f);c.drawCircle(22,22,17.6f,p);
            p.setColor(color);p.setStrokeWidth(1.9f);
            p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);path.reset();
            switch(kind){
                case FitnessRoutes.HEALTH:
                    path.moveTo(22,34);path.cubicTo(18,30,9,24,9,17);path.cubicTo(9,10,18,8,22,14);
                    path.cubicTo(26,8,35,10,35,17);path.cubicTo(35,24,26,30,22,34);path.close();c.drawPath(path,p);
                    path.reset();path.moveTo(14,21);path.lineTo(18,21);path.lineTo(20,17.5f);path.lineTo(23,25);
                    path.lineTo(25,21);path.lineTo(30,21);c.drawPath(path,p);break;
                case FitnessRoutes.STRENGTH:
                    c.drawLine(17,22,27,22,p);
                    c.drawRoundRect(11,14,17,30,2,2,p);c.drawRoundRect(27,14,33,30,2,2,p);
                    c.drawLine(8,18,8,26,p);c.drawLine(36,18,36,26,p);break;
                case FitnessRoutes.STAMINA:
                    path.moveTo(24,9);path.lineTo(12.5f,24);path.lineTo(20.5f,24);path.lineTo(19,35);
                    path.lineTo(31.5f,19.5f);path.lineTo(23,19.5f);path.close();c.drawPath(path,p);break;
                default:
                    c.drawCircle(22,22,11.5f,p);c.drawCircle(22,22,6.5f,p);
                    p.setStyle(Paint.Style.FILL);c.drawCircle(22,22,2f,p);
                    p.setColor(0xff241a2d);c.drawCircle(30,13.7f,3.7f,p);
                    p.setColor(color);c.drawCircle(30,13.7f,2.4f,p);break;
            }
            c.restore();
        }
    }
}
