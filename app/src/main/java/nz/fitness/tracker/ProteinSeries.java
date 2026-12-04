package nz.fitness.tracker;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Collections;
import java.util.TreeMap;

final class ProteinSeries {
    static final long HOUR_MS = 3_600_000L;
    static final class Entry {
        final long time;
        final double grams;
        Entry(long time,double grams){this.time=time;this.grams=grams;}
    }
    static final class Point {
        final double position, grams;
        Point(double position,double grams){this.position=position;this.grams=grams;}
    }
    static final class Series {
        final List<Point> points;
        final double total;
        final boolean hasData;
        Series(List<Point> points,double total,boolean hasData){this.points=points;this.total=total;this.hasData=hasData;}
    }

    static Series timed(long start,long end,List<Entry> entries) {
        if(end<=start)throw new IllegalArgumentException("Empty time window");
        TreeMap<Long,Double> byTime=new TreeMap<>();
        for(Entry entry:entries)if(entry.time>0&&entry.time>=start&&entry.time<=end&&valid(entry.grams))
            byTime.merge(entry.time,entry.grams,Double::sum);
        if(byTime.isEmpty())return new Series(Collections.emptyList(),0,false);
        List<Point> points=new ArrayList<>();
        double total=0;
        points.add(new Point(0,0));
        for(var entry:byTime.entrySet()){
            double x=(entry.getKey()-start)/(double)(end-start);
            points.add(new Point(x,total));
            total+=entry.getValue();
            points.add(new Point(x,total));
        }
        points.add(new Point(1,total));
        return new Series(points,total,true);
    }
    static LocalDate monthStart(LocalDate today) { return today.minusMonths(1).plusDays(1); }

    static Series daily(double[] totals) {
        List<Point> points=new ArrayList<>();
        double total=0;
        boolean hasData=false;
        for(int i=0;i<totals.length;i++){
            double value=totals[i], x=totals.length==1?.5:i/(double)(totals.length-1);
            boolean recorded=valid(value);
            points.add(new Point(x,recorded?value:Double.NaN));
            if(recorded){total+=value;hasData=true;}
        }
        return new Series(points,total,hasData);
    }
    private static boolean valid(double grams){return Double.isFinite(grams)&&grams>=0;}
}
