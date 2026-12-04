package nz.fitness.tracker;

final class TrackingUpdateRules {
    static boolean wantsTracking(Boolean saved,boolean legacyActive) {
        return saved==null?legacyActive:saved;
    }
    static boolean needsResume(boolean wants,boolean pending,long seen,long current,boolean oldTrackerActive) {
        return wants&&(pending||(current>0&&(seen>0?seen!=current:oldTrackerActive)));
    }
}
