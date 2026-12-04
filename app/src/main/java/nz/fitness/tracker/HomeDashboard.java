package nz.fitness.tracker;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;

final class HomeDashboard {
    private final MainActivity a;
    private static final int BLACK=0xff101011, WARM=0xff48453d, CREAM=0xfff4ecda, LINE=0xff4d4942;
    private SquircleArt.Glyph healthRing, staminaRing;
    private TextView staminaLevel,score;
    private int workoutMinutes;
    private java.time.LocalDate scoreDay;
    private View staminaCard;
    private String staminaHeader, staminaBody;

    HomeDashboard(MainActivity a){this.a=a;}
    void unmount(){healthRing=staminaRing=null;staminaLevel=score=null;staminaCard=null;scoreDay=null;staminaHeader=staminaBody=null;}
    void render() {
        LinearLayout root=a.root;
        profile(root);
        a.space(root,11);
        TextView heading=a.text("Fitness",15,CREAM);
        heading.setTypeface(null,Typeface.BOLD);
        LinearLayout summary=a.row();summary.addView(heading,new LinearLayout.LayoutParams(0,-2,1));
        score=a.text("",14,a.PEACH);score.setGravity(Gravity.CENTER);score.setMinHeight(a.dp(48));
        score.setPadding(a.dp(10),0,a.dp(10),0);score.setTypeface(null,Typeface.BOLD);
        score.setBackground(a.bg(0xff353128,0xff5c5140,8));
        score.setFocusable(true);score.setOnClickListener(v->scoreDetails());summary.addView(score);root.addView(summary);a.space(root,7);
        scoreDay=java.time.LocalDate.now();workoutMinutes=a.wellness.workoutMinutes(scoreDay);
        JSONArray logs=Store.logs(a);
        String today=Store.day();
        Map<Integer,Integer> sessions=new HashMap<>();
        java.util.Set<Integer> savedToday=new java.util.HashSet<>();
        for(int i=0;i<logs.length();i++){
            JSONObject item=logs.optJSONObject(i);if(item==null)continue;
            int lane=HomeStatus.savedLane(item.optString("kind"));
            if(lane<0)continue;
            sessions.merge(lane,1,Integer::sum);
            if(today.equals(item.optString("date")))savedToday.add(lane);
        }
        ZonedDateTime now=ZonedDateTime.now();int minute=now.getHour()*60+now.getMinute();
        Map<Integer,WorkoutSlot> upcoming=new HashMap<>();
        for(WorkoutSlot slot:WorkoutCalendar.day(WorkoutCalendar.all(a),now.toLocalDate())){
            int lane=HomeStatus.lane(slot.title);
            if(lane>=0&&slot.minute+slot.duration>minute)upcoming.putIfAbsent(lane,slot);
        }
        int activeLane=a.guided.active()?HomeStatus.lane(a.guided.state().optString("routine")):-1;
        if(activeLane<0&&a.guided.active())activeLane=FitnessRoutes.STRENGTH;
        int highlighted=a.p().getInt("home_last_panel",FitnessRoutes.STRENGTH);
        for(int id:HomeStatus.ORDER){
            WorkoutSlot slot=upcoming.get(id);
            boolean active=activeLane==id;
            int state=HomeStatus.state(active,savedToday.contains(id),slot!=null);
            String header,body;
            if(id==FitnessRoutes.HEALTH){
                header="Daily check-in";body="Steps, sleep, water and nutrition.";
            }else if(id==FitnessRoutes.FOOD_PROGRAM){
                int count=a.program.todayCount();
                header=count==0?"Nothing planned today.":count+(count==1?" meal planned today.":" meals planned today.");
                body="Tap to open your meal plan.";
            }else if(state==HomeStatus.ACTIVE){
                header=id==FitnessRoutes.FOCUS?"Session in progress.":"Workout in progress.";body="Tap to resume.";
            }else if(state==HomeStatus.SAVED){
                header=id==FitnessRoutes.FOCUS?"Session complete.":"Workout complete.";
                body=id==FitnessRoutes.FOCUS?"Take a moment before moving on.":"Rest and recover.";
            }else if(state==HomeStatus.UPCOMING){
                header=slot.title;body="On today’s schedule · "+ScheduleBoard.hour(a,slot.minute);
            }else if(id==FitnessRoutes.STRENGTH){
                header="Ready when you are.";body="Machines and guided routines.";
            }else if(id==FitnessRoutes.STAMINA){
                header="Move your way.";body="Walk, run or line dance.";
            }else{
                header="Take a quiet moment.";body="Meditation and a silent timer.";
            }
            card(root,id,sessions.getOrDefault(id,0),id==highlighted,active,header,body);
        }
        refresh();
    }

