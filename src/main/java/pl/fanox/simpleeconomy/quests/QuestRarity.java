package pl.fanox.simpleeconomy.quests;

import org.jetbrains.annotations.NotNull;

public enum QuestRarity {
    COMMON("common"),
    RARE("rare"),
    EPIC("epic");

    private final String id;

    QuestRarity(String id) {
        this.id = id;
    }

    @NotNull
    public String id() {
        return id;
    }

    @NotNull
    public static QuestRarity fromId(@NotNull String raw) {
        String v = raw.trim().toLowerCase();
        return switch (v) {
            case "rare" -> RARE;
            case "epic" -> EPIC;
            default -> COMMON;
        };
    }
}
