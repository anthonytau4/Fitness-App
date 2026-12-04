package nz.fitness.tracker;

import java.time.LocalDate;
import java.util.List;

final class ProteinSeriesTest {
    private static void ok(boolean b) { if(!b) throw new AssertionError(); }
    public static void main(String[] args) {
        var timed=ProteinSeries.timed(100,200,List.of(new ProteinSeries.Entry(100,10),
                new ProteinSeries.Entry(150,20),new ProteinSeries.Entry(200,5),
                new ProteinSeries.Entry(99,80),new ProteinSeries.Entry(201,90),new ProteinSeries.Entry(0,40)));
        ok(timed.total==35 && timed.hasData);
        ok(timed.points.stream().anyMatch(p->p.position==.5&&p.grams==10));
        ok(timed.points.stream().anyMatch(p->p.position==.5&&p.grams==30));
        ok(!ProteinSeries.timed(100,200,List.of(new ProteinSeries.Entry(0,30))).hasData);
        var daily=ProteinSeries.daily(new double[]{10,Double.NaN,0,25});
        ok(daily.hasData && daily.total==35 && Double.isNaN(daily.points.get(1).grams));
        ok(daily.points.get(2).grams==0 && daily.points.get(3).position==1);
        ok(ProteinSeries.monthStart(LocalDate.of(2026,3,31)).equals(LocalDate.of(2026,3,1)));
        System.out.println("Protein line time boundaries, cumulative totals, day gaps and month passed");
    }
}
