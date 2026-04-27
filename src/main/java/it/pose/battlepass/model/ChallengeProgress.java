package it.pose.battlepass.model;

import java.time.Instant;
import java.util.UUID;

public class ChallengeProgress {

    private final UUID uuid;
    private final String challengeId;
    private final Instant periodStart;
    private int progress;
    private boolean completed;
    private boolean claimed;

    public ChallengeProgress(UUID uuid, String challengeId, Instant periodStart,
                             int progress, boolean completed, boolean claimed) {
        this.uuid = uuid;
        this.challengeId = challengeId;
        this.periodStart = periodStart;
        this.progress = progress;
        this.completed = completed;
        this.claimed = claimed;
    }

    public UUID uuid() { return uuid; }
    public String challengeId() { return challengeId; }
    public Instant periodStart() { return periodStart; }
    public int progress() { return progress; }
    public boolean completed() { return completed; }
    public boolean claimed() { return claimed; }

    public void addProgress(int delta, int goal) {
        if (completed) return;
        progress = Math.min(goal, progress + delta);
        if (progress >= goal) completed = true;
    }

    public void setClaimed(boolean claimed) { this.claimed = claimed; }
}
