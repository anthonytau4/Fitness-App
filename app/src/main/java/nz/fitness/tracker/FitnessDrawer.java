package nz.fitness.tracker;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

final class FitnessDrawer {
    private final MainActivity a;
    private FrameLayout frame, overlay;
    private LinearLayout shell;
    private MenuButton trigger;
    private TextView history, settings;
    private int current;

    FitnessDrawer(MainActivity a) { this.a=a; }

    FrameLayout wrap(LinearLayout content,int page) {
        close();
        trigger=null; history=null; settings=null;
        frame=new FrameLayout(a); shell=content; current=page;
        frame.setBackgroundColor(a.BG);
        frame.addView(content,new FrameLayout.LayoutParams(-1,-1));
        frame.setOnApplyWindowInsetsListener((v,in)->{
            if(android.os.Build.VERSION.SDK_INT>=30){
                android.graphics.Insets x=in.getInsets(android.view.WindowInsets.Type.systemBars());
                v.setPadding(x.left,x.top,x.right,x.bottom);
            }else v.setPadding(in.getSystemWindowInsetLeft(),in.getSystemWindowInsetTop(),
                    in.getSystemWindowInsetRight(),in.getSystemWindowInsetBottom());
            return in;
        });
        return frame;
    }

    void header(LinearLayout content, int page) {
        LinearLayout bar=a.row();bar.setPadding(a.dp(12),a.dp(5),a.dp(14),a.dp(5));
        bar.setBackgroundColor(0xff171418);
        if(page!=FitnessRoutes.PERMISSIONS){
            trigger=new MenuButton();
            trigger.setContentDescription("Open navigation menu");
            trigger.setFocusable(true);
            trigger.setBackground(a.bg(0xff29232c,0xff4d4054,14));
            trigger.setSoundEffectsEnabled(false);
            trigger.setOnClickListener(v->{a.sparkles.menu();open();});
            bar.addView(trigger,new LinearLayout.LayoutParams(a.dp(48),a.dp(48)));
        }
        LinearLayout label=a.col();label.setPadding(a.dp(13),0,0,0);
        TextView brand=a.text("FITNESS",10,a.LILAC);brand.setLetterSpacing(.17f);label.addView(brand);
        a.space(label,3);
        TextView title=a.text(page==FitnessRoutes.HOME?"Home":FitnessRoutes.title(page),18,a.WHITE);
        title.setTypeface(null,Typeface.BOLD);title.setSingleLine();title.setEllipsize(TextUtils.TruncateAt.END);label.addView(title);
        bar.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        if(page!=FitnessRoutes.HOME){
            TextView back=a.text("‹ Back",15,a.WHITE);
            back.setTypeface(null,Typeface.BOLD);back.setGravity(Gravity.CENTER);back.setMinHeight(a.dp(48));
            back.setPadding(a.dp(12),0,a.dp(12),0);
            back.setBackground(a.bg(0xff29232c,0xff4d4054,14));
            back.setContentDescription("Go back");back.setFocusable(true);
            back.setSoundEffectsEnabled(false);
            back.setOnClickListener(v->{if(a.goBack())a.sparkles.back();});
            LinearLayout.LayoutParams size=new LinearLayout.LayoutParams(-2,-2);size.setMarginStart(a.dp(8));
            bar.addView(back,size);
        }
        content.addView(bar);
        refresh();
    }

    private void open() {
        if(frame==null||overlay!=null)return;
        overlay=new FrameLayout(a);
        frame.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
        shell.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        View shade=new View(a);shade.setBackgroundColor(0xb7000000);shade.setSoundEffectsEnabled(false);shade.setOnClickListener(v->{if(close())a.sparkles.back();});
        shade.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        overlay.addView(shade,new FrameLayout.LayoutParams(-1,-1));

        ScrollView scroll=new ScrollView(a);scroll.setFillViewport(true);scroll.setBackgroundColor(0xff1c181f);
        scroll.setClickable(true);
        int available=frame.getWidth()-frame.getPaddingLeft()-frame.getPaddingRight();
        if(available<=0)available=a.getResources().getDisplayMetrics().widthPixels;
        int width=Math.min(a.dp(346),Math.max(a.dp(150),available-a.dp(32)));
        FrameLayout.LayoutParams pos=new FrameLayout.LayoutParams(width,-1,Gravity.START);
        overlay.addView(scroll,pos);
        LinearLayout list=a.col();list.setPadding(a.dp(17),a.dp(18),a.dp(17),a.dp(20));scroll.addView(list);
        LinearLayout heading=a.row();
        LinearLayout name=a.col();name.addView(a.text("FITNESS",11,a.LILAC));a.space(name,5);
        TextView menu=a.text("Navigation",23,a.WHITE);menu.setTypeface(null,Typeface.BOLD);name.addView(menu);
        heading.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        TextView exit=a.text("×",26,a.WHITE);exit.setGravity(Gravity.CENTER);
        exit.setBackground(a.bg(0xff302735,0xff5e4d66,14));exit.setContentDescription("Close navigation menu");
        exit.setFocusable(true);exit.setSoundEffectsEnabled(false);
        exit.setOnClickListener(v->{if(close())a.sparkles.back();});
        heading.addView(exit,new LinearLayout.LayoutParams(a.dp(48),a.dp(48)));list.addView(heading);
        section(list,"MAIN");
        route(list,"⌂","Fitness","Health, strength, stamina and focus",FitnessRoutes.HOME,()->a.show(FitnessRoutes.HOME));
        route(list,"◷","Schedule","Calendar and Smart Plan",FitnessRoutes.SCHEDULE,()->a.show(FitnessRoutes.SCHEDULE));
        route(list,"◇","Food","Meals, protein, water and shakes",FitnessRoutes.FOOD,()->a.show(FitnessRoutes.FOOD));
        section(list,"PROGRESS");
        route(list,"↟","Activity trends","Your 7- and 28-day charts",FitnessRoutes.TRENDS,()->a.show(FitnessRoutes.TRENDS));
        history=route(list,"≡","History","Saved workouts and sessions",FitnessRoutes.HISTORY,()->a.show(FitnessRoutes.HISTORY));
        route(list,"▣","Progress photos","Your private photo log",-1,a::photos);
        section(list,"PREFERENCES");
        route(list,"○","Profile","Name and profile photo",-1,a::profile);
        route(list,"⌁","Walking nudge settings","Prompts, step tracking and travel filter",-1,a::travelSettings);
        settings=route(list,"⚙","Settings","Permissions, reminders and sounds",FitnessRoutes.SETTINGS,()->a.show(FitnessRoutes.SETTINGS));
        refresh();
        exit.requestFocus();
        boolean rtl=a.getResources().getConfiguration().getLayoutDirection()==View.LAYOUT_DIRECTION_RTL;
        scroll.setTranslationX(rtl?width:-width);scroll.animate().translationX(0).setDuration(190).start();
        shade.setAlpha(0);shade.animate().alpha(1f).setDuration(190).start();
    }

