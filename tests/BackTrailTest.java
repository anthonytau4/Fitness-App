package nz.fitness.tracker;

import static nz.fitness.tracker.FitnessRoutes.*;
final class BackTrailTest {
    static void eq(int expected,int actual){if(expected!=actual)throw new AssertionError(expected+" != "+actual);}
    public static void main(String[] args){
        BackTrail t=new BackTrail();
        t.forward(HOME,HEALTH);t.forward(HEALTH,TRENDS);t.forward(TRENDS,TRENDS);
        eq(HEALTH,t.previous(TRENDS,HOME));eq(HOME,t.previous(HEALTH,HOME));
        t.forward(HOME,STRENGTH);t.forward(STRENGTH,DETAIL);t.forward(DETAIL,WORKOUT);
        eq(STRENGTH,t.previous(WORKOUT,STRENGTH));eq(HOME,t.previous(STRENGTH,HOME));
        t.forward(HOME,FOOD);t.forward(FOOD,FOOD_PROGRAM);t.forward(FOOD_PROGRAM,FOOD);
        eq(HOME,t.previous(FOOD,HOME));
        t.forward(HOME,SCHEDULE);t.forward(SCHEDULE,FOOD);t.forward(FOOD,HOME);
        eq(HOME,t.previous(SCHEDULE,HOME));
        t.forward(HOME,FOOD_PROGRAM);
        eq(HOME,t.previous(FOOD_PROGRAM,HOME));
        eq(FOOD,t.previous(FOOD_PROGRAM,HOME));
        System.out.println("Back trail, same-page updates, workouts, and tab returns passed");
    }
}
