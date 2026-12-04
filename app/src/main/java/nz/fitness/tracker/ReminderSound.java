package nz.fitness.tracker;

import android.app.AlertDialog;
import android.content.*;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import android.provider.OpenableColumns;
import android.provider.Settings;
import java.io.*;
import java.util.Locale;

final class ReminderSound {
    static final int PICK_AUDIO=24;
    private static final long MAX_FILE=6L*1024*1024;
    private static final String CHIME_NAME="Fitness - Three Dot Chime";
    private static final String CHIME_URI="fitness_chime_media";

    static void menu(MainActivity a){
        a.show(4);a.heading("Workout reminder sound");
        android.widget.LinearLayout card=a.panel(a.root,0xff645370);
        card.addView(a.text("This sound is for Fitness workout alerts: 15-minute heads-ups, starts, and rest timers. It doesn’t change your phone’s default.",15,a.WHITE));
        a.button(card,"Choose sound in Android",()->openChannel(a));
        if(Build.VERSION.SDK_INT>=29){
            a.button(card,"Import an audio file",()->pick(a));
            a.button(card,"Add the Fitness chime",()->importTone(a,null));
            a.button(card,"Add Workout Ping",()->importTone(a,null,true));
            card.addView(a.text("Imported clips go into Android’s notification sounds. Then choose the clip under Sound. A short clip works best.",13,a.MUTED));
        }else{
            card.addView(a.text("Choose an installed notification sound. In-app file import needs Android 10 or later.",13,a.MUTED));
        }
        a.button(card,"Play it with a test heads-up",a::testHeadsUp);
        a.backButton(a.root,"Back to Settings",()->a.show(3));
    }
    static void openChannel(MainActivity a){
        Notices.channels(a);
        try{a.startActivity(new Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE,a.getPackageName()).putExtra(Settings.EXTRA_CHANNEL_ID,Notices.WORKOUT_CHANNEL));}
        catch(ActivityNotFoundException e){
            try{a.startActivity(new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE,a.getPackageName()));}
            catch(ActivityNotFoundException ignored){a.toast("Open Android Settings → Apps → Fitness → Notifications.");}
        }
    }
    private static void pick(MainActivity a){
        try{
            a.startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT).setType("audio/*")
                .addCategory(Intent.CATEGORY_OPENABLE),PICK_AUDIO);
        }catch(ActivityNotFoundException e){a.toast("No audio picker on this device. Choose a sound in Android instead.");}
    }
    static void importTone(MainActivity a,Uri source){importTone(a,source,false);}
    private static void importTone(MainActivity a,Uri source,boolean ping){
        if(Build.VERSION.SDK_INT<29){a.toast("Audio import needs Android 10 or later.");return;}
        Context c=a.getApplicationContext();
        a.toast(source==null?"Adding your Fitness sound…":"Importing your sound…");
        new Thread(()->{
            try{
                String name=source==null?addChime(c,ping):addFile(c,source);
                a.runOnUiThread(()->{
                    if(a.isFinishing()||a.isDestroyed())return;
                    new AlertDialog.Builder(a).setTitle("Sound added")
                       .setMessage("Under Sound, select “"+name+"”. Android might list it under My Sounds or Custom.")
                       .setNegativeButton("Later",null).setPositiveButton("Choose sound",(d,w)->openChannel(a)).show();
                });
            }catch(Exception ex){a.runOnUiThread(()->{
                if(!a.isFinishing()&&!a.isDestroyed())a.toast("Couldn’t import that sound. Try an MP3, WAV, OGG, or M4A under 6 MB.");
            });}
        },"fitness-tone-import").start();
    }
    private static String addFile(Context c,Uri source)throws IOException{
        ContentResolver resolver=c.getContentResolver();
        String raw=null;
        try(Cursor rows=resolver.query(source,new String[]{OpenableColumns.DISPLAY_NAME,OpenableColumns.SIZE},null,null,null)){
            if(rows!=null&&rows.moveToFirst()){
                raw=rows.getString(0);
                if(!rows.isNull(1)&&rows.getLong(1)>MAX_FILE)throw new IOException("Large clip");
            }
        }
        String ext=extension(raw,resolver.getType(source));
        String stem=raw==null?"Fitness reminder":raw.replaceFirst("\\.[^.]+$","")
            .replaceAll("[^\\p{L}\\p{N} _-]"," ").replaceAll(" +"," ").trim();
        if(stem.isEmpty())stem="Fitness reminder";
        if(stem.length()>64)stem=stem.substring(0,64).trim();
        if(stem.isEmpty())stem="Fitness reminder";
        try(InputStream in=resolver.openInputStream(source)){
            if(in==null)throw new IOException("Missing clip");
            Uri target=publish(c,in,stem,ext);
            return soundName(c,target,stem);
        }
    }
    private static String addChime(Context c,boolean ping)throws IOException{
        String key=ping?"fitness_ping_media":CHIME_URI;
        String name=ping?"Fitness - Workout Ping":CHIME_NAME;
        String old=Store.p(c).getString(key,"");
        if(!old.isEmpty()){
            try(InputStream in=c.getContentResolver().openInputStream(Uri.parse(old))){
                if(in!=null)return soundName(c,Uri.parse(old),name);
            }catch(IOException|RuntimeException ignored){}
        }
        Uri uri=publish(c,new ByteArrayInputStream(ping?FitnessChime.workoutPing():FitnessChime.wave()),name,"wav");
        Store.p(c).edit().putString(key,uri.toString()).apply();
        return soundName(c,uri,name);
    }
    private static String soundName(Context c,Uri uri,String fallback){
        try(Cursor row=c.getContentResolver().query(uri,new String[]{MediaStore.Audio.Media.TITLE},null,null,null)){
            String title=row!=null&&row.moveToFirst()?row.getString(0):null;
            return title==null||title.isEmpty()?fallback:title;
        }catch(RuntimeException ignored){return fallback;}
    }
    private static String extension(String file,String mime)throws IOException{
        if(file!=null&&file.contains(".")){
            String ext=file.substring(file.lastIndexOf('.')+1).toLowerCase(Locale.ROOT);
            if(ext.equals("mp3")||ext.equals("wav")||ext.equals("ogg")||ext.equals("m4a")||ext.equals("flac")||ext.equals("aac"))
                return ext;
        }
        if("audio/mpeg".equals(mime))return "mp3";
        if("audio/wav".equals(mime)||"audio/x-wav".equals(mime))return "wav";
        if("audio/ogg".equals(mime))return "ogg";
        if("audio/mp4".equals(mime)||"audio/x-m4a".equals(mime))return "m4a";
        if("audio/flac".equals(mime))return "flac";
        if("audio/aac".equals(mime))return "aac";
        throw new IOException("Unsupported notification sound file");
    }
    private static Uri publish(Context c,InputStream input,String name,String ext)throws IOException{
        ContentResolver resolver=c.getContentResolver();
        ContentValues values=new ContentValues();
        String mime=ext.equals("mp3")?"audio/mpeg":ext.equals("m4a")?"audio/mp4":"audio/"+ext;
        values.put(MediaStore.Audio.Media.DISPLAY_NAME,name+"."+ext);
        values.put(MediaStore.Audio.Media.TITLE,name);
        values.put(MediaStore.Audio.Media.MIME_TYPE,mime);
        values.put(MediaStore.Audio.Media.RELATIVE_PATH,Environment.DIRECTORY_NOTIFICATIONS+"/");
        values.put(MediaStore.Audio.Media.IS_PENDING,1);
        Uri item=resolver.insert(MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),values);
        if(item==null)throw new IOException("Cannot create notification sound");
        try{
            try(OutputStream out=resolver.openOutputStream(item)){
                if(out==null)throw new IOException("Cannot write notification sound");
                long size=0;byte[] buffer=new byte[8192];int n;
                while((n=input.read(buffer))!=-1){
                    size+=n;if(size>MAX_FILE)throw new IOException("Large clip");
                    out.write(buffer,0,n);
                }
                if(size==0)throw new IOException("Empty clip");
            }
            ContentValues ready=new ContentValues();ready.put(MediaStore.Audio.Media.IS_PENDING,0);
            if(resolver.update(item,ready,null,null)==0)throw new IOException("Sound wasn’t published");
            return item;
        }catch(IOException|RuntimeException ex){
            try{resolver.delete(item,null,null);}catch(RuntimeException ignored){}
            throw ex;
        }
    }
}
