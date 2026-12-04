package nz.fitness.tracker;

/** Small, Android-free helpers for the one-pass onboarding flow. */
final class PermissionQueue {
    static final int NOTIFICATIONS=0, ACTIVITY=1, LOCATION=2, EXACT=3, COUNT=4;
    static int missing(int sdk,boolean notifications,boolean activity,boolean precise,boolean exact) {
        int mask=0;
        if(sdk>=33&&!notifications)mask|=1<<NOTIFICATIONS;
        if(sdk>=29&&!activity)mask|=1<<ACTIVITY;
        if(!precise)mask|=1<<LOCATION;
        if(sdk>=31&&!exact)mask|=1<<EXACT;
        return mask;
    }
    static int next(int cursor,int available) {
        for(int i=Math.max(0,cursor);i<COUNT;i++)if((available&(1<<i))!=0)return i;
        return -1;
    }
}
