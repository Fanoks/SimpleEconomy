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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class QuestDefinitionsReloadListener extends SimpleJsonResourceReloadListener {
    private static final Gson GSON = new GsonBuilder().setLenient().create();

    public QuestDefinitionsReloadListener() {
        super(GSON, "quests");
    }

    @Override
    protected void apply(@NotNull Map<ResourceLocation, JsonElement> object, @NotNull ResourceManager resourceManager, @NotNull ProfilerFiller profiler) {
        // If config-folder loading is enabled, it may not be available yet during early world load.
        // We always load datapack definitions as a fallback; config-folder reload can override later.
        if (ServerConfig.questsLoadFromConfigFolder()) {
            return;
        }

        Map<String, QuestDefinition> defs = new HashMap<>();

        for (Map.Entry<ResourceLocation, JsonElement> entry : object.entrySet()) {
            ResourceLocation resourceId = entry.getKey();
            JsonElement element = entry.getValue();
            if (!element.isJsonObject()) {
                SimpleEconomy.LOGGER.warn("Quest definition {} is not an object", resourceId);
                continue;
            }

            try {
                JsonObject json = element.getAsJsonObject();

                String id = json.has("id") ? json.get("id").getAsString() : resourceId.getPath();
                String categoryRaw = json.get("category").getAsString();
                String typeRaw = json.get("type").getAsString();

                QuestCategory category = QuestCategory.fromId(categoryRaw);
                if (category == null) {
                    SimpleEconomy.LOGGER.warn("Quest {} has invalid category: {}", resourceId, categoryRaw);
                    continue;
                }

                QuestType type;
                try {
                    type = QuestType.valueOf(typeRaw.toUpperCase());
                } catch (IllegalArgumentException ex) {
                    SimpleEconomy.LOGGER.warn("Quest {} has invalid type: {}", resourceId, typeRaw);
                    continue;
                }

                int target = json.get("target").getAsInt();
                long reward = json.get("reward").getAsLong();

                QuestRarity rarity = QuestRarity.COMMON;
                if (json.has("rarity")) {
                    rarity = QuestRarity.fromId(json.get("rarity").getAsString());
                }

                boolean monsterOnly = json.has("monster_only") && json.get("monster_only").getAsBoolean();

                ResourceLocation entity = json.has("entity") ? ResourceLocation.tryParse(json.get("entity").getAsString()) : null;
                ResourceLocation blockTag = json.has("block_tag") ? ResourceLocation.tryParse(json.get("block_tag").getAsString()) : null;
                ResourceLocation itemTag = json.has("item_tag") ? ResourceLocation.tryParse(json.get("item_tag").getAsString()) : null;
                ResourceLocation item = json.has("item") ? ResourceLocation.tryParse(json.get("item").getAsString()) : null;

                List<ResourceLocation> blocks = new ArrayList<>();
                if (json.has("blocks") && json.get("blocks").isJsonArray()) {
                    for (JsonElement e : json.get("blocks").getAsJsonArray()) {
                        if (!e.isJsonPrimitive()) continue;
                        ResourceLocation rl = ResourceLocation.tryParse(e.getAsString());
                        if (rl != null) {
                            blocks.add(rl);
                        }
                    }
                }

                QuestDefinition def = new QuestDefinition(
                        id,
                        category,
                        type,
                    rarity,
                        target,
                        reward,
                        monsterOnly,
                        entity,
                        blockTag,
                        blocks,
                        itemTag,
                        item
                );

                defs.put(id, def);
            } catch (Exception ex) {
                SimpleEconomy.LOGGER.warn("Failed to parse quest definition {}", resourceId, ex);
            }
        }

        QuestDefinitions.replaceAll(defs);
        SimpleEconomy.LOGGER.info("Loaded {} quest definitions", defs.size());
    }
}
