package it.pose.battlepass.model;

import java.util.List;

public record Reward(List<String> commands) {

    public static Reward empty() {
        return new Reward(List.of());
    }

    public boolean isEmpty() {
        return commands == null || commands.isEmpty();
    }
}
