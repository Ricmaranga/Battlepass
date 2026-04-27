package it.pose.battlepass.model;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class PlayerProgress {

    private final UUID uuid;
    private final String seasonId;
    private int xp;
    private boolean premium;
    private final Set<Integer> claimedFree;
    private final Set<Integer> claimedPremium;

    public PlayerProgress(UUID uuid, String seasonId, int xp, boolean premium,
                          Set<Integer> claimedFree, Set<Integer> claimedPremium) {
        this.uuid = uuid;
        this.seasonId = seasonId;
        this.xp = xp;
        this.premium = premium;
        this.claimedFree = new HashSet<>(claimedFree);
        this.claimedPremium = new HashSet<>(claimedPremium);
    }

    public UUID uuid() { return uuid; }
    public String seasonId() { return seasonId; }
    public int xp() { return xp; }
    public boolean isPremium() { return premium; }
    public Set<Integer> claimedFree() { return claimedFree; }
    public Set<Integer> claimedPremium() { return claimedPremium; }

    public void setXp(int xp) { this.xp = Math.max(0, xp); }
    public void addXp(int delta) { setXp(this.xp + delta); }
    public void setPremium(boolean premium) { this.premium = premium; }

    public boolean hasClaimed(int tier, Track track) {
        return (track == Track.PREMIUM ? claimedPremium : claimedFree).contains(tier);
    }

    public void markClaimed(int tier, Track track) {
        (track == Track.PREMIUM ? claimedPremium : claimedFree).add(tier);
    }

    public int currentTier(int xpPerTier) {
        if (xpPerTier <= 0) return 0;
        return xp / xpPerTier;
    }

    public int xpIntoTier(int xpPerTier) {
        if (xpPerTier <= 0) return 0;
        return xp % xpPerTier;
    }
}
