package nz.fitness.tracker;

final class RepCoach {
    private RepCoach() {}
    static boolean sameWeight(String logged,String current) {
        try {
            double x=Double.parseDouble(logged), y=Double.parseDouble(current);
            return Double.isFinite(x)&&Double.isFinite(y)&&x>=0&&y>=0&&Math.abs(x-y)<0.0001;
        } catch (NumberFormatException e) { return false; }
    }
    static int suggested(int unlocked,int recent, boolean comfortable) {
        if(recent<=0)return unlocked;
        int checked=Math.min(unlocked,recent);
        // A hard set can bring the next target down; no automatic weight increase.
        return comfortable ? checked : Math.max(1,checked-1);
    }
    static int nextWorkout(int unlocked,int baseline,int recent,boolean comfortable) {
        int current=suggested(unlocked,recent,comfortable);
        return comfortable && unlocked>baseline && recent>=baseline ? Math.min(unlocked,current+1) : current;
    }
    static int sameSession(int target,int actual,boolean comfortable) {
        return actual>0 ? suggested(target,actual,comfortable) : target;
    }
}
