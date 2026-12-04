package nz.fitness.tracker;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;

/** A local, deterministic rolling planner. It never edits appointments entered by the user. */
final class SmartWeek {
    static final int BALANCED=0, STRENGTH=1, MOVEMENT=2;
    static final String PREFIX="smart:";
    static final int DEFAULT_DAYS=(1<<0)|(1<<2)|(1<<4);
    static boolean automatic(WorkoutSlot slot){return slot.id.startsWith(PREFIX);}
    static final class Session {
        final LocalDate day;
        final int category;
        Session(LocalDate day,int category){this.day=day;this.category=category;}
    }
    static List<WorkoutSlot> plan(LocalDateTime now, ZoneId zone, int mask,int goal,int minute,int length,int focus,
            boolean dance,int runLimit,int runMinutes,int walkMinutes,boolean alert,boolean tired,List<WorkoutSlot> fixed,List<Session> history,
            Set<LocalDate> skipped) {
        Map<LocalDate,List<Integer>> booked=new TreeMap<>();
        for(Session s:history)if(!s.day.isAfter(now.toLocalDate()))
            booked.computeIfAbsent(s.day,k->new ArrayList<>()).add(s.category);
        LocalDate base=now.toLocalDate().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        for(LocalDate d=base.minusDays(1);d.isBefore(base.plusWeeks(4).plusDays(1));d=d.plusDays(1)){
            for(WorkoutSlot slot:fixed)if(slot.occursOn(d))
                booked.computeIfAbsent(d,k->new ArrayList<>()).add(WorkoutSlot.category(slot.title));
        }
        List<WorkoutSlot> planned=new ArrayList<>();
        for(int week=0;week<4;week++){
            LocalDate monday=base.plusWeeks(week), sunday=monday.plusDays(6);
            TreeSet<LocalDate> occupied=new TreeSet<>(booked.keySet());
            List<LocalDate> open=new ArrayList<>(), picks=new ArrayList<>();
            int count=0;
            for(int i=0;i<7;i++){
                LocalDate d=monday.plusDays(i);
                if(occupied.contains(d)){count++;continue;}
                LocalDateTime at=d.atStartOfDay().plusMinutes(minute);
                if((mask&(1<<i))!=0 && !skipped.contains(d) && at.isAfter(now) &&
                   !zone.getRules().getValidOffsets(at).isEmpty())open.add(d);
            }
            while(count<goal&&!open.isEmpty()){
                LocalDate best=null;int bestScore=Integer.MIN_VALUE;
                for(LocalDate d:open){
                    int distance=5;
                    for(LocalDate busy:occupied){
                        long delta=Math.abs(d.toEpochDay()-busy.toEpochDay());
                        if(delta<distance)distance=(int)delta;
                    }
                    // Space sessions out; stable preference for the earlier day when tied.
                    int score=distance*10-d.getDayOfWeek().getValue();
                    if(score>bestScore){bestScore=score;best=d;}
                }
                picks.add(best);occupied.add(best);open.remove(best);count++;
            }
            Collections.sort(picks);
            boolean danceBooked=false;
            for(LocalDate d=monday;!d.isAfter(sunday);d=d.plusDays(1)){
                if(booked.getOrDefault(d,Collections.emptyList()).contains(6)){danceBooked=true;break;}
            }
            int runsBooked=0;
            for(LocalDate d=monday;!d.isAfter(sunday);d=d.plusDays(1))
                if(booked.getOrDefault(d,Collections.emptyList()).contains(4))runsBooked++;
            LocalDate danceDay=dance&&!danceBooked&&!picks.isEmpty()?picks.get(picks.size()-1):null;
            for(LocalDate day:picks){
                boolean easy=tired&&!day.isAfter(now.toLocalDate().plusDays(1));
                boolean nextToStrength=hasStrength(booked,day.minusDays(1))||hasStrength(booked,day.plusDays(1));
                int[] counts=recentCounts(booked,day);
                int cat;String reason;
                if(easy){
                    cat=5;reason="An easier option after your recent high exhaustion check-in.";
                }else if(day.equals(danceDay)){
                    cat=6;reason="You asked to include dancing, and no dance is booked this week.";
                }else if(!nextToStrength&&focus!=MOVEMENT&&(focus==STRENGTH||counts[0]+counts[1]+counts[2]+counts[3]<=2*(counts[4]+counts[5]+counts[6]))){
                    cat=3;
                    for(int i=0;i<3;i++)if(counts[i]<counts[cat])cat=i;
                    reason="Rotates the strength work in your recent logs and calendar.";
                }else{
                    cat=runsBooked<runLimit&&!nextToStrength&&counts[4]<counts[5]?4:5;
                    reason=nextToStrength?"Leaves space between strength sessions.":"Balances recent strength work with movement.";
                }
                if(cat==4)runsBooked++;
                int usual=cat==4?runMinutes:cat==5?walkMinutes:0;
                int minutes=usual>0?Math.min(length,Math.max(5,usual)):length;
                if(easy)minutes=Math.min(20,minutes);
                booked.computeIfAbsent(day,k->new ArrayList<>()).add(cat);
                planned.add(new WorkoutSlot(PREFIX+day,WorkoutSlot.TYPES[cat],day,minute,minutes,false,alert,
                    "Smart Plan: "+reason+" This is a calendar block, not a training requirement."));
            }
        }
        return planned;
    }
    private static boolean hasStrength(Map<LocalDate,List<Integer>> booked,LocalDate day){
        for(int k:booked.getOrDefault(day,Collections.emptyList()))if(k>=0&&k<4)return true;
        return false;
    }
    private static int[] recentCounts(Map<LocalDate,List<Integer>> booked,LocalDate before){
        int[] counts=new int[7];
        for(LocalDate d=before.minusDays(21);d.isBefore(before);d=d.plusDays(1)){
            // A calendar block and its matching saved workout count as one activity for the day.
            for(int k:new HashSet<>(booked.getOrDefault(d,Collections.emptyList())))if(k>=0&&k<counts.length)counts[k]++;
        }
        return counts;
    }
}
