package nz.fitness.tracker;

import java.time.*;

public final class WorkoutSlotTest {
    static void same(Object value,Object expected) {
        if(!expected.equals(value))throw new AssertionError(value+" != "+expected);
    }
    static WorkoutSlot slot(String id,String title,LocalDate day,int time,int duration,boolean weekly) {
        return new WorkoutSlot(id,title,day,time,duration,weekly,true,"");
    }
    public static void main(String[] args) {
        LocalDate fri=LocalDate.of(2026,12,4);
        WorkoutSlot dance=slot("a","Dancing",fri,18*60+30,90,true);
        same(dance.occursOn(fri),true);
        same(dance.occursOn(fri.plusWeeks(1)),true);
        same(dance.occursOn(fri.minusWeeks(1)),false);
        same(dance.nextDate(fri.plusDays(1)),fri.plusWeeks(1));
        same(dance.nextDate(fri.plusWeeks(100)),fri.plusWeeks(100));
        same(dance.overlaps(slot("b","Arms",fri.plusWeeks(2),19*60,30,false)),true);
        same(dance.overlaps(slot("b","Legs",fri.plusWeeks(2),20*60,30,false)),false);
        same(dance.overlaps(slot("b","Run",fri.plusDays(1),19*60,30,true)),false);
        same(dance.overlaps(slot("a","Dancing",fri,19*60,30,true)),false);
        same(dance.startOn(fri,ZoneId.of("Pacific/Auckland")).toInstant(),Instant.parse("2026-12-04T05:30:00Z"));
        LocalDate dst=LocalDate.of(2026,9,25);
        WorkoutSlot week=slot("x","Walk",dst,18*60,30,true);
        same(week.startOn(dst,ZoneId.of("Pacific/Auckland")).toInstant(),Instant.parse("2026-09-25T06:00:00Z"));
        same(week.startOn(dst.plusWeeks(1),ZoneId.of("Pacific/Auckland")).toInstant(),Instant.parse("2026-10-02T05:00:00Z"));
        same(WorkoutSlot.quarter(390.9),390);
        same(WorkoutSlot.quarter(1439),1425);
        same(WorkoutSlot.category("Line dancing"),6);
        same(WorkoutSlot.category("Run"),4);
        same(WorkoutSlot.category("Balanced"),3);
        same(WorkoutSlot.danceFeedback(6,8),"2 short of your personal target of 8.");
        same(WorkoutSlot.danceFeedback(8,8),"You met your personal target of 8.");
        same(WorkoutSlot.danceFeedback(2,0),"No personal target set. Your dance count is recorded.");
        try{slot("z","Chest",fri,1430,30,false);throw new AssertionError("crosses midnight");}
        catch(IllegalArgumentException expected){}
        System.out.println("Calendar blocks, weekly recurrence, DST, and dance target tests passed.");
    }
}
