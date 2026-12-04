package nz.fitness.tracker;
final class WalkNudgeMathTest {
    static void ok(boolean condition){if(!condition)throw new AssertionError();}
    public static void main(String[] args){
        WalkNudgeMath m=new WalkNudgeMath(); long s=100_000L;
        for(int i=0;i<67;i++)ok(!m.sample(s+i*600,s+i*600,1,false));
        ok(m.sample(s+40_200,s+40_200,1,false));
        m.clear();
        for(int i=0;i<30;i++)ok(!m.sample(s+i*1400,s+i*1400,1,false));
        ok(m.sample(s+42_000,s+42_000,1,false));
        m.clear();
        for(int i=0;i<99;i++)ok(!m.sample(s+i*9000,s+i*9000,1,false));
        m.clear();
        for(int i=0;i<4;i++)ok(!m.sample(s+i*10000,s+i*10000,12,true));
        ok(m.sample(s+40000,s+40000,12,true));
        m.clear();
        for(int i=0;i<=67;i++)ok(!m.sample(s+i*600,s+80_000,1,false));
        ok(m.sample(s+60_000,s+60_500,1,true));
        m.clear();
        ok(!m.sample(s,s+200000,600,true));
        ok(!m.sample(s+75000,s+75000,850,true));
        ok(!m.sample(s+80000,s+80000,850,true));
        long now=1700000000000L;
        ok(WalkNudgeMath.available(now,0,0));
        ok(!WalkNudgeMath.available(now,now-3000,0));
        ok(WalkNudgeMath.waitMillis(now,now-3000,now-1000)==WalkNudgeMath.SNOOZE-1000);
        ok(WalkNudgeMath.available(now,now-WalkNudgeMath.COOLDOWN,now-WalkNudgeMath.SNOOZE));
        ok(WalkNudgeMath.valid(now,now-3000,now-3000));
        ok(!WalkNudgeMath.valid(now,now-WalkNudgeMath.EXPIRY,now-WalkNudgeMath.EXPIRY));
        System.out.println("Walking cadence, pauses, delayed batches, cooldown and expiry passed");
    }
}
