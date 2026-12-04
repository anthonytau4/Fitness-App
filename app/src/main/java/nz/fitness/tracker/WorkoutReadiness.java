package nz.fitness.tracker;

/** The user's fatigue and comfort guide optional changes, never nutrition or an elapsed timer. */
final class WorkoutReadiness {
    static final int PLANNED = 0, LIGHT = 1, GENTLE = 2;
    static int suggest(int exhaustion, boolean uncomfortable) {
        if (exhaustion >= 8 || uncomfortable) return GENTLE;
        return exhaustion >= 5 ? LIGHT : PLANNED;
    }
    static int sets(int mode) { return mode == LIGHT ? 1 : 2; }
    static int reps(int planned, int mode) {
        return mode == LIGHT ? Math.max(1, planned - 2) : planned;
    }
    static int minutes(int mode) { return mode == PLANNED ? 10 : 5; }
    static int restSeconds(int mode) { return mode == LIGHT ? 120 : 90; }
}
