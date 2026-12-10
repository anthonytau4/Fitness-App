package nz.fitness.tracker;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.tensorflow.lite.Interpreter;

final class FoodPhotoModel {
    static final int SIDE=192,LABELS=2024;
    static List<MealNutrition.Guess> estimate(Context context,Bitmap photo)throws Exception {
        List<String> labels=new ArrayList<>(LABELS);
        try(BufferedReader r=new BufferedReader(new InputStreamReader(context.getAssets().open("food/labels.txt"),StandardCharsets.UTF_8))){
            String line;while((line=r.readLine())!=null)labels.add(line);
        }
        if(labels.size()!=LABELS)throw new IllegalStateException("Food label mismatch");
        ByteBuffer model;
        try(var fd=context.getAssets().openFd("food/food.tflite");
            var input=new FileInputStream(fd.getFileDescriptor())){
            model=input.getChannel().map(FileChannel.MapMode.READ_ONLY,fd.getStartOffset(),fd.getDeclaredLength());
        }
        int side=Math.min(photo.getWidth(),photo.getHeight());
        Bitmap crop=Bitmap.createBitmap(photo,(photo.getWidth()-side)/2,(photo.getHeight()-side)/2,side,side);
        Bitmap scaled=Bitmap.createScaledBitmap(crop,SIDE,SIDE,true);
        if(crop!=scaled&&crop!=photo)crop.recycle();
        Bitmap whole=Bitmap.createBitmap(SIDE,SIDE,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(whole);
        canvas.drawColor(0xff807e79);
        float f=SIDE/(float)Math.max(photo.getWidth(),photo.getHeight());
        float w=photo.getWidth()*f,h=photo.getHeight()*f;
        canvas.drawBitmap(photo,null,new RectF((SIDE-w)/2,(SIDE-h)/2,(SIDE+w)/2,(SIDE+h)/2),new Paint(Paint.FILTER_BITMAP_FLAG));
        byte[][] close=new byte[1][LABELS],wide=new byte[1][LABELS];
        try(Interpreter worker=new Interpreter(model,new Interpreter.Options().setNumThreads(2))){
            worker.run(input(scaled),close);
            worker.run(input(whole),wide);
        }finally{
            if(scaled!=photo)scaled.recycle();
            whole.recycle();
        }
        byte[] scores=close[0];
        for(int i=0;i<LABELS;i++)scores[i]=(byte)((3*Byte.toUnsignedInt(scores[i])+Byte.toUnsignedInt(wide[0][i])+2)/4);
        return MealNutrition.suggestions(labels,scores);
    }
    private static ByteBuffer input(Bitmap bitmap){
        int[] rgb=new int[SIDE*SIDE];
        bitmap.getPixels(rgb,0,SIDE,0,0,SIDE,SIDE);
        ByteBuffer in=ByteBuffer.allocateDirect(SIDE*SIDE*3).order(ByteOrder.nativeOrder());
        for(int p:rgb){in.put((byte)(p>>16));in.put((byte)(p>>8));in.put((byte)p);}
        in.rewind();
        return in;
    }
}
