package nz.fitness.tracker;

final class SparkleGoals {
    private String day = "";
    private int prior;
    private int goal;
    static boolean crossed(int before, int now, int target) {
        return target > 0 && before < target && now >= target;
    }
    void baseline(String date, int count, int target) {
        day = date; prior = count; goal = target;
    }
    boolean steps(String date, int count, int target) {
        // A live midnight rollover starts the new day at zero; opening the app instead rebases.
        boolean result = crossed(day.equals(date) ? prior : 0, count, target)
                && (!day.equals(date) || goal == target);
        baseline(date, count, target);
        return result;
    }
}
