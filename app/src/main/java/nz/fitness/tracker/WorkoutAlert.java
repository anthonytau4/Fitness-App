package nz.fitness.tracker;

enum WorkoutAlert {
    START(false,"fitness.reminder.CALENDAR",931,"calendar_sent_","reminder_at_start"),
    EARLY(true,"fitness.reminder.EARLY",936,"calendar_early_sent_","reminder_15min");

    static final long MINUTE=60_000L;
    final boolean early;
    final String action, delivered, preference;
    final int requestCode;
    WorkoutAlert(boolean early,String action,int code,String delivered,String preference){
        this.early=early;this.action=action;this.requestCode=code;this.delivered=delivered;this.preference=preference;
    }
    long due(long start){return start-(early?15*MINUTE:0);}
    long eligibleStart(long now){return now+(early?MINUTE+2_000L:-25*MINUTE+1_000L);}
    boolean shouldSend(long start,long now){
        return start>0&&now>=due(start)&&(early?start-now>=MINUTE:now-start<=25*MINUTE);
    }
    static long minutesLeft(long start,long now){return Math.max(0,(start-now+MINUTE-1)/MINUTE);}
}
