package it.pose.battlepass.model;

public record Tier(int number, Reward free, Reward premium) {

    public Reward reward(Track track) {
        return track == Track.PREMIUM ? premium : free;
    }
}