    private void section(LinearLayout list,String label) {
        a.space(list,19);TextView section=a.text(label,11,a.MUTED);
        section.setLetterSpacing(.13f);list.addView(section);a.space(list,6);
    }
    private TextView route(LinearLayout list,String icon,String title,String desc,int page,Runnable action) {
        LinearLayout row=a.row();
        row.setFocusable(true);row.setPadding(a.dp(10),a.dp(8),a.dp(7),a.dp(8));
        row.setMinimumHeight(a.dp(56));
        boolean selected=page>=0&&(page==current||(page==FitnessRoutes.HOME&&FitnessRoutes.fitnessArea(current)&&current!=FitnessRoutes.TRENDS));
        if(selected)row.setBackground(a.bg(0xff30263a,0xff655273,12));
        row.setSelected(selected);
        TextView glyph=a.text(icon,19,a.LILAC);glyph.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        row.addView(glyph,new LinearLayout.LayoutParams(a.dp(31),-2));
        LinearLayout labels=a.col();
        TextView primary=a.text(title,16,a.WHITE);primary.setTag(title);
        primary.setTypeface(null,selected?Typeface.BOLD:Typeface.NORMAL); labels.addView(primary);
        a.space(labels,4);labels.addView(a.text(desc,12,a.MUTED));
        row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));list.addView(row);
        row.setContentDescription(title+", "+desc+(selected?", current":""));
        row.setOnClickListener(v->{close();action.run();});
        return primary;
    }

    boolean close() {
        if(overlay==null)return false;
        if(frame!=null)frame.removeView(overlay);
        overlay=null;history=null;settings=null;
        if(shell!=null)shell.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_AUTO);
        if(trigger!=null)trigger.requestFocus();
        return true;
    }
    void refresh() {
        boolean unseen=a.tabAlerts.hasUnread(FitnessRoutes.HISTORY)||a.tabAlerts.hasUnread(FitnessRoutes.SETTINGS);
        if(trigger!=null){
            trigger.setContentDescription(unseen?"Open navigation menu, new alerts":"Open navigation menu");
            trigger.setBadge(unseen);
        }
        menuBadge(history,FitnessRoutes.HISTORY,"Saved workouts and sessions");
        menuBadge(settings,FitnessRoutes.SETTINGS,"Permissions, reminders and sounds");
    }
    private void menuBadge(TextView text,int tab,String desc){
        if(text==null)return;
        boolean unseen=a.tabAlerts.hasUnread(tab);String title=(String)text.getTag();
        text.setText(unseen?title+"  •":title);text.setTextColor(unseen?a.PINK:a.WHITE);
        View labels=(View)text.getParent(); if(labels!=null&&labels.getParent() instanceof View row){
            row.setContentDescription(title+(unseen?", new alerts":"")+", "+desc+(tab==current?", current":""));
        }
    }

    private final class MenuButton extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        private boolean badge;
        MenuButton(){super(a);}
        void setBadge(boolean value){if(badge!=value){badge=value;invalidate();}}
        @Override public void playSoundEffect(int effect){a.tapSound(this,effect,()->super.playSoundEffect(effect));}
        @Override protected void onDraw(Canvas c){
            float x=getWidth()/2f,y=getHeight()/2f;
            p.setStrokeWidth(a.dp(2));p.setStrokeCap(Paint.Cap.ROUND);p.setColor(a.WHITE);
            for(int i=-1;i<=1;i++)c.drawLine(x-a.dp(9),y+i*a.dp(5),x+a.dp(9),y+i*a.dp(5),p);
            if(badge){p.setColor(a.PINK);c.drawCircle(getWidth()-a.dp(8),a.dp(8),a.dp(3),p);}
        }
    }
}
