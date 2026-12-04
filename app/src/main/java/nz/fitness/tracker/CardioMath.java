package nz.fitness.tracker;

final class CardioMath {
    static final int BIN_SECONDS=15, MAX_BINS=1920;
    static int durationGoal(int usual,boolean light,boolean steady){
        int n=Math.max(1,Math.min(180,usual));
        if(light)return Math.max(1,(n+1)/2);
        return Math.min(180,n+(steady?Math.max(1,Math.min(2,n/10)):0));
    }
    static int stepGoal(int usual,boolean light,boolean steady){
        int n=Math.max(1,Math.min(50000,usual));
        if(light)return Math.max(1,(n+1)/2);
        return Math.min(50000,n+(steady?Math.max(1,Math.min(150,n/20)):0));
    }
    static int bin(long seconds){
        return (int)Math.min(MAX_BINS-1,Math.max(0,seconds)/BIN_SECONDS);
    }
    static float goalProgress(long elapsed,int steps,int goal,boolean stepsMode){
        return Math.min(1f,Math.max(0f,(stepsMode?steps:elapsed/60f)/Math.max(1,goal)));
    }
    static double cadence(int steps,long seconds){return seconds<=0?0:steps*60.0/seconds;}
    static boolean validSpeed(float mps){return Float.isFinite(mps)&&mps>=0&&mps<=13;}
    static double kmh(double metersPerSecond){return metersPerSecond*3.6;}
}
