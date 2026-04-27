package it.pose.battlepass.model;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;

public enum ChallengePeriod {
    DAILY,
    WEEKLY,
    SEASON;

    /** Start of the current period for this challenge. SEASON returns the season start. */
    public Instant currentPeriodStart(Instant now, Instant seasonStart) {
        return switch (this) {
            case DAILY -> now.atZone(ZoneOffset.UTC).truncatedTo(ChronoUnit.DAYS).toInstant();
            case WEEKLY -> {
                var day = now.atZone(ZoneOffset.UTC).truncatedTo(ChronoUnit.DAYS);
                long offset = (day.getDayOfWeek().getValue() - 1) % 7;
                yield day.minus(Duration.ofDays(offset)).toInstant();
            }
            case SEASON -> seasonStart;
        };
    }
}
