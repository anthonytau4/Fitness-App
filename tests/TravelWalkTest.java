package nz.fitness.tracker;

public final class TravelWalkTest {
    private static void same(Object v,Object e){if(!e.equals(v))throw new AssertionError(v+" != "+e);}
    public static void main(String[] args){
        TravelMode car=new TravelMode();
        car.speed(1000,13f,6,1);
        car.speed(7000,13f,6,1);
        same(car.state(7000),TravelMode.UNKNOWN);
        car.speed(14000,13f,6,1);
        same(car.state(14000),TravelMode.FAST_TRAVEL);
        car.speed(20000,0f,6,1);
        same(car.state(20000),TravelMode.FAST_TRAVEL);
        for(long t=24000;t<=36000;t+=1000){car.steps(t,2);if(t%6000==0)car.speed(t,1.2f,6,1);}
        same(car.state(36000),TravelMode.ON_FOOT);
        car.speed(42000,18f,75,1);same(car.state(42000),TravelMode.ON_FOOT);
        same(car.state(96000),TravelMode.UNKNOWN);

        TravelMode quickRunner=new TravelMode();
        for(long t=1000;t<=36000;t+=500){
            quickRunner.steps(t,1);
            if(t%6000==0)quickRunner.speed(t,7.1f,8,1.1f);
        }
        same(quickRunner.state(36000)==TravelMode.FAST_TRAVEL,false);
        TravelMode oldFix=new TravelMode();
        for(long t=1000;t<=19000;t+=6000)oldFix.speed(t,12f,8,1.5f);
        same(oldFix.state(19000),TravelMode.FAST_TRAVEL);
        same(oldFix.state(75000),TravelMode.UNKNOWN);

        UnloggedWalk longWalk=new UnloggedWalk();
        for(long t=1000;t<=421000;t+=1000)longWalk.add(t,1,false);
        same(longWalk.finish(450000)==null,true);
        UnloggedWalk.Bout bout=longWalk.finish(491000);
        same(bout.steps,421);same(bout.minutes,7);same(bout.estimated,false);
        same(longWalk.finish(500000)==null,true);
        for(long t=1000;t<=421000;t+=1000)longWalk.add(t,1,true);
        same(longWalk.finish(491000)==null,true);
        for(long t=1000;t<=421000;t+=1000)longWalk.add(t,2,true);
        same(longWalk.finish(491000).estimated,true);
        System.out.println("Vehicle hysteresis, fast foot cadence, stale GPS, and unlogged walking thresholds passed.");
    }
}
