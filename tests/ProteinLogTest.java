package nz.fitness.tracker;

import java.time.LocalDate;

final class ProteinLogTest {
    private static void ok(boolean b) { if(!b) throw new AssertionError(); }
    public static void main(String[] args) {
        LocalDate today = LocalDate.of(2026,12,4), yesterday = today.minusDays(1);
        ok(ProteinMath.canLog(today,today));
        ok(ProteinMath.canLog(yesterday,today));
        ok(!ProteinMath.canLog(today.plusDays(1),today));
        ok(ProteinMath.loggedAt(false,0,today,today,200)==200);
        ok(ProteinMath.loggedAt(false,0,yesterday,today,200)==0);
        ok(ProteinMath.loggedAt(true,100,yesterday,today,200)==100);
        ok(ProteinMath.loggedAt(true,0,yesterday,today,200)==0);
        ok(ProteinMath.grams("24,5",false)==24.5);
        ok(ShakeMath.protein("20","1.5")==30);
        System.out.println("Protein log dates, correction timestamps and gram conversions passed");
    }
}
