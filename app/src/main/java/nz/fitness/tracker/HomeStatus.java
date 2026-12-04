package nz.fitness.tracker;

import java.util.Locale;

final class HomeStatus {
    static final int[] ORDER = {FitnessRoutes.STRENGTH,FitnessRoutes.STAMINA,FitnessRoutes.FOCUS,FitnessRoutes.HEALTH,FitnessRoutes.FOOD_PROGRAM};
    static final int READY=0, UPCOMING=1, ACTIVE=2, SAVED=3;
    private HomeStatus() {}
    static int lane(String routine) {
        String s=routine==null?"":routine.trim().toLowerCase(Locale.ROOT);
        if(s.isEmpty()||s.contains("rest")||s.contains("recovery"))return -1;
        if(s.contains("focus")||s.contains("meditat"))return FitnessRoutes.FOCUS;
        if(s.contains("run")||s.contains("walk")||s.contains("cardio")||s.contains("danc")||s.contains("mobility"))
            return FitnessRoutes.STAMINA;
        return FitnessRoutes.STRENGTH;
    }
    static int savedLane(String kind) {
        if(kind==null)return -1;
        return switch(kind){
            case "Strength" -> FitnessRoutes.STRENGTH;
            case "Cardio", "Line dancing", "Mobility" -> FitnessRoutes.STAMINA;
            case "Focus" -> FitnessRoutes.FOCUS;
            default -> -1;
        };
    }
    static int state(boolean active, boolean savedToday, boolean upcoming) {
        return active?ACTIVE:savedToday?SAVED:upcoming?UPCOMING:READY;
    }
    static String settings(int id) {
        return switch(id){
            case FitnessRoutes.HEALTH -> "Sleep duration and how rested you feel · Step tracking and goals · Water and workout targets.";
            case FitnessRoutes.STAMINA -> "Walk or run by time or steps · Optional GPS pace · Dance counts, walking levels and stamina.";
            case FitnessRoutes.STRENGTH -> "Choose a routine or machine · Set working weights · Adjust effort and rest before training.";
            case FitnessRoutes.FOCUS -> "Choose 2, 5 or 10 minutes · Pause or reset the quiet timer · Save sessions if you want.";
            case FitnessRoutes.FOOD_PROGRAM -> "Plan meals and times · Log calories or protein when known · Track water and shakes in Food.";
            default -> "";
        };
    }
    static int fourTier(int sessions) { return Math.min(4,1+Math.max(0,sessions)/4); }
}
