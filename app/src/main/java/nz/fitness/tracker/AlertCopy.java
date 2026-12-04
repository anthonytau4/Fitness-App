package nz.fitness.tracker;

import java.util.Locale;

/** Original Fitness briefing copy inspired by short in-game workout-window alerts. */
final class AlertCopy {
    static final int VIOLET=0xffc6a3e9, MINT=0xffa9e8d3, PINK=0xffefb3c6, PEACH=0xffedc28f;
    final String tag,title,body;
    final int color;
    AlertCopy(String tag,String title,String body,int color){this.tag=tag;this.title=title;this.body=body;this.color=color;}
    static AlertCopy advance(String workout,String clock,long minutes,boolean test){
        String name=name(workout);
        return new AlertCopy(test?"FITNESS · TEST":"FITNESS · ON DECK",test?"Test · "+lane(name):lane(name),
            name+" at "+clock+" · Window opens in "+Math.max(1,minutes)+" min.",color(name));
    }
    static AlertCopy start(String workout,boolean test){
        String name=name(workout);
        return new AlertCopy(test?"FITNESS · TEST":"FITNESS · WINDOW LIVE",test?"Test · "+lane(name):lane(name),
            name+" is on the schedule. Tap to gear up.",color(name));
    }
    static AlertCopy rest(String next){
        String name=next==null?"":next.trim();
        return new AlertCopy("FITNESS · STRENGTH","Rest timer cleared",
            name.isEmpty()?"Next set is ready when you are.":name+" is up next.",PINK);
    }
    static AlertCopy steps(int steps,int goal,Locale locale){
        return new AlertCopy("FITNESS · CARDIO","Step goal cleared",
            String.format(locale,"%,d steps logged · Goal %,d.",steps,goal),MINT);
    }
    static AlertCopy checkIn(int type){
        switch(type){
            case 0: return new AlertCopy("FITNESS · MOVEMENT","Movement check",
                    "Phone motion has been quiet. Stretch or take a short walk if you’ve been sitting.",MINT);
            case 1: return new AlertCopy("FITNESS · NUTRITION","Meal check",
                    "Your meal reminder is up. Take a minute to check in.",PEACH);
            case 2: return new AlertCopy("FITNESS · HYDRATION","Water break",
                    "Your water reminder is up. Grab a drink if you’d like.",MINT);
            case 3: return new AlertCopy("FITNESS · NUTRITION","Shake timer cleared",
                    "Check how you feel before picking your next workout.",VIOLET);
            default:return new AlertCopy("FITNESS · TEST","Check-in ready",
                    "Preview only · Your check-in channel is active.",VIOLET);
        }
    }
    private static String name(String title){return title==null||title.trim().isEmpty()?"Balanced":title.trim();}
    private static String lane(String name){
        String s=name.toLowerCase(Locale.ROOT);
        if(s.contains("focus"))return "Focus Session";
        if(s.contains("mobility")||s.contains("recovery"))return "Mobility Session";
        int k=WorkoutSlot.category(name);
        if(k==6)return "Dance Workout";
        if(k==4||k==5)return "Cardio Workout";
        return "Strength Workout";
    }
    private static int color(String name){
        String lane=lane(name);
        return lane.equals("Strength Workout")?PINK:lane.equals("Cardio Workout")?MINT:VIOLET;
    }
}
