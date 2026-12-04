package nz.fitness.tracker;

import java.time.LocalDate;

final class MealPlanRulesTest {
    static void ok(boolean condition){if(!condition)throw new AssertionError();}
    public static void main(String[] args){
        LocalDate today=LocalDate.of(2026,12,4);
        ok(MealPlanRules.canLog(today,today,false));
        ok(MealPlanRules.canLog(today.minusDays(1),today,false));
        ok(!MealPlanRules.canLog(today.plusDays(1),today,false));
        ok(!MealPlanRules.canLog(today,today,true));
        ok(MealPlanRules.validName(" Toast & fruit "));
        ok(!MealPlanRules.validName("  ")&&!MealPlanRules.validName("Eggs\nToast"));
        ok(!MealPlanRules.validName("a".repeat(MealPlanRules.NAME_LIMIT+1)));
        ok(MealPlanRules.validMinute(0)&&MealPlanRules.validMinute(1439)&&!MealPlanRules.validMinute(1440));
        System.out.println("Meal plan validation, logging dates, and duplicate guard passed");
    }
}
