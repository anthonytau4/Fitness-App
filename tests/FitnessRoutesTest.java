package nz.fitness.tracker;

import java.util.HashSet;
import java.util.List;

final class FitnessRoutesTest {
    private static void ok(boolean b) { if(!b) throw new AssertionError(); }
    public static void main(String[] args) {
        int[] sections=FitnessRoutes.SECTIONS;
        ok(sections.length==5 && FitnessRoutes.QUICK_TABS.length==3);
        ok(new HashSet<>(List.of(FitnessRoutes.HOME,FitnessRoutes.SCHEDULE,FitnessRoutes.HISTORY,FitnessRoutes.SETTINGS,
                FitnessRoutes.DETAIL,FitnessRoutes.WORKOUT,FitnessRoutes.FOOD,FitnessRoutes.PERMISSIONS,FitnessRoutes.TRENDS,
                FitnessRoutes.HEALTH,FitnessRoutes.STRENGTH,FitnessRoutes.STAMINA,FitnessRoutes.FOCUS,FitnessRoutes.FOOD_PROGRAM,FitnessRoutes.PROTEIN_LOG)).size()==15);
        ok(FitnessRoutes.title(sections[0]).equals("Health") && FitnessRoutes.title(sections[3]).equals("Focus"));
        ok(FitnessRoutes.back(FitnessRoutes.TRENDS,FitnessRoutes.HOME)==FitnessRoutes.HEALTH);
        ok(FitnessRoutes.back(FitnessRoutes.DETAIL,FitnessRoutes.STRENGTH)==FitnessRoutes.STRENGTH);
        ok(FitnessRoutes.foodArea(FitnessRoutes.PROTEIN_LOG));
        ok(FitnessRoutes.back(FitnessRoutes.PROTEIN_LOG,FitnessRoutes.HOME)==FitnessRoutes.FOOD);
        ok(!FitnessRoutes.fitnessArea(FitnessRoutes.PERMISSIONS));
        ok(FocusClock.total(2)==120000 && FocusClock.total(10)==600000);
        ok(FocusClock.remaining(120000,120000,1000,61000)==60000);
        ok(FocusClock.remaining(120000,60000,0,200000)==60000);
        ok(FocusClock.remaining(120000,60000,100000,230000)==0);
        ok(FocusClock.display(59999).equals("1:00") && FocusClock.display(0).equals("0:00"));
        System.out.println("Five Fitness sections, unique routes, back destinations and meditation timer passed");
    }
}
