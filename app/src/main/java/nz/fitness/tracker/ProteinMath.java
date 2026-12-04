package nz.fitness.tracker;

import java.time.LocalDate;

final class ProteinMath {
    static boolean canLog(LocalDate day,LocalDate today) { return !day.isAfter(today); }

    // Corrections retain the original time. A backfill has a date but no claimed consumption time.
    static long loggedAt(boolean editing,long original,LocalDate day,LocalDate today,long now) {
        if(editing)return original;
        return day.equals(today)?now:0L;
    }

    static double grams(String s,boolean target) {
        double g=Double.parseDouble(s.trim().replace(',','.'));
        if(!Double.isFinite(g)||g<0||g>1000||(target&&g==0))throw new IllegalArgumentException();
        return Math.round(g*10)/10.0;
    }
    static float progress(double logged,double goal) {
        return goal<=0?0f:(float)Math.max(0,Math.min(1,logged/goal));
    }
}