    private void profile(LinearLayout root){
        String name=a.p().getString("name","Your profile").trim();if(name.isEmpty())name="Your profile";
        LinearLayout strip=a.row();strip.setPadding(a.dp(13),a.dp(7),a.dp(9),a.dp(7));
        strip.setBackground(a.bg(0xff0f1010,0xff373530,8));root.addView(strip);
        LinearLayout words=a.col();words.setPadding(0,a.dp(5),a.dp(10),a.dp(5));words.setMinimumHeight(a.dp(46));
        TextView who=a.text(name,16,a.WHITE);who.setTypeface(null,Typeface.BOLD);who.setSingleLine();who.setEllipsize(TextUtils.TruncateAt.END);
        words.addView(who);a.space(words,3);words.addView(a.text("Health overview",13,a.MINT));
        words.setContentDescription(name+", open Health overview");words.setFocusable(true);
        words.setOnClickListener(v->{a.p().edit().putInt("home_last_panel",FitnessRoutes.HEALTH).apply();a.show(FitnessRoutes.HEALTH);});
        strip.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        FrameLayout button=new FrameLayout(a);
        button.setContentDescription("Edit profile");button.setFocusable(true);button.setOnClickListener(v->a.profile());
        strip.addView(button,new LinearLayout.LayoutParams(a.dp(48),a.dp(48)));
        File file=new File(a.getFilesDir(),"avatar.jpg");Bitmap image=null;
        if(file.isFile()){
            BitmapFactory.Options options=new BitmapFactory.Options();options.inSampleSize=4;
            image=BitmapFactory.decodeFile(file.getPath(),options);
        }
        FrameLayout.LayoutParams circle=new FrameLayout.LayoutParams(a.dp(38),a.dp(38),Gravity.CENTER);
        if(image!=null){
            ImageView pic=new ImageView(a);pic.setImageBitmap(image);pic.setScaleType(ImageView.ScaleType.CENTER_CROP);
            pic.setBackground(a.bg(0xffded2bb,0xffded2bb,100));pic.setClipToOutline(true);button.addView(pic,circle);
        }else{
            String initial=name.equals("Your profile")?"F":new String(Character.toChars(name.codePointAt(0))).toUpperCase(Locale.getDefault());
            TextView pic=a.text(initial,16,0xff28241f);pic.setTypeface(null,Typeface.BOLD);pic.setGravity(Gravity.CENTER);
            pic.setBackground(a.bg(0xffdbcaac,0xffeee2cd,100));button.addView(pic,circle);
        }
    }

    private int color(int id){
        return id==FitnessRoutes.STRENGTH?a.PINK:id==FitnessRoutes.FOCUS?a.LILAC:id==FitnessRoutes.FOOD_PROGRAM?a.PEACH:a.MINT;
    }
    private String level(int id,int sessions){
        if(id==FitnessRoutes.HEALTH)return "Daily activity";
        if(id==FitnessRoutes.FOOD_PROGRAM)return "Meal planner";
        if(id==FitnessRoutes.STAMINA)return "Level "+walkLevel()+"/"+Progression.MAX_LEVEL;
        return "Level "+HomeStatus.fourTier(sessions)+"/4";
    }
    private int walkLevel(){return Progression.level(a.p().getInt("walk_xp",0));}

    private void card(LinearLayout root,int id,int sessions,boolean highlighted,boolean active,String header,String body){
        LinearLayout box=a.col();box.setPadding(a.dp(10),a.dp(7),a.dp(10),a.dp(9));
        box.setBackground(a.bg(BLACK,highlighted?0xffeee5d3:LINE,10));
        LinearLayout.LayoutParams outer=new LinearLayout.LayoutParams(-1,-2);
        outer.bottomMargin=a.dp(9);root.addView(box,outer);
        int accent=color(id);
        LinearLayout row=a.row(),labels=a.col();labels.setPadding(a.dp(3),a.dp(4),0,a.dp(4));
        TextView name=a.text(FitnessRoutes.title(id),18,accent);name.setTypeface(null,Typeface.BOLD);labels.addView(name);
        a.space(labels,4);TextView tier=a.text(level(id,sessions),13,a.WHITE);labels.addView(tier);
        row.addView(labels,new LinearLayout.LayoutParams(0,-2,1));
        float progress=id==FitnessRoutes.FOOD_PROGRAM?0:id==FitnessRoutes.HEALTH?WellnessMath.progress(Store.steps(a),Store.goal(a)):
                id==FitnessRoutes.STAMINA?walkLevel()/(float)Progression.MAX_LEVEL:HomeStatus.fourTier(sessions)/4f;
        SquircleArt.Glyph ring=SquircleArt.icon(a,id,accent,progress);
        row.addView(ring,new LinearLayout.LayoutParams(a.dp(50),a.dp(50)));box.addView(row);
        a.space(box,3);
        LinearLayout note=a.row();note.setPadding(a.dp(9),a.dp(7),a.dp(9),a.dp(7));
        note.setBackground(a.bg(WARM,0,5));
        LinearLayout copy=a.col();
        TextView message=a.text(header,14,CREAM);message.setTypeface(null,Typeface.BOLD);copy.addView(message);
        a.space(copy,3);copy.addView(a.text(body,13,0xffede7dc));note.addView(copy,new LinearLayout.LayoutParams(0,-2,1));
        View clock=new Clock(a,id==FitnessRoutes.HEALTH);clock.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        LinearLayout.LayoutParams clockSize=new LinearLayout.LayoutParams(a.dp(19),a.dp(19));clockSize.setMarginStart(a.dp(7));note.addView(clock,clockSize);
        box.addView(note);
        String guide=HomeStatus.settings(id);
        TextView help=a.text(guide,13,0xffc8c1b6);help.setLineSpacing(a.dp(2),1f);
        LinearLayout.LayoutParams helpSize=new LinearLayout.LayoutParams(-1,-2);
        helpSize.setMargins(a.dp(3),a.dp(8),a.dp(3),a.dp(2));box.addView(help,helpSize);
        box.setFocusable(true);
        box.setContentDescription(FitnessRoutes.title(id)+", "+tier.getText()+". "+header+" "+body+" "+guide);
        box.setOnClickListener(v->{a.p().edit().putInt("home_last_panel",id).apply();if(id==FitnessRoutes.FOOD_PROGRAM)a.program.open();else a.show(active?FitnessRoutes.WORKOUT:id);});
        if(id==FitnessRoutes.HEALTH)healthRing=ring;
        if(id==FitnessRoutes.STAMINA){staminaRing=ring;staminaLevel=tier;staminaCard=box;staminaHeader=header;staminaBody=body;}
    }

