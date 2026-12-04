package nz.fitness.tracker;

import java.time.ZonedDateTime;

final class CheckInClock {
    static ZonedDateTime next(ZonedDateTime now, int minute) {
        ZonedDateTime time = now.toLocalDate().atTime(minute / 60, minute % 60).atZone(now.getZone());
        return time.isAfter(now) ? time :
                now.toLocalDate().plusDays(1).atTime(minute / 60, minute % 60).atZone(now.getZone());
    }

    static boolean recent(long now, long loggedAt) {
        return loggedAt > 0 && loggedAt <= now && now - loggedAt < 3_600_000L;
    }
}
