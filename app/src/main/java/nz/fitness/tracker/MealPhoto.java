package nz.fitness.tracker;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.ImageDecoder;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class MealPhoto {
    static final int PICK=34,CAMERA=35;
    private final MainActivity a;
    private LocalDate pending=LocalDate.now();
    private int generation;

    MealPhoto(MainActivity a){this.a=a;}
    void save(Bundle b){b.putString("meal_photo_day",pending.toString());}
    void restore(Bundle b){
        if(b!=null)try{pending=LocalDate.parse(b.getString("meal_photo_day",""));}catch(Exception ignored){}
    }
    void choose(LocalDate day){
        pending=day;
        new AlertDialog.Builder(a).setTitle("Log a meal from a photo")
            .setMessage("The photo stays on this phone. Pick or take one clear photo of a single dish. You’ll confirm the food and portion before saving.")
            .setPositiveButton("Choose photo",(d,w)->a.pick(PICK))
            .setNeutralButton("Take photo",(d,w)->{
                try{a.startActivityForResult(new Intent(MediaStore.ACTION_IMAGE_CAPTURE),CAMERA);}
                catch(Exception ex){a.toast("Couldn’t open the camera. Try choosing an existing photo.");}
            })
            .setNegativeButton("Cancel",null).show();
    }
    void result(int code,Intent data){
        if(data==null)return;
        Uri uri=code==PICK?data.getData():null;
        Bitmap thumbnail=code==CAMERA&&data.getExtras()!=null&&data.getExtras().get("data") instanceof Bitmap?
            (Bitmap)data.getExtras().get("data"):null;
        if(uri==null&&thumbnail==null){a.toast("No photo was returned. Try choosing one instead.");return;}
        LocalDate date=pending;int serial=++generation;
        AlertDialog loading=new AlertDialog.Builder(a).setTitle("Looking at your meal")
            .setMessage("Working on this phone. Nothing has been logged yet.")
            .setNegativeButton("Cancel",(d,w)->generation++).create();
        loading.setOnCancelListener(d->generation++);loading.show();
        new Thread(()->{
            Bitmap photo=null;List<MealNutrition.Guess> guesses=Collections.emptyList();boolean failed=false;
            try{
                photo=thumbnail!=null?thumbnail:decode(uri);
                guesses=FoodPhotoModel.estimate(a.getApplicationContext(),photo);
            }catch(Exception|LinkageError ignored){failed=true;}
            Bitmap image=photo;List<MealNutrition.Guess> results=guesses;boolean unavailable=failed;
            a.runOnUiThread(()->{
                if(a.isFinishing()||a.isDestroyed()||serial!=generation){if(image!=null)image.recycle();return;}
                loading.dismiss();
                review(date,image,results,unavailable);
            });
        },"FitnessMealPhoto").start();
    }
    private Bitmap decode(Uri uri)throws IOException{
        if(Build.VERSION.SDK_INT>=28){
            return ImageDecoder.decodeBitmap(ImageDecoder.createSource(a.getContentResolver(),uri),(decoder,info,source)->{
                int w=info.getSize().getWidth(),h=info.getSize().getHeight(),max=Math.max(w,h);
                if(max>960){decoder.setTargetSize(Math.max(1,w*960/max),Math.max(1,h*960/max));}
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            });
        }
        BitmapFactory.Options opt=new BitmapFactory.Options();
        opt.inJustDecodeBounds=true;
        try(InputStream in=a.getContentResolver().openInputStream(uri)){BitmapFactory.decodeStream(in,null,opt);}
        if(opt.outWidth<=0||opt.outHeight<=0)throw new IOException("Invalid image");
        opt.inSampleSize=1;
        while(Math.max(opt.outWidth,opt.outHeight)/opt.inSampleSize>1150)opt.inSampleSize*=2;
        opt.inJustDecodeBounds=false;
        Bitmap out;
        try(InputStream in=a.getContentResolver().openInputStream(uri)){out=BitmapFactory.decodeStream(in,null,opt);}
        if(out==null)throw new IOException("Invalid image");
        try(InputStream in=a.getContentResolver().openInputStream(uri)){
            if(in==null)return out;
            int exif=new ExifInterface(in).getAttributeInt(ExifInterface.TAG_ORIENTATION,ExifInterface.ORIENTATION_NORMAL);
            android.graphics.Matrix m=new android.graphics.Matrix();
            switch(exif){
                case 2:m.setScale(-1,1);break;
                case 3:m.setRotate(180);break;
                case 4:m.setScale(1,-1);break;
                case 5:m.setRotate(90);m.postScale(-1,1);break;
                case 6:m.setRotate(90);break;
                case 7:m.setRotate(270);m.postScale(-1,1);break;
                case 8:m.setRotate(270);break;
                default:return out;
            }
            Bitmap corrected=Bitmap.createBitmap(out,0,0,out.getWidth(),out.getHeight(),m,true);
            if(corrected!=out)out.recycle();
            return corrected;
        }catch(IOException ignored){return out;}
    }
    private void review(LocalDate date,Bitmap photo,List<MealNutrition.Guess> guesses,boolean unavailable){
        LinearLayout form=a.form();
        if(photo!=null){
            ImageView preview=new ImageView(a);preview.setImageBitmap(photo);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
            preview.setContentDescription("Selected meal photo");form.addView(preview,new LinearLayout.LayoutParams(-1,a.dp(132)));
        }
        form.addView(a.text(unavailable?"The photo couldn’t be analysed. Choose a food below or enter it manually.":
            guesses.isEmpty()?"I couldn’t recognise this confidently. Choose a food or enter it manually.":
            "The photo suggests these foods. Confirm the dish before moving on.",14,a.MUTED));
        String suggested=guesses.isEmpty()?"":guesses.get(0).label();
        if(!guesses.isEmpty()){
            for(MealNutrition.Guess guess:guesses){
                MealNutrition.Food food=MealNutrition.match(guess.label());
                if(food!=null)a.button(form,"Looks like "+guess.label(),()->{reviewDialog.dismiss();portion(date,food);});
                else a.button(form,"Looks like "+guess.label()+" · enter values",()->{reviewDialog.dismiss();a.food.editEstimate(date,guess.label(),null,null);});
            }
        }
        a.button(form,"Pick a different food",()->{reviewDialog.dismiss();catalogue(date);});
        reviewDialog=new AlertDialog.Builder(a).setTitle("What’s on the plate?")
            .setView(a.wrap(form)).setNegativeButton("Cancel",null)
            .setPositiveButton("Enter manually",(d,w)->a.food.editEstimate(date,suggested,null,null)).create();
        reviewDialog.setOnDismissListener(d->{if(photo!=null)photo.recycle();});reviewDialog.show();
    }
    private AlertDialog reviewDialog;
    private void catalogue(LocalDate date){
        LinearLayout form=a.form();
        EditText search=a.field(form,"Find a food","",false);
        LinearLayout list=a.col();form.addView(list);
        AlertDialog dlg=new AlertDialog.Builder(a).setTitle("Choose a food").setView(a.wrap(form))
            .setNegativeButton("Cancel",null).setPositiveButton("Enter manually",(d,w)->a.food.editEstimate(date,search.getText().toString().trim(),null,null)).create();
        Runnable fill=()->{
            list.removeAllViews();String q=MealNutrition.normalize(search.getText().toString());
            for(MealNutrition.Food f:MealNutrition.FOODS){
                if(!q.isEmpty()&&!MealNutrition.normalize(f.name()+" "+f.aliases()).contains(q))continue;
                a.button(list,f.name(),()->{dlg.dismiss();portion(date,f);});
            }
            if(list.getChildCount()==0)list.addView(a.text("No match. Enter the values manually.",14,a.MUTED));
        };
        observe(search,fill);fill.run();dlg.show();
    }
    private void portion(LocalDate date,MealNutrition.Food f){
        LinearLayout form=a.form();
        form.addView(a.text("The photo can’t weigh food or see oils, sauces or ingredients underneath. This uses a typical recipe; adjust the weight or edit the numbers next.",14,a.MUTED));
        a.space(form,10);
        EditText grams=a.field(form,"Your portion (g)",String.valueOf(f.typicalGrams()),true);
        TextView result=a.text("",19,a.MINT);form.addView(result);
        Runnable recalc=()->{
            try{int g=MealNutrition.portion(grams.getText().toString());
                result.setText("~"+f.calories(g)+" kcal  ·  ~"+Shakes.grams(f.protein(g))+" protein");}
            catch(Exception ignored){result.setText("Enter 1–2,000 g to estimate");}
        };
        observe(grams,recalc);recalc.run();
        LinearLayout sizes=a.row();
        a.button(sizes,"Half",()->grams.setText(String.valueOf(Math.max(1,f.typicalGrams()/2))));
        a.button(sizes,"Typical",()->grams.setText(String.valueOf(f.typicalGrams())));
        a.button(sizes,"Large",()->grams.setText(String.valueOf((int)Math.round(f.typicalGrams()*1.5))));
        for(int j=0;j<sizes.getChildCount();j++)sizes.getChildAt(j).setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        form.addView(sizes);
        AlertDialog dlg=new AlertDialog.Builder(a).setTitle(f.name()).setView(a.wrap(form))
            .setNegativeButton("Cancel",null).setPositiveButton("Review entry",null).create();
        dlg.setOnShowListener(v->dlg.getButton(-1).setOnClickListener(w->{
            try{int g=MealNutrition.portion(grams.getText().toString());dlg.dismiss();a.food.editEstimate(date,f.name(),f.calories(g),f.protein(g));}
            catch(Exception ignored){grams.setError("Enter 1–2,000 g.");}
        }));dlg.show();
    }
    private static void observe(EditText input,Runnable change){
        input.addTextChangedListener(new TextWatcher(){
            public void beforeTextChanged(CharSequence s,int start,int count,int after){}
            public void onTextChanged(CharSequence s,int start,int before,int count){change.run();}
            public void afterTextChanged(Editable e){}
        });
    }
}
