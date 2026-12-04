package nz.fitness.tracker;

/** Everyday goal completion, not a health, recovery, or fitness level score. */
final class DailyScore {
    private DailyScore() {}
    static int calculate(int steps,int stepGoal,int workoutMinutes,int workoutGoal,int waterMl,int waterGoal) {
        double total=0;
        int count=0;
        if(stepGoal>0){total+=fraction(steps,stepGoal);count++;}
        if(workoutGoal>0){total+=fraction(workoutMinutes,workoutGoal);count++;}
        if(waterGoal>0){total+=fraction(waterMl,waterGoal);count++;}
        return count==0?0:(int)Math.round(100*total/count);
    }
    static int percent(int value,int goal){return goal<=0?0:(int)Math.round(100*fraction(value,goal));}
    private static double fraction(int value,int goal){return Math.min(1d,Math.max(0,value)/(double)goal);}
}
