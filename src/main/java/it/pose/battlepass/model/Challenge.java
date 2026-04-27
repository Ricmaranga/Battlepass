package it.pose.battlepass.model;

public record Challenge(
        String id,
        String name,
        String description,
        ChallengePeriod period,
        ObjectiveType type,
        String target,
        int amount,
        int xp
) {
    public boolean matches(ObjectiveType evtType, String evtTarget) {
        if (evtType != type) return false;
        return target.equalsIgnoreCase("ANY") || target.equalsIgnoreCase(evtTarget);
    }
}
