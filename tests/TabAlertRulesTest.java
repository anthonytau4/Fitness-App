package nz.fitness.tracker;

final class TabAlertRulesTest {
    static void ok(boolean b) { if (!b) throw new AssertionError(); }
    public static void main(String[] args) {
        for (int id : new int[]{11, 811, 960, 964, 970}) ok(TabAlertRules.tabForNotice(id) == TabAlertRules.FITNESS);
        for (int id : new int[]{932, 937}) ok(TabAlertRules.tabForNotice(id) == TabAlertRules.SCHEDULE);
        for (int id : new int[]{961, 962, 977}) ok(TabAlertRules.tabForNotice(id) == TabAlertRules.FOOD);
        for (int id : new int[]{919, 938, 963}) ok(TabAlertRules.tabForNotice(id) == TabAlertRules.SETTINGS);
        ok(TabAlertRules.tab(TabAlertRules.HISTORY));
        ok(!TabAlertRules.tab(5) && TabAlertRules.tabForNotice(10) == -1);
        long now = 1700000000000L, ttl = TabAlertRules.lifetime(970);
        ok(TabAlertRules.visible(now, now, ttl));
        ok(TabAlertRules.visible(now, now - ttl + 1, ttl));
        ok(!TabAlertRules.visible(now, now - ttl, ttl));
        ok(!TabAlertRules.visible(now, 0, ttl));
        ok(!TabAlertRules.visible(now, now + 1, ttl));
        System.out.println("Tab alert destinations and expiration passed");
    }
}
