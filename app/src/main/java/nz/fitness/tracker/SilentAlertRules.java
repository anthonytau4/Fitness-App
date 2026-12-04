package nz.fitness.tracker;

final class SilentAlertRules {
    static final long PAUSE_MS=1_000;
    static boolean canPlay(boolean enabled,boolean silent,boolean interruptionsAllowed,
            boolean channelAudible,boolean mediaAudible,boolean audioIdle,long now,long previous) {
        return enabled&&silent&&interruptionsAllowed&&channelAudible&&mediaAudible&&audioIdle
                &&(previous<0||now-previous>=PAUSE_MS);
    }
}
