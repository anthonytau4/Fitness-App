package nz.fitness.tracker;
import android.Manifest;import android.app.*;import android.content.*;import android.content.pm.PackageManager;import android.graphics.*;import android.graphics.drawable.*;import android.os.*;import android.provider.Settings;import android.view.*;import android.widget.*;import java.io.*;import java.time.*;import java.util.*;import org.json.*;
public class MainActivity extends Activity {
 final Sparkles sparkles=new Sparkles(this); final SparkleGoals sparkleGoals=new SparkleGoals();
 final int PEACH=0xffedc28f; final BackTrail backTrail=new BackTrail(); boolean navigatingBack; final FoodProgram program=new FoodProgram(this); final HomeDashboard home=new HomeDashboard(this); final SleepCheck sleepCheck=new SleepCheck(this); final FitnessDrawer drawer=new FitnessDrawer(this); final FocusRoom focusRoom=new FocusRoom(this); final TabAlerts tabAlerts=new TabAlerts(this); final Wellness wellness=new Wellness(this); final FoodLog food=new FoodLog(this); final MealPhoto meals=new MealPhoto(this); final Shakes shakes=new Shakes(this); final ScheduleBoard board=new ScheduleBoard(this); final PermissionSetup permissions=new PermissionSetup(this); boolean pageHero,resumedForTravel; final int BG=0xff100e10,PANEL=0xff1a171a,WHITE=0xffeee9ed,MUTED=0xffa69fa6,PINK=0xffefb3c6,MINT=0xffa9e8d3,LILAC=0xffc6a3e9;LinearLayout root;TextView trackingStatus,trackingToggle,trackingCancel,levelLabel,levelDetail,stepChallenge,nudgeStatus;Ring levelRing;long stepStartAt=-1;Handler handler=new Handler(Looper.getMainLooper());int page=0,detailFrom=0; Guided guided=new Guided(this);boolean pendingStart,pendingBoost;String[] kinds={"Strength","Cardio","Focus","Line dancing","Mobility"};
 int dp(float x){return (int)(getResources().getDisplayMetrics().density*x+.5f);} android.content.SharedPreferences p(){return Store.p(this);}
 public void onCreate(Bundle b){
  super.onCreate(b);meals.restore(b);Notices.channels(this);Reminders.schedule(this);CheckIns.schedule(this);
  if(permissions.restore(b))return;
  if(!p().getBoolean(PermissionSetup.SEEN,false))permissions.open(true);else finishStartup();
 }
 void finishStartup(){show(0);if(!p().getBoolean("onboarded",false))guided.setup(true);else openWorkoutIntent(getIntent());}
 @Override protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);permissions.save(b);meals.save(b);}
 @Override public void onBackPressed(){if(goBack())sparkles.back();else super.onBackPressed();}
 boolean goBack(){
  if(drawer.close())return true;
  if(permissions.visible()){permissions.finish();return true;}
  if(page==FitnessRoutes.HOME)return false;
  int destination=backTrail.previous(page,detailFrom);
  navigatingBack=true;
  try{show(destination);}finally{navigatingBack=false;}
  return true;
 }
 void quickTab(int id){
  if(id==page){show(id);return;}
  if(id!=page){
   backTrail.reset();
   navigatingBack=true;
   try{show(id);}finally{navigatingBack=false;}
  }
 }
 public void onNewIntent(Intent i){super.onNewIntent(i);setIntent(i);if(!permissions.visible())openWorkoutIntent(i);} void openWorkoutIntent(Intent i){if(i==null)return;
 long walk=i.getLongExtra("walk_prompt_at",0);i.removeExtra("walk_prompt_at");
 if(walk>0){show(0);WalkPrompt.review(this,walk);return;}int day=i.getIntExtra("workout_day",-1);String title=i.getStringExtra("workout_title");
 String scheduledDate=i.getStringExtra("workout_date");i.removeExtra("workout_date");
 if(scheduledDate!=null)try{board.openDay(LocalDate.parse(scheduledDate));show(1);return;}catch(java.time.DateTimeException ignored){}
 i.removeExtra("workout_day");i.removeExtra("workout_title");if(guided.active()){show(5);return;}
 if(title!=null&&!title.isEmpty())guided.begin(title);else if(day>=0&&day<7)guided.begin(Store.plan(this,day));} public void onResume(){super.onResume();sparkles.resume();sparkleGoals.baseline(Store.day(),Store.steps(this),Store.goal(this));resumedForTravel=true;if(!TrackingUpdate.resume(this))WalkingNudge.armIfIdle(this);TravelGpsService.ifReady(this);p().registerOnSharedPreferenceChangeListener(stepChanges);tabAlerts.refresh();drawer.refresh();Reminders.schedule(this);handler.removeCallbacks(refresh);handler.post(refresh);permissions.resumed();if(page==5)show(5);}public void onPause(){sparkles.pause();resumedForTravel=false;permissions.paused();p().unregisterOnSharedPreferenceChangeListener(stepChanges);handler.removeCallbacks(refresh);guided.h.removeCallbacks(guided.tick);guided.h.removeCallbacks(guided.activityTick);guided.h.removeCallbacks(guided.danceTick);super.onPause();}
 final SharedPreferences.OnSharedPreferenceChangeListener stepChanges=(prefs,key)->{
  if(TabAlerts.key(key)){tabAlerts.refresh();drawer.refresh();}
  if("goal".equals(key))sparkleGoals.baseline(Store.day(),Store.steps(this),Store.goal(this));
  if(resumedForTravel&&("steps_"+Store.day()).equals(key)&&sparkleGoals.steps(Store.day(),Store.steps(this),Store.goal(this))){
   String date=Store.day();
   if(!date.equals(prefs.getString("sparkle_step_goal_day",""))){
    prefs.edit().putString("sparkle_step_goal_day",date).apply();
    sparkles.play(Sparkles.GOAL);
   }
  }
  if(resumedForTravel&&"tracking".equals(key)&&prefs.getBoolean("tracking",false))TravelGpsService.ifReady(this);
  if(key!=null&&(key.startsWith("steps_")||key.equals("tracking")||key.equals("tracking_error")||key.equals(TrackingUpdate.PENDING)||key.equals(TrackingUpdate.WANTED)||key.equals("goal")||key.equals("walk_xp")||key.equals("walk_challenge_base")))refreshSteps();
 };
 final Runnable refresh=new Runnable(){public void run(){refreshSteps();refreshLevel();shakes.refresh();board.tick();guided.cardio.refresh();focusRoom.refresh();home.refresh();refreshNudgeStatus();handler.postDelayed(this,1000);}};
 void refreshSteps(){
  if(page!=FitnessRoutes.HEALTH||trackingStatus==null)return;
  boolean running=TrackingService.running();
  if(running||p().contains("tracking_error")||(stepStartAt>=0&&SystemClock.elapsedRealtime()-stepStartAt>=5000))stepStartAt=-1;
  boolean starting=stepStartAt>=0;
  boolean resumePending=TrackingUpdate.pending(this);
  long boost=TrackingService.boostUntil-SystemClock.elapsedRealtime();
  String status=running?TrackingService.sourceLabel()+
    (boost>0?" · Screen-off boost on":TrackingService.wakesPhone()?"":" · May pause while asleep"):
    starting?"Starting phone sensor…":resumePending?p().getString("tracking_error",WalkingNudge.granted(this)?"Ready to resume step tracking after update":"Allow Physical activity to resume steps") : WalkingNudge.watching()?"Counting off · walking nudges on":p().getString("tracking_error","Off · only counts while tracking is on");
  if(p().getBoolean(TravelGpsService.PREF,false))status+="\n"+TravelGpsService.status(this);
  if(!status.contentEquals(trackingStatus.getText()))trackingStatus.setText(status);
  String action=running?"Stop tracking":starting?"Starting…":resumePending?"Resume step tracking":"Start step tracking";
  if(!action.contentEquals(trackingToggle.getText()))trackingToggle.setText(action);
  trackingToggle.setEnabled(!starting);
  if(trackingCancel!=null)trackingCancel.setVisibility(!running&&resumePending?View.VISIBLE:View.GONE);
  refreshLevel();
  wellness.refresh();
 }
 void trackingControls(LinearLayout card){
  space(card,9);
  trackingStatus=text("",13,MUTED);card.addView(trackingStatus);
  trackingToggle=button(card,"Start step tracking",()->{
   if(TrackingService.running())TrackingService.requestStop(this);
   else startTracking();
  });
  trackingCancel=button(card,"Keep step tracking off",()->{TrackingUpdate.turnOff(this);p().edit().remove("tracking_error").apply();WalkingNudge.armIfIdle(this);refreshSteps();});
  button(card,"Walking nudge settings",this::travelSettings);
  JSONObject detected=WalkPrompt.current(this);
  if(detected!=null)button(card,"Add detected walk to stamina?",()->WalkPrompt.review(this,detected.optLong("id")));
  refreshSteps();
 }
 GradientDrawable bg(int color,int stroke,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));if(stroke!=0)d.setStroke(dp(1),stroke);return d;}
 void tapSound(View view,int effect,Runnable platform){
  if(effect==SoundEffectConstants.CLICK){if(view.isSoundEffectsEnabled())sparkles.tap();}else platform.run();
 }
 LinearLayout soundLayout(){return new LinearLayout(this){
  @Override public void playSoundEffect(int id){tapSound(this,id,()->super.playSoundEffect(id));}
 };}
 LinearLayout col(){LinearLayout l=soundLayout();l.setOrientation(1);return l;}
 LinearLayout row(){LinearLayout l=soundLayout();l.setGravity(Gravity.CENTER_VERTICAL);l.setOrientation(0);return l;}
 TextView text(String s,int size,int c){TextView t=new TextView(this){
  @Override public void playSoundEffect(int id){tapSound(this,id,()->super.playSoundEffect(id));}
 };t.setText(s);t.setTextColor(c);t.setTextSize(size);t.setIncludeFontPadding(false);return t;}
 Switch soundSwitch(){return new Switch(this){
  @Override public void playSoundEffect(int id){tapSound(this,id,()->super.playSoundEffect(id));}
 };}
 CheckBox soundCheck(){return new CheckBox(this){
  @Override public void playSoundEffect(int id){tapSound(this,id,()->super.playSoundEffect(id));}
 };}
 RadioButton soundRadio(){return new RadioButton(this){
  @Override public void playSoundEffect(int id){tapSound(this,id,()->super.playSoundEffect(id));}
 };}
 Spinner soundSpinner(){return new Spinner(this){
  @Override public void playSoundEffect(int id){tapSound(this,id,()->super.playSoundEffect(id));}
 };}
 void space(LinearLayout l,int h){l.addView(new View(this),new LinearLayout.LayoutParams(1,dp(h)));}void label(String s){space(root,19);root.addView(text(s,15,MUTED));space(root,8);}void heading(String s){
  if(page!=0&&!pageHero){
   pageHero=true;
   int color=page==6||page==FitnessRoutes.HEALTH?PEACH:page==1||page==2||page==FitnessRoutes.STAMINA?MINT:page==5||page==FitnessRoutes.STRENGTH?PINK:LILAC;
   String glyph=page==6?"•":page==1?"◷":page==2?"↟":page==5?"♥":"◉";
   LinearLayout card=panel(root,page==6?0xff6f5b50:page==1||page==2?0xff49645a:0xff645370);
   LinearLayout line=row(),left=col();
   left.addView(text("FITNESS",12,color));space(left,5);
   TextView title=text(s,25,WHITE);title.setTypeface(null,Typeface.BOLD);left.addView(title);
   line.addView(left,new LinearLayout.LayoutParams(0,-2,1));
   Ring accent=new Ring(color,0.72f,glyph);
   accent.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   line.addView(accent,new LinearLayout.LayoutParams(dp(64),dp(64)));card.addView(line);
   space(root,8);return;
  }
  TextView t=text(s,26,WHITE);t.setTypeface(null,Typeface.BOLD);root.addView(t);space(root,14);
 }
 LinearLayout panel(LinearLayout parent,int stroke){LinearLayout l=col();l.setPadding(dp(14),dp(14),dp(14),dp(14));l.setBackground(bg(PANEL,stroke,10));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(9);parent.addView(l,lp);return l;}
 TextView button(LinearLayout parent,String s,Runnable action){TextView t=text(s,15,WHITE);t.setGravity(Gravity.CENTER);t.setPadding(dp(12),dp(14),dp(12),dp(14));t.setBackground(bg(0xff272228,0xff514651,8));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(7);parent.addView(t,lp);t.setOnClickListener(v->action.run());return t;}
 TextView backButton(LinearLayout parent,String title,Runnable action){
  TextView button=button(parent,title,()->{sparkles.back();action.run();});
  button.setSoundEffectsEnabled(false);
  return button;
 }
 void nav(LinearLayout parent){
  LinearLayout r=row();int[] pages=FitnessRoutes.QUICK_TABS;
  for(int i=0;i<pages.length;i++){
   final int id=pages[i];boolean active=id==page||(id==FitnessRoutes.HOME&&FitnessRoutes.fitnessArea(page))||(id==FitnessRoutes.FOOD&&FitnessRoutes.foodArea(page));
   android.widget.FrameLayout slot=new android.widget.FrameLayout(this);
   TextView label=text(FitnessRoutes.title(id),12,active?MINT:MUTED);
   if(active){label.setBackground(bg(0xff1c2925,0xff49645a,12));label.setTypeface(null,Typeface.BOLD);}
   label.setGravity(Gravity.CENTER);label.setPadding(dp(1),dp(17),dp(1),dp(12));label.setMinHeight(dp(49));
   slot.addView(label,new android.widget.FrameLayout.LayoutParams(-1,-2));
   View dot=new View(this);dot.setBackground(bg(PINK,0,8));
   dot.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
   android.widget.FrameLayout.LayoutParams marker=new android.widget.FrameLayout.LayoutParams(dp(6),dp(6),Gravity.TOP|Gravity.CENTER_HORIZONTAL);
   marker.topMargin=dp(6);slot.addView(dot,marker);tabAlerts.register(id,label,dot);
   r.addView(slot,new LinearLayout.LayoutParams(0,-2,1));label.setSoundEffectsEnabled(false);label.setOnClickListener(v->{if(id!=page)sparkles.tab();else sparkles.tap();quickTab(id);});
  }
  parent.addView(r);
 }
 void show(int id){
  if(!navigatingBack)backTrail.forward(page,id);
  if(id==FitnessRoutes.DETAIL&&page!=FitnessRoutes.DETAIL)detailFrom=page;
  page=id;pageHero=false;tabAlerts.unmount();home.unmount();focusRoom.unmount();wellness.unmount();shakes.unmount();board.unmount();
  guided.h.removeCallbacks(guided.danceTick);trackingStatus=null;levelLabel=null;nudgeStatus=null;
  LinearLayout shell=col();shell.setBackgroundColor(BG);
  FrameLayout frame=drawer.wrap(shell,id);
  drawer.header(shell,id);
  if(id==FitnessRoutes.SCHEDULE){
   LinearLayout strip=col();strip.setPadding(dp(12),dp(6),dp(12),0);shell.addView(strip);tabAlerts.mount(strip,id);
   root=col();root.setPadding(dp(12),dp(6),dp(12),0);shell.addView(root,new LinearLayout.LayoutParams(-1,0,1));
   nav(shell);setContentView(frame);board.render();return;
  }
  ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);root=col();root.setPadding(dp(id==FitnessRoutes.HOME?13:18),dp(id==FitnessRoutes.HOME?10:18),dp(id==FitnessRoutes.HOME?13:18),dp(18));
  if(id==FitnessRoutes.HOME){root.setBackgroundColor(0xff282622);scroll.setBackgroundColor(0xff282622);}
  scroll.addView(root);shell.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
  if(id!=PermissionSetup.PAGE)nav(shell);setContentView(frame);
  if(id==PermissionSetup.PAGE){permissions.render();return;}
  tabAlerts.mount(root,id);drawer.refresh();
  switch(id){
   case FitnessRoutes.HOME: dashboard();break;
   case FitnessRoutes.HISTORY: history();break;
   case FitnessRoutes.SETTINGS: settings();break;
   case FitnessRoutes.WORKOUT: guided.render();break;
   case FitnessRoutes.FOOD: food.render();break;
   case FitnessRoutes.FOOD_PROGRAM: program.render();break;
   case FitnessRoutes.PROTEIN_LOG: food.renderProteinLog();break;
   case FitnessRoutes.TRENDS: wellness.trends();break;
   case FitnessRoutes.HEALTH: health();break;
   case FitnessRoutes.STRENGTH: strength();break;
   case FitnessRoutes.STAMINA: staminaSection();break;
   case FitnessRoutes.FOCUS: focusRoom.render();break;
  }
 }
 void sectionBackdrop(View view,int from,int to,int edge){
  GradientDrawable background=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{from,to});
  background.setCornerRadius(dp(18));background.setStroke(dp(1),edge);view.setBackground(background);
 }
 void dashboard(){home.render();}
 void health(){
  heading("Health overview");sleepCheck.card(root);wellness.today();walkingLevel();
  label("Nutrition");food.card(root);shakes.card(root);
 }
 void strength(){
  heading("Strength training");
  LinearLayout plan=panel(root,0xff754c60);plan.addView(text("Choose your workout",18,PINK));
  button(plan,"Train a machine  ›",guided::pickMachine);
  for(int i=0;i<5;i++){
   final String routine=Guided.TYPES[i];button(plan,routine,()->guided.begin(routine));
  }
  button(plan,"Edit machine weights",()->guided.setup(false));
  coachCard(root);
  button(root,"Log a completed strength workout",()->workout("Strength"));
  button(root,"Open schedule",()->{board.openToday();show(FitnessRoutes.SCHEDULE);});
 }
 void staminaSection(){
  heading("Stamina & movement");
  LinearLayout train=panel(root,0xff486a5e);
  train.addView(text("Choose how to move",18,MINT));
  button(train,"Start a walk",()->guided.begin("Walk"));
  button(train,"Start a run",()->guided.begin("Run"));
  button(train,"Line dancing",()->guided.begin("Line dancing"));
  button(train,"Mobility",()->guided.begin("Mobility"));
  button(train,"Log a completed workout",()->workout("Line dancing"));
  walkingLevel();
  LinearLayout rating=panel(root,0xff655273);
  rating.addView(text(p().contains("stamina")?"Your last check-in · "+p().getInt("stamina",0)+"/10":"How’s your energy today?",17,LILAC));
  button(rating,"Record stamina",this::stamina);
  button(root,"Step tracking and walking levels  ›",()->show(FitnessRoutes.HEALTH));
  button(root,"Activity history  ›",()->show(FitnessRoutes.HISTORY));
 }
 class Ring extends View{int color;float progress;String symbol;Paint paint=new Paint(3);Ring(int c,float p,String s){super(MainActivity.this);color=c;progress=p;symbol=s;setContentDescription("Progress "+Math.round(p*100)+" percent");}protected void onDraw(Canvas c){float x=getWidth()/2f,y=getHeight()/2f,rad=Math.min(x,y)-dp(5);paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(6));paint.setColor(0xff383137);c.drawCircle(x,y,rad,paint);paint.setColor(color);c.drawArc(x-rad,y-rad,x+rad,y+rad,-90,progress*360,false,paint);paint.setStyle(Paint.Style.FILL);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(dp(24));c.drawText(symbol,x,y-(paint.ascent()+paint.descent())/2,paint);}}
 void startTracking(){startTracking(false);}
 void startTracking(boolean boost){
  if(!TrackingService.supported(this)){toast("No Android step sensor on this phone.");return;}
  if(Build.VERSION.SDK_INT>=29&&checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED){
   pendingStart=true;pendingBoost=boost;requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION},5);return;
  }
  p().edit().remove("tracking_error").apply();
  stepStartAt=SystemClock.elapsedRealtime();
  try{Intent i=new Intent(this,TrackingService.class);if(boost)i.setAction(TrackingService.BOOST);startForegroundService(i);if(boost)toast("Screen-off boost requested for up to 2 hours.");}
  catch(IllegalStateException|SecurityException ex){stepStartAt=-1;toast("Couldn’t start steps. Check the app’s Physical activity permission.");}
  refreshSteps();
 }
 public void onRequestPermissionsResult(int r,String[] a,int[] g){super.onRequestPermissionsResult(r,a,g);if(permissions.result(r))return;
  if(r==31||r==32){
   if(g.length>0&&g[0]==PackageManager.PERMISSION_GRANTED)enableWalkingNudge();
   else toast("Walking nudges stay off until both permissions are allowed.");
   return;
  }if(r==10){
   if(TravelGpsService.granted(this)){TravelGpsService.ifReady(this);toast("Travel filter is ready when step tracking is on.");}
   else toast("Precise location wasn’t allowed. Basic step tracking still works.");
   if(page==4)travelSettings();return;
  }if(r==9){if(g.length>0&&g[0]==0)testHeadsUp();return;}if(r==8){
   if(checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED)CardioGpsService.enable(this);
   else toast("Precise location is needed for GPS speed. You can still track time and steps.");
   if(CardioData.active(this)&&!TrackingService.running())startTracking();return;
  }if(r==5&&pendingStart){pendingStart=false;if(g.length>0&&g[0]==0)startTracking(pendingBoost);else toast("Physical activity permission is required for steps.");}if(r==4&&page==3)show(3);}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}EditText field(LinearLayout l,String label,String value,boolean numeric){l.addView(text(label,13,MUTED));EditText e=new EditText(this);e.setSingleLine(true);e.setTextColor(WHITE);e.setText(value);if(numeric)e.setInputType(2);l.addView(e);space(l,6);return e;}LinearLayout form(){LinearLayout l=col();l.setPadding(dp(20),dp(12),dp(20),dp(8));return l;}ScrollView wrap(LinearLayout l){ScrollView s=new ScrollView(this);s.addView(l);return s;}int number(EditText e,int lo,int hi){int n=Integer.parseInt(e.getText().toString().trim());if(n<lo||n>hi)throw new IllegalArgumentException();return n;}
 void profile(){LinearLayout l=form();EditText name=field(l,"Display name",p().getString("name",""),false);button(l,"Choose photo from phone",()->pick(21));button(l,"Remove profile photo",()->{new File(getFilesDir(),"avatar.jpg").delete();show(0);toast("Photo removed");});new AlertDialog.Builder(this).setTitle("Edit profile").setView(wrap(l)).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{p().edit().putString("name",name.getText().toString().trim().isEmpty()?"Your profile":name.getText().toString().trim()).apply();show(0);}).show();}
 void pick(int code){Intent i=new Intent(Intent.ACTION_OPEN_DOCUMENT);i.setType("image/*");i.addCategory(Intent.CATEGORY_OPENABLE);try{startActivityForResult(i,code);}catch(Exception e){toast("No photo picker available");}}
 protected void onActivityResult(int r,int result,Intent data){super.onActivityResult(r,result,data);if(r==MealPhoto.PICK||r==MealPhoto.CAMERA){if(result==RESULT_OK)meals.result(r,data);return;}if(r==ReminderSound.PICK_AUDIO){
 if(result==RESULT_OK&&data!=null&&data.getData()!=null)ReminderSound.importTone(this,data.getData());return;}if(r==23){guided.cardio.importPhoto(result==RESULT_OK?data:null);return;}if(result!=RESULT_OK||data==null||data.getData()==null||(r!=21&&r!=22))return;try{android.net.Uri u=data.getData();BitmapFactory.Options o=new BitmapFactory.Options();o.inJustDecodeBounds=true;try(InputStream in=getContentResolver().openInputStream(u)){BitmapFactory.decodeStream(in,null,o);}int max=r==21?512:1200;o.inSampleSize=1;while(Math.max(o.outWidth,o.outHeight)/o.inSampleSize>max*2)o.inSampleSize*=2;o.inJustDecodeBounds=false;Bitmap b;try(InputStream in=getContentResolver().openInputStream(u)){b=BitmapFactory.decodeStream(in,null,o);}if(b==null)throw new IOException();File out=new File(getFilesDir(),r==21?"avatar.jpg":"progress_"+System.currentTimeMillis()+".jpg");try(FileOutputStream os=new FileOutputStream(out)){b.compress(Bitmap.CompressFormat.JPEG,88,os);}b.recycle();show(0);if(r==22)photos();}catch(Exception e){toast("Could not import this photo");}}
 void photos(){LinearLayout l=form();button(l,"Add progress photo",()->pick(22));File[] files=getFilesDir().listFiles((dir,n)->n.startsWith("progress_")&&n.endsWith(".jpg"));if(files!=null)for(File f:files){ImageView v=new ImageView(this);v.setImageBitmap(BitmapFactory.decodeFile(f.getPath()));v.setScaleType(ImageView.ScaleType.FIT_CENTER);l.addView(v,new LinearLayout.LayoutParams(-1,dp(160)));button(l,"Delete this photo",()->{f.delete();v.setVisibility(View.GONE);toast("Photo deleted");});}new AlertDialog.Builder(this).setTitle("Private progress photos").setView(wrap(l)).setPositiveButton("Close",null).show();}
 void stamina(){LinearLayout l=form();l.addView(text("How much energy do you feel you have? 0 = exhausted, 10 = fully energised. This is not a medical measurement.",14,MUTED));EditText s=field(l,"Stamina (0–10)",p().contains("stamina")?""+p().getInt("stamina",0):"",true);AlertDialog d=new AlertDialog.Builder(this).setTitle("Manual stamina").setView(l).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{try{int n=number(s,0,10);p().edit().putInt("stamina",n).apply();JSONObject j=new JSONObject();j.put("kind","Stamina");j.put("date",Store.day());j.put("stamina",n);Store.log(this,j);d.dismiss();show(FitnessRoutes.STAMINA);}catch(Exception e){s.setError("Enter 0–10");}}));d.show();}
 void workout(String selected){LinearLayout l=form();Spinner sp=soundSpinner();sp.setAdapter(new ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,kinds));sp.setSelection(Arrays.asList(kinds).indexOf(selected)<0?0:Arrays.asList(kinds).indexOf(selected));l.addView(sp);EditText exercise=field(l,"Exercise / activity","",false),sets=field(l,"Sets (0 for non-strength)",selected.equals("Strength")?"3":"0",true),reps=field(l,"Reps per set (0 if not applicable)",selected.equals("Strength")?"8":"0",true),weight=field(l,"Load in kg (optional)","",false),mins=field(l,"Minutes","20",true),effort=field(l,"Effort 1–10","5",true);l.addView(text("Example strength entry: 3 sets × 8 reps. Adjust to your ability; stop for pain and rest as needed.",13,MUTED));AlertDialog d=new AlertDialog.Builder(this).setTitle("Log completed workout").setView(wrap(l)).setNegativeButton("Cancel",null).setPositiveButton("Save",null).create();d.setOnShowListener(v->d.getButton(-1).setOnClickListener(w->{try{int a=number(sets,0,100),b=number(reps,0,1000),m=number(mins,1,1440),e=number(effort,1,10);String kind=(String)sp.getSelectedItem();if(kind.equals("Strength")&&(a==0||b==0))throw new IllegalArgumentException();JSONObject j=new JSONObject();j.put("kind",kind);j.put("date",Store.day());j.put("exercise",exercise.getText().toString());j.put("sets",a);j.put("reps",b);j.put("load",weight.getText().toString());j.put("minutes",m);j.put("effort",e);Store.log(this,j);d.dismiss();show(0);sparkles.play(Sparkles.WORKOUT);toast("Workout saved");}catch(Exception ex){toast("Check sets, reps, minutes and effort.");}}));d.show();}
 void history(){heading("Activity history");label("Last seven days");for(int i=0;i<7;i++){String date=LocalDate.now().minusDays(i).toString();LinearLayout l=panel(root,0);l.addView(text(date+"   •   "+p().getInt("steps_"+date,0)+" recorded steps",15,WHITE));}label("Workout log");JSONArray a=Store.logs(this);if(a.length()==0)root.addView(text("No workouts recorded yet.",15,MUTED));for(int i=a.length()-1;i>=0;i--){JSONObject j=a.optJSONObject(i);if(j==null)continue;LinearLayout l=panel(root,0);l.addView(text(j.optString("kind")+" • "+j.optString("date"),16,MINT));space(l,5);l.addView(text(j.optString("kind").equals("Stamina")?j.optInt("stamina")+"/10 self-reported":j.optString("exercise")+" • "+j.optInt("sets")+(j.has("records")?" sets / activities • ":" sets × ")+j.optInt("reps")+(j.has("records")?" total reps":" reps")+" • "+j.optInt("minutes")+" min"+(j.has("effort")?" • effort "+j.optInt("effort")+"/10":""),14,WHITE));
 if(j.optBoolean("walk_prompt")){
 l.removeViewAt(l.getChildCount()-1);l.addView(text(j.optInt("minutes")+" min walk · "+(j.optBoolean("estimated")?"~":"")+j.optInt("steps")+" steps",14,WHITE));
 if(j.has("stamina"))l.addView(text(j.optInt("stamina")+"/10 self-reported stamina",13,MUTED));
 }
 if(j.optBoolean("cardio")){
 l.removeViewAt(l.getChildCount()-1);l.addView(text(j.optString("exercise")+" · "+CardioData.clock(j.optLong("seconds"))+" · "+j.optInt("steps")+" steps",14,WHITE));
 button(l,"View workout graph & photo",()->guided.cardio.summary(j));}
 if(j.has("dances")){space(l,5);l.addView(text(j.optInt("dances")+" dances · "+Guided.danceTime(j.optLong("seconds")),15,PINK));
 l.addView(text(WorkoutSlot.danceFeedback(j.optInt("dances"),j.optInt("danceTarget")),13,MUTED));}
 if(j.has("exhaustion")){space(l,5);l.addView(text("Before workout: "+j.optInt("exhaustion")+"/10 exhaustion · "+
  (j.optInt("mode")==WorkoutReadiness.LIGHT?"Lighter":j.optInt("mode")==WorkoutReadiness.GENTLE?"Gentle":"Planned"),13,LILAC));}}}
 void toggle(LinearLayout l,String title,String key){Switch s=soundSwitch();s.setText(title);s.setTextColor(WHITE);s.setPadding(0,dp(8),0,dp(8));s.setChecked(p().getBoolean(key,true));l.addView(s);s.setOnCheckedChangeListener((b,v)->{p().edit().putBoolean(key,v).apply();Reminders.schedule(this);});}
 int trainingGoal(){return TrainingCoach.goal(p().getInt("training_goal",0));}
 void coachCard(LinearLayout parent){
  int kind=trainingGoal();LinearLayout card=panel(parent,0xff645370);
  card.addView(text("Rep coach · "+TrainingCoach.GOALS[kind],17,LILAC));space(card,6);
  card.addView(text(TrainingCoach.range(kind)+" reps per set · suggested starting range",15,WHITE));space(card,6);
  card.addView(text("Use a controlled load and leave a few reps in reserve. Adjust for how you feel, not for calories logged.",13,MUTED));
  button(card,"Change training goal",()->new AlertDialog.Builder(this).setTitle("Training goal").setSingleChoiceItems(TrainingCoach.GOALS,kind,(d,n)->{p().edit().putInt("training_goal",n).apply();d.dismiss();show(page);}).setNegativeButton("Cancel",null).show());
 }
 void alertPreview(){
  show(4);heading("Fitness briefings");
  root.addView(text("Examples only. Alerts still follow your workout schedule and notification settings.",14,MUTED));
  space(root,10);
  AlertCopy[] cards={
   AlertCopy.advance("Legs",ScheduleBoard.hour(this,18*60),15,false),AlertCopy.start("Run",false),
   AlertCopy.rest("Leg press"),AlertCopy.steps(5000,5000,Locale.getDefault()),AlertCopy.checkIn(2)
  };
  for(AlertCopy copy:cards){
   LinearLayout card=panel(root,0xff645370);
   card.addView(text(copy.tag,12,copy.color));space(card,5);
   TextView title=text(copy.title,18,WHITE);title.setTypeface(null,Typeface.BOLD);card.addView(title);
   space(card,5);card.addView(text(copy.body,14,MUTED));
  }
  button(root,"Send test workout heads-up",this::testHeadsUp);
  button(root,"Choose workout sound",()->ReminderSound.menu(this));
  backButton(root,"Back to Settings",()->show(3));
 }
 void testHeadsUp(){
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},9);return;
  }
  if(!Notices.enabled(this,Notices.WORKOUT_CHANNEL)){
   toast("Turn on Workout reminders in Android first.");ReminderSound.openChannel(this);return;
  }
  long now=System.currentTimeMillis();
  Notices.early(this,null,null,now+15*WorkoutAlert.MINUTE,now,true);
 }
 void testNotice(boolean delayed){
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},4);return;}
  if(!Notices.enabled(this,"reminders")){toast("Workout reminders are blocked in Android notification settings.");return;}
  if(!delayed){Reminders.testNow(this);return;}
  boolean exact=Reminders.test(this);toast(exact?"Test scheduled for 15 seconds. You can lock your phone.":"Test scheduled. Android may deliver it late without exact-alarm permission.");
 }

 void walkingLevel(){
  LinearLayout card=panel(root,0xff645370),line=row(),details=col();
  levelLabel=text("",19,LILAC);details.addView(levelLabel);space(details,5);
  levelDetail=text("",14,MUTED);details.addView(levelDetail);
  line.addView(details,new LinearLayout.LayoutParams(0,-2,1));
  levelRing=new Ring(LILAC,0,"★");line.addView(levelRing,new LinearLayout.LayoutParams(dp(62),dp(62)));
  card.addView(line);
  stepChallenge=button(card,"Step targets  ›",this::stepTargets);
  refreshLevel();
 }
 void stepTargets(){
  int current=Store.goal(this),starter=Progression.STARTER_STEPS;
  int unlocked=Progression.unlockedStepGoal(p().getInt("walk_xp",0));
  String explanation="Current target: "+String.format(Locale.getDefault(),"%,d steps",current)+
    ". Walking earns XP and unlocks higher targets. You can always go back to the starter target.";
  AlertDialog.Builder b=new AlertDialog.Builder(this).setTitle("Daily step target").setMessage(explanation)
    .setNegativeButton("Keep current",null);
  if(current!=starter)b.setNeutralButton("Use starter",(v,w)->chooseStepTarget(starter));
  if(unlocked>starter&&current!=unlocked)b.setPositiveButton("Use "+String.format(Locale.getDefault(),"%,d",unlocked),(v,w)->chooseStepTarget(unlocked));
  b.show();
 }
 void chooseStepTarget(int target){
  p().edit().putInt("goal",target).remove("walk_challenge_base").apply();
  refreshSteps();refreshLevel();
  if(page==FitnessRoutes.SETTINGS)show(page);
 }
 void refreshLevel(){
  if((page!=FitnessRoutes.HEALTH&&page!=FitnessRoutes.STAMINA)||levelLabel==null)return;
  int xp=p().getInt("walk_xp",0),level=Progression.level(xp);
  String title="Walking · Level "+level, detail=level==Progression.MAX_LEVEL?"Top level · keep your own pace":
      (xp%Progression.XP_PER_LEVEL)+"/"+Progression.XP_PER_LEVEL+" XP to next level · up to 6 XP per day";
  if(!title.contentEquals(levelLabel.getText()))levelLabel.setText(title);
  if(!detail.contentEquals(levelDetail.getText()))levelDetail.setText(detail);
  float progress=level==Progression.MAX_LEVEL?1f:(xp%Progression.XP_PER_LEVEL)/(float)Progression.XP_PER_LEVEL;
  if(progress!=levelRing.progress){levelRing.progress=progress;levelRing.invalidate();}
  levelRing.setContentDescription(title);
  int next=Progression.unlockedStepGoal(xp);
  String challenge=next>Store.goal(this)?String.format(Locale.getDefault(),"%,d steps unlocked  ›",next):"Step targets  ›";
  if(!challenge.contentEquals(stepChallenge.getText()))stepChallenge.setText(challenge);
 }
 void enableWalkingNudge(){
  WalkingNudge.channel(this);
  if(!WalkingNudge.supported(this)){toast("This phone doesn’t expose a hardware step sensor for walking nudges.");return;}
  if(!WalkingNudge.granted(this)){
   requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION},31);return;
  }
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},32);return;
  }
  if(!Notices.enabled(this,WalkingNudge.CHANNEL)||!Notices.enabled(this,"tracking")){
   toast("Allow Fitness notifications, including Walking nudges and Live activity, in Android Settings.");return;
  }
  p().edit().putBoolean(WalkingNudge.PREF,true).apply();
  WalkingNudge.armIfIdle(this);travelSettings();
 }
 void refreshNudgeStatus(){
  if(nudgeStatus==null)return;
  String current=WalkingNudge.diagnostic(this);
  if(!current.contentEquals(nudgeStatus.getText()))nudgeStatus.setText(current);
 }
 void testWalkingPrompt(boolean delayed){
  if(!Notices.enabled(this,WalkingNudge.CHANNEL)){toast("Allow Walking nudges notifications in Android Settings first.");return;}
  if(!delayed){WalkingNudgePreview.show(this);toast("Test sent. Check your notification shade.");return;}
  boolean exact=WalkingNudgePreview.later(this);
  toast(exact?"Test scheduled in 15 seconds. You can lock your phone now.":"Test requested. Android may deliver it later than 15 seconds.");
 }
 void travelSettings(){
  show(4);heading("Travel & walking");
  LinearLayout nudge=panel(root,0xff49645a);
  nudge.addView(text("Walking nudges",18,MINT));space(nudge,5);
  nudge.addView(text("While counting is off, your phone’s step sensor can spot a sustained walk and ask if you want to start. No steps from before you say yes are added. Android keeps a quiet Live activity notification visible while it listens.",14,MUTED));
  WalkingNudge.channel(this);
  space(nudge,8);nudgeStatus=text("",14,MINT);nudge.addView(nudgeStatus);refreshNudgeStatus();
  if(p().getBoolean(WalkingNudge.PREF,false)){
   button(nudge,"Retry walking nudges",()->{WalkingNudge.retry(this);refreshNudgeStatus();});
   button(nudge,"Turn off walking nudges",()->{
    p().edit().putBoolean(WalkingNudge.PREF,false).apply();WalkingNudge.clearPrompt(this);
    if(!TrackingService.running())stopService(new Intent(this,TrackingService.class));
    travelSettings();
   });
  }else button(nudge,"Turn on walking nudges",this::enableWalkingNudge);
  if(!WalkingNudge.granted(this))button(nudge,"Allow Physical activity",this::enableWalkingNudge);
  if(!Notices.enabled(this,WalkingNudge.CHANNEL)||!Notices.enabled(this,"tracking")){
   button(nudge,"Open Android notification settings",()->startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName())));
  }
  button(nudge,"Send test walking prompt",()->testWalkingPrompt(false));
  button(nudge,"Test in 15 seconds (lock screen)",()->testWalkingPrompt(true));
  LinearLayout card=panel(root,0xff49645a);card.addView(text("Ignore vehicle-like motion",18,MINT));
  space(card,6);card.addView(text("Optional GPS speed helps separate faster travel from footsteps. It may miss slow cars or group fast cycling with vehicles. It cannot tell a road from a footpath.",14,MUTED));
  card.addView(text("Runs only while step tracking is on. It can use extra battery, and it never saves a route.",14,MUTED));
  Switch filter=soundSwitch();filter.setText("Use travel filter");filter.setTextColor(WHITE);
  filter.setChecked(p().getBoolean(TravelGpsService.PREF,false));card.addView(filter);
  filter.setOnCheckedChangeListener((b,v)->{
   p().edit().putBoolean(TravelGpsService.PREF,v).apply();
   if(v&&!TravelGpsService.granted(this)){
    requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},10);return;
   }
   if(v)TravelGpsService.ifReady(this);else stopService(new Intent(this,TravelGpsService.class));
   travelSettings();
  });
  card.addView(text(TravelGpsService.status(this),13,MUTED));
  if(filter.isChecked()&&!TravelGpsService.granted(this))button(card,"Allow precise GPS",()->
      requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},10));
  LinearLayout walks=panel(root,0xff645370);
  walks.addView(text("Unlogged walks",18,LILAC));space(walks,5);
  walks.addView(text("After sustained footsteps outside an active workout, Fitness can ask “Add to stamina?” up to once a day. Nothing is logged unless you confirm.",14,MUTED));
  Switch prompt=soundSwitch();prompt.setText("Prompt after an unlogged walk");prompt.setTextColor(WHITE);
  prompt.setChecked(p().getBoolean(WalkPrompt.ENABLED,true));walks.addView(prompt);
  prompt.setOnCheckedChangeListener((b,v)->{p().edit().putBoolean(WalkPrompt.ENABLED,v).apply();if(!v)WalkPrompt.clear(this);});
  backButton(root,"Back to Settings",()->show(3));
 }
 void checkInSettings(){
  show(4);heading("Daily check-ins");
  root.addView(text("These are optional reminders, not estimates of hunger, thirst or health. Times follow your phone.",15,MUTED));
  if(!Notices.enabled(this,CheckIns.CHANNEL))button(root,"Allow check-in notifications",()->checkInTest(false));
  for(int kind=0;kind<CheckIns.KEYS.length;kind++){
   final int k=kind;String key=CheckIns.KEYS[k];LinearLayout l=panel(root,0);
   Switch sw=soundSwitch();sw.setText(CheckIns.NAMES[k]);sw.setTextColor(WHITE);
   sw.setChecked(p().getBoolean(key,false));l.addView(sw);
   sw.setOnCheckedChangeListener((b,v)->{p().edit().putBoolean(key,v).apply();CheckIns.schedule(this);});
   if(k==0){
    l.addView(text("At most once a day, 8 am–9 pm, while tracking and receiving phone motion. Carry your phone for a meaningful check-in.",13,MUTED));
    button(l,"No movement for "+CheckIns.idleMinutes(p())+" minutes  ›",()->new AlertDialog.Builder(this)
       .setTitle("Movement check-in delay").setItems(new String[]{"45 minutes","60 minutes","90 minutes","120 minutes"},(d,i)->{
        p().edit().putInt("check_idle_choice",i).apply();checkInSettings();
       }).show());
   }else{
    int minute=CheckIns.minutes(p(),k);
    button(l,java.time.LocalTime.of(minute/60,minute%60).format(java.time.format.DateTimeFormatter.ofPattern("h:mm a",Locale.getDefault()))+"  ›",
       ()->new TimePickerDialog(this,(view,h,m)->{p().edit().putInt(key+"_minute",h*60+m).apply();CheckIns.schedule(this);checkInSettings();},
       minute/60,minute%60,android.text.format.DateFormat.is24HourFormat(this)).show());
   }
  }
  button(root,"Send test check-in now",()->checkInTest(false));
  button(root,"Test in 15 seconds (lock your phone)",()->checkInTest(true));
  backButton(root,"Back to settings",()->show(3));
 }
 void checkInTest(boolean delayed){
  if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
   requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},4);return;
  }
  if(!Notices.enabled(this,CheckIns.CHANNEL)){
   startActivity(new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
    .putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName()).putExtra(Settings.EXTRA_CHANNEL_ID,CheckIns.CHANNEL));
   return;
  }
  if(delayed)toast(CheckIns.testLater(this)?"Test set for 15 seconds. Lock your phone.":"Test scheduled. Android may deliver it late.");
  else CheckIns.testNow(this);
 }
 void settings(){heading("Settings");sparkles.settings(root);SilentAlertSound.settings(this,root);button(root,"Edit machine weights",()->guided.setup(false));button(root,"Exact alarm settings (optional)",()->{if(Build.VERSION.SDK_INT>=31)try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,android.net.Uri.parse("package:"+getPackageName())));}catch(Exception e){toast("Exact alarms unavailable");}});button(root,"Edit profile",()->profile());button(root,"Progress photos",()->photos());LinearLayout l=panel(root,0);l.addView(text(Notices.enabled(this,"reminders")?"Workout notifications are allowed":"Workout notifications are blocked by Android",14,MUTED));space(l,8);toggle(l,"Scheduled workout reminders","reminders");
 toggle(l,"15-minute heads-up","reminder_15min");toggle(l,"Reminder at workout start","reminder_at_start");
 button(l,"Workout reminder sound  ›",()->ReminderSound.menu(this));button(l,"Preview Fitness alerts  ›",this::alertPreview);toggle(l,"Step goal achievements","milestones");button(l,"Android notification settings",()->{Intent i=new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,getPackageName());startActivity(i);});button(l,"Send test workout notification",()->testNotice(false));button(l,"Test in 15 seconds (lock your phone)",()->testNotice(true));button(l,"Check-ins and test alerts  ›",()->checkInSettings());button(l,"Boost screen-off steps for 2 hours",()->new AlertDialog.Builder(this).setTitle("Boost screen-off tracking?").setMessage("Keeps the phone’s processor awake for up to two hours while step tracking runs. This may use more battery. Stop tracking any time to end the boost.").setNegativeButton("Cancel",null).setPositiveButton("Start boost",(d,w)->startTracking(true)).show());button(l,"Travel & walking  ›",this::travelSettings);button(l,"Permission setup  ›",()->permissions.open(false));button(l,"App permissions / battery settings",()->startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName()))));button(l,"Daily step goal: "+Store.goal(this),this::stepTargets);root.addView(text("Private offline storage. Tracking requires a supported phone sensor and permission. Android may delay reminders, and force-stopping the app disables background work until reopened.",14,MUTED));}
}
