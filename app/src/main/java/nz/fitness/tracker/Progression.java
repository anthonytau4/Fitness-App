package nz.fitness.tracker;

final class Progression {
    static final int MAX_LEVEL = 9, XP_PER_LEVEL = 30, STARTER_STEPS = 5000;
    static int xpForDay(int steps) { return Math.min(6, Math.max(0, steps) / 250); }
    static int level(int xp) { return Math.min(MAX_LEVEL, 1 + Math.max(0, xp) / XP_PER_LEVEL); }
    static int extraSteps(int xp) { return (level(xp) - 1) * 100; }
    static int unlockedStepGoal(int xp) { return STARTER_STEPS + extraSteps(xp); }
    static int extraReps(int xp, int steadyDays) {
        if (level(xp) >= 7 && steadyDays >= 6) return 2;
        return level(xp) >= 3 && steadyDays >= 3 ? 1 : 0;
    }
    static int repTarget(int goal, int xp, int steadyDays) {
        int[] range = TrainingCoach.RANGES[TrainingCoach.goal(goal)];
        return Math.min(range[1], range[2] + extraReps(xp, steadyDays));
    }
    static int observedDays(int existing, boolean sameWeight, boolean sameDay, boolean comfortable) {
        if (!comfortable) return 0;
        if (!sameWeight) return 1;
        return Math.min(6, existing + (sameDay ? 0 : 1));
    }
    static int updatedXp(int total, int creditedToday, int todaySteps) {
        return Math.min((MAX_LEVEL - 1) * XP_PER_LEVEL,
            Math.max(0, total) + Math.max(0, xpForDay(todaySteps) - creditedToday));
    }
}
