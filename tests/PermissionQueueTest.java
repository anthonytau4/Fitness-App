package nz.fitness.tracker;

public final class PermissionQueueTest {
    static void same(int value,int expected){
        if(value!=expected)throw new AssertionError(value+" != "+expected);
    }
    public static void main(String[] args){
        int all=PermissionQueue.missing(35,false,false,false,false);
        same(all,15);
        same(PermissionQueue.missing(35,true,true,true,true),0);
        same(PermissionQueue.missing(26,false,false,false,false),1<<PermissionQueue.LOCATION);
        same(PermissionQueue.missing(29,false,false,false,false),(1<<PermissionQueue.ACTIVITY)|(1<<PermissionQueue.LOCATION));
        same(PermissionQueue.missing(31,false,true,true,false),1<<PermissionQueue.EXACT);
        same(PermissionQueue.next(0,all),PermissionQueue.NOTIFICATIONS);
        same(PermissionQueue.next(1,all),PermissionQueue.ACTIVITY); // previous permission declined
        same(PermissionQueue.next(2,all),PermissionQueue.LOCATION);
        same(PermissionQueue.next(3,all),PermissionQueue.EXACT); // approximate allowed, no repeat
        same(PermissionQueue.next(4,all),-1);
        same(PermissionQueue.next(0,PermissionQueue.missing(35,true,false,true,false)),PermissionQueue.ACTIVITY);
        same(PermissionQueue.next(2,PermissionQueue.missing(35,true,false,true,false)),PermissionQueue.EXACT);
        same(PermissionQueue.next(0,0),-1);
        System.out.println("Permission setup order, older Android support, and skipping passed.");
    }
}
