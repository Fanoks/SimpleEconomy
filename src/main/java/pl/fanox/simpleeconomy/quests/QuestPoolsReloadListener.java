package pl.fanox.simpleeconomy.quests;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.ServerConfig;
import pl.fanox.simpleeconomy.SimpleEconomy;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Loads quest pools per category from data/simpleeconomy/quest_categories/*.json */
public final class QuestPoolsReloadListener extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().setLenient().create();

    public QuestPoolsReloadListener() {
        super(GSON, "quest_categories");
    }

    @Override
    protected void apply(
            @NotNull Map<ResourceLocation, JsonElement> object,
            @NotNull ResourceManager resourceManager,
            @NotNull ProfilerFiller profiler
    ) {
        // If config-folder loading is enabled, it may not be available yet during early world load.
        // We always load datapack pools as a fallback; config-folder reload can override later.
        if (ServerConfig.questsLoadFromConfigFolder()) {
            return;
        }

        Map<QuestCategory, List<String>> pools = new EnumMap<>(QuestCategory.class);

        for (Map.Entry<ResourceLocation, JsonElement> entry : object.entrySet()) {
            ResourceLocation resourceId = entry.getKey();
            JsonElement element = entry.getValue();

            if (!element.isJsonObject()) {
                SimpleEconomy.LOGGER.warn("Quest pool {} is not an object", resourceId);
                continue;
            }

            try {
                JsonObject json = element.getAsJsonObject();

                String categoryRaw = json.has("category")
                        ? json.get("category").getAsString()
                        : resourceId.getPath();

                QuestCategory category = QuestCategory.fromId(categoryRaw);
                if (category == null) {
                    SimpleEconomy.LOGGER.warn("Quest pool {} has invalid category: {}", resourceId, categoryRaw);
                    continue;
                }

                List<String> quests = new ArrayList<>();
                if (json.has("quests") && json.get("quests").isJsonArray()) {
                    for (JsonElement e : json.get("quests").getAsJsonArray()) {
                        if (!e.isJsonPrimitive()) continue;
                        String questId = e.getAsString();
                        if (questId == null || questId.isBlank()) continue;
                        quests.add(questId);
                    }
                }

                pools.put(category, quests);
            } catch (Exception ex) {
                SimpleEconomy.LOGGER.warn("Failed to parse quest pool {}", resourceId, ex);
            }
        }

        QuestPools.replaceAll(pools);
        SimpleEconomy.LOGGER.info("Loaded {} quest category pools", pools.size());
    }
}
