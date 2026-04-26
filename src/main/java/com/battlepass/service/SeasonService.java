package com.battlepass.service;

import com.battlepass.config.PassConfig;
import com.battlepass.model.Season;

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