    void refresh() {
        if(score!=null){
            java.time.LocalDate today=java.time.LocalDate.now();
            if(!today.equals(scoreDay)){scoreDay=today;workoutMinutes=a.wellness.workoutMinutes(today);}
            int value=DailyScore.calculate(Store.steps(a),Store.goal(a),workoutMinutes,a.wellness.moveGoal(),a.wellness.water(today),a.wellness.waterGoal());
            String label="Overall "+value+"/100";
            if(!label.contentEquals(score.getText())){
                score.setText(label);score.setContentDescription("Overall score, "+value+" out of 100. Open score breakdown.");
            }
        }
        if(healthRing!=null)healthRing.progress(WellnessMath.progress(Store.steps(a),Store.goal(a)));
        if(staminaRing!=null){
            staminaRing.progress(walkLevel()/(float)Progression.MAX_LEVEL);
            String expected=level(FitnessRoutes.STAMINA,0);
            if(!expected.contentEquals(staminaLevel.getText())){
                staminaLevel.setText(expected);staminaCard.setContentDescription("Stamina, "+expected+". "+staminaHeader+" "+staminaBody+" "+HomeStatus.settings(FitnessRoutes.STAMINA));
            }
        }
    }

    private void scoreDetails() {
        java.time.LocalDate day=java.time.LocalDate.now();
        int steps=Store.steps(a),stepGoal=Store.goal(a),workout=a.wellness.workoutMinutes(day),move=a.wellness.moveGoal();
        int water=a.wellness.water(day),goal=a.wellness.waterGoal();
        LinearLayout form=a.form();
        form.addView(a.text("Today’s goal progress",18,a.PEACH));a.space(form,8);
        form.addView(a.text("Steps: "+steps+" / "+stepGoal+" ("+DailyScore.percent(steps,stepGoal)+"%)",15,a.WHITE));a.space(form,7);
        form.addView(a.text("Logged workout: "+workout+" / "+move+" min ("+DailyScore.percent(workout,move)+"%)",15,a.WHITE));
        if(goal>0){a.space(form,7);form.addView(a.text("Water logged: "+water+" / "+goal+" mL ("+DailyScore.percent(water,goal)+"%)",15,a.WHITE));}
        a.space(form,10);
        form.addView(a.text("The score averages the active goals, capped at 100% each. An unset water goal is left out. Sleep, food and rest are not graded, and this score doesn’t change your level.",14,a.MUTED));
        new android.app.AlertDialog.Builder(a).setTitle("Overall score · "+DailyScore.calculate(steps,stepGoal,workout,move,water,goal)+"/100")
                .setView(a.wrap(form)).setNegativeButton("Close",null)
                .setPositiveButton("Open Health",(v,w)->a.show(FitnessRoutes.HEALTH)).show();
    }

    private static final class Clock extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);final boolean pulse;
        Clock(MainActivity a,boolean pulse){super(a);this.pulse=pulse;}
        @Override protected void onDraw(Canvas c){
            float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)*.73f;
            p.setColor(CREAM);p.setStrokeWidth(Math.max(1,r*.16f));p.setStyle(Paint.Style.STROKE);p.setStrokeCap(Paint.Cap.ROUND);
            c.drawCircle(x,y,r,p);
            if(pulse){c.drawLine(x-r*.45f,y,x+r*.45f,y,p);c.drawLine(x,y-r*.45f,x,y+r*.45f,p);}
            else{c.drawLine(x,y-r*.48f,x,y,p);c.drawLine(x,y,x+r*.33f,y+r*.22f,p);}
        }
    }
}
