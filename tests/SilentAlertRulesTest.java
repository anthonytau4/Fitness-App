package nz.fitness.tracker;

final class SilentAlertRulesTest {
    private static void ok(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args) {
        ok(SilentAlertRules.canPlay(true,true,true,true,true,true,10,-1));
        for(int deny=0;deny<6;deny++){
            boolean[] b={true,true,true,true,true,true};
            b[deny]=false;
            ok(!SilentAlertRules.canPlay(b[0],b[1],b[2],b[3],b[4],b[5],2000,-1));
        }
        ok(!SilentAlertRules.canPlay(true,true,true,true,true,true,1999,1000));
        ok(SilentAlertRules.canPlay(true,true,true,true,true,true,2000,1000));
        System.out.println("Silent chime opt-in, ringer, DND, channel, volume, calls and cooldown checks passed");
    }
}
