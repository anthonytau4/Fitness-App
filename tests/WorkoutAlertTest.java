package nz.fitness.tracker;

import java.nio.*;
import java.nio.charset.StandardCharsets;
import java.time.*;

public final class WorkoutAlertTest {
    private static void same(Object value,Object expected) {
        if(!expected.equals(value))throw new AssertionError(value+" != "+expected);
    }
    public static void main(String[] args){
        long start=ZonedDateTime.of(2026,12,5,0,5,0,0,ZoneId.of("Pacific/Auckland")).toInstant().toEpochMilli();
        long m=WorkoutAlert.MINUTE;
        same(WorkoutAlert.EARLY.due(start),start-15*m);
        same(Instant.ofEpochMilli(WorkoutAlert.EARLY.due(start)).atZone(ZoneId.of("Pacific/Auckland")).getDayOfMonth(),4);
        same(WorkoutAlert.EARLY.shouldSend(start,start-15*m-1),false);
        same(WorkoutAlert.EARLY.shouldSend(start,start-15*m),true);
        same(WorkoutAlert.EARLY.shouldSend(start,start-4*m),true);
        same(WorkoutAlert.EARLY.shouldSend(start,start-m+1),false);
        same(WorkoutAlert.EARLY.shouldSend(start,start),false);
        same(WorkoutAlert.START.shouldSend(start,start-15*m),false);
        same(WorkoutAlert.START.shouldSend(start,start),true);
        same(WorkoutAlert.START.shouldSend(start,start+26*m),false);
        same(WorkoutAlert.EARLY.eligibleStart(start),start+m+2000L);
        same(WorkoutAlert.minutesLeft(start,start-14*m-1),15L);
        same(WorkoutAlert.minutesLeft(start,start-10*m),10L);
        same(WorkoutAlert.EARLY.requestCode==WorkoutAlert.START.requestCode,false);
        same(WorkoutAlert.EARLY.delivered.equals(WorkoutAlert.START.delivered),false);
        byte[] wav=FitnessChime.wave();
        same(new String(wav,0,4,StandardCharsets.US_ASCII),"RIFF");
        same(new String(wav,8,4,StandardCharsets.US_ASCII),"WAVE");
        ByteBuffer audio=ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        same(audio.getInt(4),wav.length-8);same(audio.getInt(24),FitnessChime.RATE);
        same(audio.getInt(40),wav.length-44);
        int peak=0;
        for(int i=44;i+1<wav.length;i+=2)peak=Math.max(peak,Math.abs((int)audio.getShort(i)));
        same(peak>1000&&peak<30000,true);
        System.out.println("Advance/start reminder boundaries, midnight, and original WAV encoding passed.");
    }
}
