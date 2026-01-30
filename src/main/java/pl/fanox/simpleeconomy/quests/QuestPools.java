package pl.fanox.simpleeconomy.quests;

import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** In-memory quest pools per category loaded from JSON datapack resources. */
public final class QuestPools {
    private QuestPools() {}

    private static volatile Map<QuestCategory, List<String>> POOLS = Map.of();

    @NotNull
    public static List<String> getPool(@NotNull QuestCategory category) {
        return POOLS.getOrDefault(category, List.of());
    }

    public static boolean hasAnyPools() {
        return !POOLS.isEmpty();
    }

    static void replaceAll(@NotNull Map<QuestCategory, List<String>> pools) {
        Map<QuestCategory, List<String>> copy = new HashMap<>();
        for (Map.Entry<QuestCategory, List<String>> e : pools.entrySet()) {
            copy.put(e.getKey(), List.copyOf(e.getValue()));
        }
        POOLS = Collections.unmodifiableMap(copy);
    }
}
