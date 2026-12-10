package nz.fitness.tracker;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

final class SleepRecoveryTest {
    static void ok(boolean b){if(!b)throw new AssertionError();}
    public static void main(String[] args){
        ok(SleepRecovery.advise(false,0,0,2)==SleepRecovery.NONE);
        ok(SleepRecovery.advise(true,510,1,0)==SleepRecovery.REST);
        ok(SleepRecovery.advise(true,470,2,0)==SleepRecovery.LIGHT);
        ok(SleepRecovery.advise(true,0,5,0)==SleepRecovery.LIGHT);
        ok(SleepRecovery.advise(true,350,4,1)==SleepRecovery.LIGHT);
        ok(SleepRecovery.advise(true,395,4,0)==SleepRecovery.CHECK_IN);
        ok(SleepRecovery.advise(true,460,4,0)==SleepRecovery.NONE);
        ok(SleepRecovery.advise(true,460,0,0)==SleepRecovery.CHECK_IN);
        ok(SleepRecovery.feeling(0).equals("Not rated"));
        ok(SleepRecovery.durationLabel(0).equals("No sleep"));
        ok(SleepRecovery.durationLabel(359).equals("Very short night"));
        ok(SleepRecovery.durationLabel(419).equals("Short night"));
        ok(SleepRecovery.durationLabel(420).equals("In range"));
        ok(SleepRecovery.durationLabel(540).equals("In range"));
        ok(SleepRecovery.durationLabel(541).equals("Long night"));
        ZoneId nz=ZoneId.of("Pacific/Auckland");
        LocalTime bed=LocalTime.of(23,30),wake=LocalTime.of(7,0);
        ok(SleepRecovery.timeInBed(LocalDate.of(2026,12,4),bed,wake,nz)==450);
        ok(SleepRecovery.timeInBed(LocalDate.of(2026,9,27),bed,wake,nz)==390);
        ok(SleepRecovery.timeInBed(LocalDate.of(2026,4,5),bed,wake,nz)==510);
        ok(SleepRecovery.timeInBed(LocalDate.of(2026,12,4),wake,wake,nz)==-1);
        ok(Progression.unlockedStepGoal(29)==5000 && Progression.unlockedStepGoal(30)==5100);
        ok(Progression.unlockedStepGoal(240)==5800);
        System.out.println("Sleep estimates, DST, rest guidance, and earned step targets passed");
    }
}
