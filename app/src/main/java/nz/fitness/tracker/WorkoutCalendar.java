package nz.fitness.tracker;

import android.content.Context;
import android.content.SharedPreferences;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import org.json.*;

final class WorkoutCalendar {
    private static final String KEY = "fitness_calendar_v1";
    static void migrate(Context c) {
        SharedPreferences p=Store.p(c);
        if(p.contains(KEY))return;
        List<WorkoutSlot> entries=new ArrayList<>();
        LocalDate monday=LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        for(int i=0;i<7;i++){
            if(!p.getBoolean("onboarded",false)&&!p.contains("plan"+i))continue;
            String title=Store.plan(c,i).trim();
            if(title.isEmpty()||title.equalsIgnoreCase("Rest")||title.equalsIgnoreCase("Rest day"))continue;
            int when=Math.max(0,Math.min(1435,p.getInt("hour"+i,18)*60+p.getInt("minute"+i,0)));
            entries.add(new WorkoutSlot("legacy-"+i,title,monday.plusDays(i),when,
                Math.min(1440-when,WorkoutSlot.DURATIONS[WorkoutSlot.category(title)]),true,
                p.getBoolean("enabled"+i,true),""));
        }
        save(c,entries);
    }
    static List<WorkoutSlot> all(Context c){
        migrate(c);
        List<WorkoutSlot> out=new ArrayList<>();
        try{
            JSONArray rows=new JSONArray(Store.p(c).getString(KEY,"[]"));
            for(int i=0;i<rows.length();i++){
                JSONObject x=rows.optJSONObject(i);
                if(x==null)continue;
                try{
                    out.add(new WorkoutSlot(x.getString("id"),x.getString("title"),LocalDate.parse(x.getString("date")),
                         x.getInt("minute"),x.getInt("duration"),x.optBoolean("weekly"),x.optBoolean("alert"),x.optString("notes")));
                }catch(JSONException|IllegalArgumentException|DateTimeException ignored){}
            }
        }catch(JSONException ignored){}
        return out;
    }
    static void save(Context c,List<WorkoutSlot> rows){
        JSONArray result=new JSONArray();
        try{
            for(WorkoutSlot row:rows)result.put(new JSONObject().put("id",row.id).put("title",row.title)
                .put("date",row.date.toString()).put("minute",row.minute).put("duration",row.duration)
                .put("weekly",row.weekly).put("alert",row.alert).put("notes",row.notes));
        }catch(JSONException e){throw new IllegalStateException(e);}
        Store.p(c).edit().putString(KEY,result.toString()).apply();
    }
    static List<WorkoutSlot> day(List<WorkoutSlot> rows,LocalDate date){
        List<WorkoutSlot> out=new ArrayList<>();
        for(WorkoutSlot row:rows)if(row.occursOn(date))out.add(row);
        out.sort(Comparator.comparingInt(x->x.minute));
        return out;
    }
    static WorkoutSlot today(Context c){
        ZonedDateTime now=ZonedDateTime.now();
        List<WorkoutSlot> day=day(all(c),now.toLocalDate());
        int minute=now.getHour()*60+now.getMinute();
        for(WorkoutSlot item:day)if(item.minute+item.duration>minute)return item;
        return null;
    }
    static final class Occurrence{
        final WorkoutSlot item;final LocalDate day;final long when;
        Occurrence(WorkoutSlot item,LocalDate day,ZoneId zone){
            this.item=item;this.day=day;when=item.startOn(day,zone).toInstant().toEpochMilli();
        }
    }
    static Occurrence next(Context c,ZonedDateTime from,boolean alertsOnly){
        return next(c,from,alertsOnly,WorkoutAlert.START);
    }
    static Occurrence next(Context c,ZonedDateTime from,boolean alertsOnly,WorkoutAlert phase){
        Occurrence best=null;
        long since=from.toInstant().toEpochMilli();
        for(WorkoutSlot item:all(c)){
            if(alertsOnly&&!item.alert)continue;
            LocalDate date=item.nextDate(from.toLocalDate());
            if(date==null)continue;
            Occurrence o=new Occurrence(item,date,from.getZone());
            long sent=alertsOnly?Store.p(c).getLong(phase.delivered+item.id,0):0;
            if(o.when<since||o.when<=sent){
                if(!item.weekly)continue;
                o=new Occurrence(item,date.plusWeeks(1),from.getZone());
            }
            if(o.when<=sent)continue;
            if(best==null||o.when<best.when)best=o;
        }
        return best;
    }
}
