package pl.fanox.simpleeconomy.quests;

public enum QuestCategory {
    COMBAT("combat"),
    CRAFTING_BUILDING("crafting_building"),
    MINING("mining"),
    TIME("time");

    private final String id;

    QuestCategory(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public static QuestCategory fromId(String id) {
        if (id == null) return null;
        for (QuestCategory c : values()) {
            if (c.id.equalsIgnoreCase(id)) {
                return c;
            }
        }
        return null;
    }
}
