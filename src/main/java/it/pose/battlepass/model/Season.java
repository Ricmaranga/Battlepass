package it.pose.battlepass.model;

import java.time.Instant;

public record Season(String id, String displayName, Instant start, Instant end) {

    public boolean isActive(Instant now) {
        return !now.isBefore(start) && now.isBefore(end);
    }
}
