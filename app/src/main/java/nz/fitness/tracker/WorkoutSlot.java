package nz.fitness.tracker;

import java.time.*;
import java.time.temporal.ChronoUnit;

final class WorkoutSlot {
    static final String[] TYPES = {"Arms","Legs","Chest","Balanced","Run","Walk","Dancing"};
    static final int[] DURATIONS = {45,45,45,45,30,30,60};
    final String id, title, notes;
    final LocalDate date;
    final int minute, duration;
    final boolean weekly, alert;
    WorkoutSlot(String id, String title, LocalDate date, int minute, int duration,
                boolean weekly, boolean alert, String notes) {
        if (minute < 0 || minute >= 1440 || duration < 5 || duration > 720 || minute + duration > 1440)
            throw new IllegalArgumentException("Workouts need 5–720 minutes and must finish on the selected day.");
        this.id=id; this.title=title; this.date=date; this.minute=minute; this.duration=duration;
        this.weekly=weekly; this.alert=alert; this.notes=notes;
    }
    boolean occursOn(LocalDate day) {
        long days=ChronoUnit.DAYS.between(date,day);
        return days==0 || weekly && days>0 && days%7==0;
    }
    LocalDate nextDate(LocalDate from) {
        if (!from.isAfter(date)) return date;
        if (!weekly) return null;
        long days=ChronoUnit.DAYS.between(date,from);
        return date.plusWeeks((days+6)/7);
    }
    ZonedDateTime startOn(LocalDate occurrence, ZoneId zone) {
        return occurrence.atStartOfDay().plusMinutes(minute).atZone(zone);
    }
    boolean overlaps(WorkoutSlot other) {
        if (id.equals(other.id) || minute >= other.minute + other.duration ||
                other.minute >= minute + duration) return false;
        if (weekly && other.weekly) return date.getDayOfWeek() == other.date.getDayOfWeek();
        return weekly ? occursOn(other.date) : other.occursOn(date);
    }
    static int quarter(double minute) {
        return (int)Math.max(0, Math.min(1425, Math.floor(minute / 15) * 15));
    }
    static String danceFeedback(int count,int target) {
        if (target <= 0) return "No personal target set. Your dance count is recorded.";
        if (count == target) return "You met your personal target of " + target + ".";
        if (count > target) return "You danced " + (count-target) + " more than your personal target of " + target + ".";
        return (target-count) + " short of your personal target of " + target + ".";
    }
    static int category(String title) {
        String s=title.toLowerCase(java.util.Locale.ROOT);
        if(s.contains("danc"))return 6;
        if(s.contains("run"))return 4;
        if(s.contains("walk")||s.contains("cardio"))return 5;
        if(s.contains("chest"))return 2;
        if(s.contains("leg"))return 1;
        if(s.contains("arm")||s.contains("shoulder"))return 0;
        return 3;
    }
}
