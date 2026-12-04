package nz.fitness.tracker;

final class SoundDesignTest {
    private static void ok(boolean yes){if(!yes)throw new AssertionError();}
    public static void main(String[] args){
        ok(SoundDesign.interfaceAudible(false,true,true,true,true,true));
        ok(!SoundDesign.interfaceAudible(false,true,false,true,true,true));
        ok(SoundDesign.interfaceAudible(true,false,false,true,false,true));
        ok(!SoundDesign.interfaceAudible(false,false,true,true,true,true));
        ok(!SoundDesign.interfaceAudible(false,true,true,false,true,true));
        ok(!SoundDesign.interfaceAudible(false,true,true,true,false,true));
        ok(!SoundDesign.interfaceAudible(false,true,true,true,true,false));
        ok(SoundDesign.volume(-1)==0&&SoundDesign.volume(75)==.75f&&SoundDesign.volume(300)==1);
        ok(SoundDesign.notification("reminders",811)==SoundDesign.REST_ALERT);
        ok(SoundDesign.notification("reminders",919)==SoundDesign.WORKOUT_ALERT);
        ok(SoundDesign.notification("checkins",964)==SoundDesign.WALK_ALERT);
        ok(SoundDesign.notification("checkins",977)==SoundDesign.CHECK_IN);
        ok(SoundDesign.notification("milestones",11)==SoundDesign.ACHIEVEMENT);
        System.out.println("App routing, volume and differentiated alert cues passed");
    }
}
