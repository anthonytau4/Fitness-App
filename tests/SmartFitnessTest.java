package nz.fitness.tracker;

import java.time.*;
import java.util.*;

public final class SmartFitnessTest {
    static void same(Object value,Object expected){
        if(!expected.equals(value))throw new AssertionError(value+" != "+expected);
    }
    public static void main(String[] args){
        ZoneId nz=ZoneId.of("Pacific/Auckland");
        LocalDate mon=LocalDate.of(2026,12,7);
        WorkoutSlot reserved=new WorkoutSlot("manual","Dancing",mon.plusDays(4),19*60,45,true,true,"My class");
        Set<LocalDate> skip=Collections.singleton(mon.plusDays(2));
        List<WorkoutSlot> plan=SmartWeek.plan(mon.atTime(10,0),nz,SmartWeek.DEFAULT_DAYS,3,18*60,30,
            SmartWeek.BALANCED,true,0,0,0,true,false,Collections.singletonList(reserved),Collections.emptyList(),skip);
        same(plan.get(0).date,mon);
        same(plan.get(0).title,"Balanced");
        same(plan.size(),7);
        for(WorkoutSlot w:plan){
            same(SmartWeek.automatic(w),true);
            same(w.alert,true);
            same(w.date.equals(mon.plusDays(2)),false);
            same(reserved.occursOn(w.date),false);
        }
        List<WorkoutSlot> light=SmartWeek.plan(mon.atTime(10,0),nz,SmartWeek.DEFAULT_DAYS,2,18*60,30,
           SmartWeek.STRENGTH,false,1,12,17,false,true,Collections.emptyList(),Collections.emptyList(),Collections.emptySet());
        same(light.get(0).title,"Walk");same(light.get(0).duration,17);
        same(light.get(0).alert,false);
        same(CardioMath.goalProgress(600,450,500,true),0.9f);
        same(CardioMath.goalProgress(300,0,5,false),1f);
        same(CardioMath.cadence(150,90),100.0);
        same(CardioMath.kmh(2.5),9.0);
        same(CardioMath.validSpeed(Float.POSITIVE_INFINITY),false);
        same(CardioMath.validSpeed(25),false);
        same(CardioMath.durationGoal(10,false,false),10);
        same(CardioMath.durationGoal(10,false,true),11);
        same(CardioMath.stepGoal(1000,true,false),500);
        same(ProteinMath.grams("12,5",false),12.5);
        same(ProteinMath.progress(25,100),0.25f);
        same(ProteinMath.progress(110,100),1f);
        System.out.println("Smart Plan spacing, date skips, manual reservations, cardio goals, speed and protein tests passed.");
    }
}
