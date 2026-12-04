package nz.fitness.tracker;

import java.util.Arrays;
import java.util.Locale;

public final class AlertCopyTest {
    static void same(Object value,Object expected){
        if(!expected.equals(value))throw new AssertionError(value+" != "+expected);
    }
    public static void main(String[] args){
        AlertCopy legs=AlertCopy.advance("Legs","18:00",15,false);
        same(legs.title,"Strength Workout");
        same(legs.body,"Legs at 18:00 · Window opens in 15 min.");
        same(legs.color,AlertCopy.PINK);
        AlertCopy late=AlertCopy.advance("Run","6:00 PM",4,false);
        same(late.title,"Cardio Workout");
        same(late.body,"Run at 6:00 PM · Window opens in 4 min.");
        same(late.color,AlertCopy.MINT);
        same(AlertCopy.advance("Legs","18:00",15,true).title,"Test · Strength Workout");
        same(AlertCopy.start("Dancing",false).title,"Dance Workout");
        same(AlertCopy.start("Focus",false).title,"Focus Session");
        same(AlertCopy.start("",true).body,"Balanced is on the schedule. Tap to gear up.");
        same(AlertCopy.rest("Leg press").body,"Leg press is up next.");
        same(AlertCopy.steps(5080,5000,Locale.US).body,"5,080 steps logged · Goal 5,000.");
        same(AlertCopy.checkIn(2).title,"Water break");
        same(AlertCopy.checkIn(3).title,"Shake timer cleared");
        byte[] ping=FitnessChime.workoutPing(), chime=FitnessChime.wave();
        same(ping.length<chime.length,true);
        same(Arrays.equals(ping,FitnessChime.workoutPing()),true);
        same(new String(ping,8,4,java.nio.charset.StandardCharsets.US_ASCII),"WAVE");
        System.out.println("Fitness briefing categories, times, test labels, and custom ping passed.");
    }
}
