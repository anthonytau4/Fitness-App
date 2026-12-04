package nz.fitness.tracker;

final class SoundDesign {
    static final int WORKOUT_ALERT=0, REST_ALERT=1, CHECK_IN=2, WALK_ALERT=3, ACHIEVEMENT=4;
    static int notification(String channel,int id) {
        if("reminders".equals(channel))return id==811?REST_ALERT:WORKOUT_ALERT;
        if("milestones".equals(channel))return ACHIEVEMENT;
        if("walking_nudges".equals(channel)||("checkins".equals(channel)&&id==964))return WALK_ALERT;
        return CHECK_IN;
    }
    static boolean interfaceAudible(boolean normal,boolean silent,boolean appAudio,
            boolean dndOff,boolean mediaAudible,boolean notInCall) {
        return dndOff&&notInCall&&(appAudio?mediaAudible&&(normal||silent):normal);
    }
    static float volume(int percent) {return Math.max(0,Math.min(100,percent))/100f;}
}
