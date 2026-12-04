package nz.fitness.tracker;

import java.util.ArrayDeque;

/** Conservative heuristic. It classifies motion, never a road, route or driver. */
final class TravelMode {
    static final int UNKNOWN=0, ON_FOOT=1, FAST_TRAVEL=2;
    private static final long STEP_WINDOW=14_000L, GPS_EXPIRY=55_000L;
    private long lastFix=-1,strongSince=-1,weakSince=-1,slowSince=-1,stoppedSince=-1,lastStep=-1;
    private float latestSpeed;
    private boolean fast;
    private final ArrayDeque<long[]> feet=new ArrayDeque<>();

    void steps(long at,int count){
        if(count<=0||at<=lastStep)return;
        lastStep=at;
        feet.addLast(new long[]{at,count});
        expireSteps(at);
    }
    private void expireSteps(long at){
        while(!feet.isEmpty()&&feet.peekFirst()[0]<at-STEP_WINDOW)feet.removeFirst();
    }
    private boolean cadence(long at){
        expireSteps(at);
        if(feet.size()<2||at-lastStep>8_000)return false;
        long start=feet.peekFirst()[0], span=lastStep-start;
        if(span<3_000)return false;
        long collected=-feet.peekFirst()[1];
        for(long[] event:feet)collected+=event[1];
        return collected>=7&&collected*1000L>=span*7L/10&&collected*1000L<=span*5L;
    }
    static boolean validFix(float speed,float accuracy,float speedAccuracy){
        return Float.isFinite(speed)&&speed>=0&&speed<=90&&Float.isFinite(accuracy)&&accuracy>0&&accuracy<=25&&
                Float.isFinite(speedAccuracy)&&speedAccuracy>=0&&speedAccuracy<=2.2f;
    }
    void speed(long at,float mps,float accuracy,float speedAccuracy){
        if(at<=lastFix||!validFix(mps,accuracy,speedAccuracy))return;
        if(lastFix>=0&&at-lastFix>GPS_EXPIRY)fast=false;
        if(lastFix<0||at-lastFix>14_000)strongSince=weakSince=slowSince=stoppedSince=-1;
        lastFix=at;latestSpeed=mps;
        strongSince=mps>=9.8f?(strongSince<0?at:strongSince):-1;  // about 35 km/h
        weakSince=mps>=6.3f&&!cadence(at)?(weakSince<0?at:weakSince):-1;
        slowSince=mps<=3.5f?(slowSince<0?at:slowSince):-1;
        stoppedSince=mps<=0.6f?(stoppedSince<0?at:stoppedSince):-1;
        if((strongSince>=0&&at-strongSince>=12_000)||(weakSince>=0&&at-weakSince>=24_000))fast=true;
        if((slowSince>=0&&at-slowSince>=12_000&&cadence(at))||
           (stoppedSince>=0&&at-stoppedSince>=40_000))fast=false;
    }
    int state(long at){
        boolean current=lastFix>=0&&at>=lastFix&&at-lastFix<=GPS_EXPIRY;
        if(current&&fast)return FAST_TRAVEL;
        if(cadence(at)&&(!current||latestSpeed<6.3f))return ON_FOOT;
        return UNKNOWN;
    }
}
