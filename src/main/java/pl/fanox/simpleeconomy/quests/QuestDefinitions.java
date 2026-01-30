package pl.fanox.simpleeconomy.quests;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

/** In-memory quest definitions loaded from JSON datapack resources. */
public final class QuestDefinitions {
    private QuestDefinitions() {}

    private static volatile Map<String, QuestDefinition> DEFINITIONS = Map.of();

    @Nullable
    public static QuestDefinition get(@NotNull String questId) {
        return DEFINITIONS.get(questId);
    }

    @NotNull
    public static Map<String, QuestDefinition> all() {
        return DEFINITIONS;
    }

    static void replaceAll(@NotNull Map<String, QuestDefinition> defs) {
        DEFINITIONS = Collections.unmodifiableMap(new HashMap<>(defs));
    }
}
