package nz.fitness.tracker;

/** Recognize a sustained bout without counting it as a workout until the user agrees. */
final class UnloggedWalk {
    static final long REST=70_000L;
    private long first=-1,last=-1;
    private int count;
    private boolean estimated;
    static final class Bout{
        final int steps,minutes;final boolean estimated;
        final long ended;
        Bout(int steps,int minutes,boolean estimated,long ended){
            this.steps=steps;this.minutes=minutes;this.estimated=estimated;this.ended=ended;
        }
    }
    void add(long time,int steps,boolean motionEstimate){
        if(steps<=0||steps>100||time<=last)return;
        if(last>=0&&time-last>=REST)clear();
        if(first<0)first=time;
        last=time;count+=steps;estimated|=motionEstimate;
    }
    boolean pending(){return last>=0;}
    long deadline(){return last<0?0:last+REST;}
    Bout finish(long now){
        if(!pending()||now<deadline())return null;
        long span=last-first;
        Bout out=null;
        if(now-last<=12*60_000L&&span>=6*60_000L&&span<=5*60*60_000L&&count>=(estimated?500:360)&&
           count*1000L>=span/2&&count*1000L<=span*5)
            out=new Bout(count,(int)Math.max(1,Math.round(span/60_000.0)),estimated,last);
        clear();return out;
    }
    void clear(){first=last=-1;count=0;estimated=false;}
}
