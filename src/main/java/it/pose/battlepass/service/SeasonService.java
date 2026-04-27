package it.pose.battlepass.service;

import it.pose.battlepass.config.PassConfig;
import it.pose.battlepass.model.Season;

import java.time.Instant;

public class SeasonService {

    private final PassConfig passConfig;

    public SeasonService(PassConfig passConfig) {
        this.passConfig = passConfig;
    }

    public Season current() {
        return passConfig.season();
    }

    public boolean isActive() {
        return current().isActive(Instant.now());
    }
}
