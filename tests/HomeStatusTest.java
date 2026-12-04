package nz.fitness.tracker;

final class HomeStatusTest {
    static void ok(boolean condition){if(!condition)throw new AssertionError();}
    public static void main(String[] args){
        int[] order=HomeStatus.ORDER;
        ok(order.length==5 && order[0]==FitnessRoutes.STRENGTH && order[1]==FitnessRoutes.STAMINA &&
                order[2]==FitnessRoutes.FOCUS && order[3]==FitnessRoutes.HEALTH);
        ok(HomeStatus.lane("Strength: chest & arms")==FitnessRoutes.STRENGTH);
        ok(order[4]==FitnessRoutes.FOOD_PROGRAM && HomeStatus.settings(order[4]).contains("times"));
        ok(HomeStatus.lane("Line dancing")==FitnessRoutes.STAMINA && HomeStatus.lane("Gentle mobility")==FitnessRoutes.STAMINA);
        ok(HomeStatus.lane("Mindful meditation")==FitnessRoutes.FOCUS);
        ok(HomeStatus.lane("Rest day")==-1);
        ok(HomeStatus.savedLane("Partial workout")==-1 && HomeStatus.savedLane("Stamina")==-1);
        ok(HomeStatus.savedLane("Cardio")==FitnessRoutes.STAMINA);
        ok(HomeStatus.state(true,true,true)==HomeStatus.ACTIVE);
        ok(HomeStatus.state(false,true,true)==HomeStatus.SAVED);
        ok(HomeStatus.state(false,false,true)==HomeStatus.UPCOMING);
        ok(HomeStatus.state(false,false,false)==HomeStatus.READY);
        ok(HomeStatus.fourTier(0)==1 && HomeStatus.fourTier(4)==2 && HomeStatus.fourTier(999)==4);
        System.out.println("Home card order, honest status priority, and progress levels passed");
    }
}
