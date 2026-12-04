package nz.fitness.tracker;
final class DailyScoreTest {
    static void eq(int expected,int actual){if(expected!=actual)throw new AssertionError(expected+" != "+actual);}
    public static void main(String[] args){
        eq(0,DailyScore.calculate(0,5000,0,20,0,0));
        eq(75,DailyScore.calculate(2500,5000,20,20,0,0));
        eq(67,DailyScore.calculate(5000,5000,20,20,0,2000));
        eq(100,DailyScore.calculate(15000,5000,50,20,2500,2000));
        eq(0,DailyScore.calculate(-1,5000,-1,20,500,0));
        eq(50,DailyScore.percent(2500,5000));
        System.out.println("Daily score weighting, caps, and optional goals passed");
    }
}
