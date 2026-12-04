package nz.fitness.tracker;
final class TrackingUpdateRulesTest {
    static void ok(boolean pass){if(!pass)throw new AssertionError();}
    public static void main(String[] args){
        ok(TrackingUpdateRules.wantsTracking(null,true));
        ok(!TrackingUpdateRules.wantsTracking(null,false));
        ok(!TrackingUpdateRules.wantsTracking(false,true));
        ok(TrackingUpdateRules.wantsTracking(true,false));
        ok(TrackingUpdateRules.needsResume(true,false,100,200,false));
        ok(TrackingUpdateRules.needsResume(true,false,0,200,true));
        ok(!TrackingUpdateRules.needsResume(false,true,100,200,true));
        ok(TrackingUpdateRules.needsResume(true,true,200,200,false));
        ok(!TrackingUpdateRules.needsResume(true,false,200,200,true));
        ok(!TrackingUpdateRules.needsResume(true,false,200,0,true));
        System.out.println("Tracking update migration, stopped state, retry and ordinary launch passed");
    }
}
