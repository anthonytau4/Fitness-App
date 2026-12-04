package nz.fitness.tracker;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RippleDrawable;
import android.view.View;

final class SquircleArt {
    private SquircleArt() {}

    static Drawable tile(float radius, int top, int base, int edge, boolean touch) {
        Drawable plate=new Plate(radius,top,base,edge);
        return touch?new RippleDrawable(ColorStateList.valueOf(0x29ffffff),plate,null):plate;
    }

    private static void curve(Path p,float x,float y,float r,int quadrant) {
        for(int i=1;i<=24;i++){
            double angle=(quadrant*24+i)*Math.PI/48;
            double cs=Math.cos(angle),sn=Math.sin(angle);
            float px=(float)Math.copySign(Math.sqrt(Math.abs(cs)),cs);
            float py=(float)Math.copySign(Math.sqrt(Math.abs(sn)),sn);
            p.lineTo(x+r*px,y+r*py);
        }
    }

    private static class Plate extends Drawable {
        private final float round;
        private final int first,second,edge;
        private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Path outline=new Path();
        private LinearGradient base;
        private RadialGradient sheen;
        Plate(float round,int first,int second,int edge){this.round=round;this.first=first;this.second=second;this.edge=edge;}
        @Override protected void onBoundsChange(Rect bounds){
            float l=bounds.left+.75f,t=bounds.top+.75f,r=bounds.right-.75f,b=bounds.bottom-.75f;
            outline.reset();
            if(r<=l||b<=t)return;
            float n=Math.min(round,Math.min(r-l,b-t)*.5f);
            outline.moveTo(l+n,t);
            outline.lineTo(r-n,t);curve(outline,r-n,t+n,n,3);
            outline.lineTo(r,b-n);curve(outline,r-n,b-n,n,0);
            outline.lineTo(l+n,b);curve(outline,l+n,b-n,n,1);
            outline.lineTo(l,t+n);curve(outline,l+n,t+n,n,2);outline.close();
            base=new LinearGradient(l,t,r,b,first,second,Shader.TileMode.CLAMP);
            sheen=new RadialGradient(l+(r-l)*.22f,t,Math.max(r-l,b-t)*.62f,
                    0x13ffffff,0x00ffffff,Shader.TileMode.CLAMP);
        }
        @Override public void draw(Canvas canvas){
            if(outline.isEmpty()||base==null)return;
            paint.setStyle(Paint.Style.FILL);paint.setColor(0xffffffff);paint.setShader(base);canvas.drawPath(outline,paint);
            paint.setShader(sheen);canvas.drawPath(outline,paint);paint.setShader(null);
            paint.setColor(edge);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(1.3f);canvas.drawPath(outline,paint);
        }
        @Override public void setAlpha(int alpha){}
        @Override public void setColorFilter(ColorFilter filter){}
        @Override public int getOpacity(){return PixelFormat.TRANSLUCENT;}
    }

    static View icon(MainActivity a,int kind,int color) {
        View art=new Glyph(a,kind,color);
        int accent=(color&0x00ffffff)|0x66000000;
        int brushed=blend(color,0xff231b28,0.18f);
        art.setBackground(tile(a.dp(17),brushed,0xff221b28,accent,false));
        art.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        return art;
    }
    private static int blend(int a,int b,float w){
        int rgb=0;for(int shift:new int[]{0,8,16})rgb|=Math.round(((a>>shift)&255)*w+((b>>shift)&255)*(1-w))<<shift;
        return 0xff000000|rgb;
    }

    private static class Glyph extends View {
        final int kind,color;
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path path=new Path();
        Glyph(MainActivity a,int kind,int color){super(a);this.kind=kind;this.color=color;}
        @Override protected void onDraw(Canvas c){
            float scale=Math.min(getWidth(),getHeight())/44f;
            c.save();c.translate((getWidth()-44*scale)/2f,(getHeight()-44*scale)/2f);c.scale(scale,scale);
            p.setColor(color);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.9f);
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
