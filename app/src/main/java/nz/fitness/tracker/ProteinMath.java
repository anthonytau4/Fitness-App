package nz.fitness.tracker;

final class ProteinMath {
    static double grams(String s,boolean target) {
        double g=Double.parseDouble(s.trim().replace(',','.'));
        if(!Double.isFinite(g)||g<0||g>1000||(target&&g==0))throw new IllegalArgumentException();
        return Math.round(g*10)/10.0;
    }
    static float progress(double logged,double goal) {
        return goal<=0?0f:(float)Math.max(0,Math.min(1,logged/goal));
    }
}
