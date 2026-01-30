package pl.fanox.simpleeconomy.quests;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.ServerConfig;
import pl.fanox.simpleeconomy.SimpleEconomy;

import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.InputStream;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Loads quests and quest pools from the server config folder (config/simpleeconomy/...). */
public final class QuestConfigFileLoader {
    private QuestConfigFileLoader() {}

    private static final Gson GSON = new GsonBuilder().setLenient().create();

    private static final String QUESTS_DIR = "quests";
    private static final String POOLS_DIR = "quest_categories";

        private static final String RESOURCE_PREFIX_QUESTS = "data/" + SimpleEconomy.MOD_ID + "/quests/";
        private static final String RESOURCE_PREFIX_POOLS = "data/" + SimpleEconomy.MOD_ID + "/quest_categories/";

        private static final String[] DEFAULT_QUEST_FILES = new String[] {
            // combat
            "kill_hostile.json",
            "kill_skeletons.json",
            "kill_zombies.json",
            "kill_creepers.json",
                "kill_spiders.json",
                "kill_endermen.json",
            "kill_wither_skeletons.json",
            "kill_warden.json",
            // mining
            "mine_ores.json",
            "mine_iron_ore.json",
            "mine_diamond_ore.json",
            "mine_coal_ore.json",
                "mine_gold_ore.json",
            "mine_redstone_ore.json",
            "mine_ancient_debris.json",
            // crafting/building
            "place_blocks.json",
                "place_torches.json",
            "place_obsidian.json",
            "craft_items.json",
            "craft_sticks.json",
            "craft_torches.json",
            "craft_bread.json",
            "craft_chests.json",
            "craft_golden_apples.json",
            // time
            "play_time.json"
        };

        private static final String[] DEFAULT_POOL_FILES = new String[] {
            "combat.json",
            "crafting_building.json",
            "mining.json"
        };

    @NotNull
    public static Path baseDir() {
        return FMLPaths.CONFIGDIR.get().resolve(SimpleEconomy.MOD_ID);
    }

    @NotNull
    public static Path questsDir() {
        return baseDir().resolve(QUESTS_DIR);
    }

    @NotNull
    public static Path poolsDir() {
        return baseDir().resolve(POOLS_DIR);
    }

    /**
     * Reloads quests/pools from config folder, if enabled.
     *
     * @return true if config-folder loading is enabled and parsing completed (even if nothing was found)
     */
    public static boolean reloadIfEnabled() {
        if (!ServerConfig.questsLoadFromConfigFolder()) {
            return false;
        }

        try {
            Files.createDirectories(questsDir());
            Files.createDirectories(poolsDir());
        } catch (IOException e) {
            SimpleEconomy.LOGGER.warn("Failed to create quest config directories under {}", baseDir(), e);
            return true;
        }

            if (ServerConfig.questsConfigFolderAutoCopyDefaults()) {
            autoCopyDefaultsIfEmpty();
        }

        Map<String, QuestDefinition> defs = loadQuestDefinitions();
        Map<QuestCategory, List<String>> pools = loadQuestPools();

        if (!defs.isEmpty()) {
            QuestDefinitions.replaceAll(defs);
        } else {
            SimpleEconomy.LOGGER.warn("No quest definitions found in {} (keeping existing loaded quests)", questsDir());
        }

        if (!pools.isEmpty()) {
            QuestPools.replaceAll(pools);
        } else {
            SimpleEconomy.LOGGER.warn("No quest pools found in {} (keeping existing loaded pools)", poolsDir());
        }

        SimpleEconomy.LOGGER.info("Config-folder quests reload done (defs={}, pools={})", defs.size(), pools.size());
        return true;
    }

    private static void autoCopyDefaultsIfEmpty() {
        boolean questsEmpty = !hasAnyJson(questsDir());
        boolean poolsEmpty = !hasAnyJson(poolsDir());

        if (!questsEmpty && !poolsEmpty) {
            return;
        }

        if (questsEmpty) {
            int copied = copyDefaults(DEFAULT_QUEST_FILES, RESOURCE_PREFIX_QUESTS, questsDir());
            if (copied > 0) {
                SimpleEconomy.LOGGER.info("Copied {} default quest definitions into {}", copied, questsDir());
            }
        }

        if (poolsEmpty) {
            int copied = copyDefaults(DEFAULT_POOL_FILES, RESOURCE_PREFIX_POOLS, poolsDir());
            if (copied > 0) {
                SimpleEconomy.LOGGER.info("Copied {} default quest pools into {}", copied, poolsDir());
            }
        }
    }

    private static boolean hasAnyJson(@NotNull Path dir) {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.json")) {
            return stream.iterator().hasNext();
        } catch (IOException ex) {
            return false;
        }
    }

    private static int copyDefaults(@NotNull String[] fileNames, @NotNull String resourcePrefix, @NotNull Path destDir) {
        int copied = 0;
        for (String fileName : fileNames) {
            Path dest = destDir.resolve(fileName);
            if (Files.exists(dest)) continue;

            String resourcePath = resourcePrefix + fileName;
            try (InputStream in = QuestConfigFileLoader.class.getClassLoader().getResourceAsStream(resourcePath)) {
                if (in == null) {
                    SimpleEconomy.LOGGER.warn("Missing built-in quest resource {} (cannot auto-copy)", resourcePath);
                    continue;
                }

                Files.copy(in, dest, StandardCopyOption.REPLACE_EXISTING);
                copied++;
            } catch (Exception ex) {
                SimpleEconomy.LOGGER.warn("Failed to auto-copy default quest resource {} -> {}", resourcePath, dest, ex);
            }
        }
        return copied;
    }

    @NotNull
    private static Map<String, QuestDefinition> loadQuestDefinitions() {
        Map<String, QuestDefinition> defs = new HashMap<>();

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(questsDir(), "*.json")) {
            for (Path file : stream) {
                String fallbackId = file.getFileName().toString();
                if (fallbackId.toLowerCase().endsWith(".json")) {
                    fallbackId = fallbackId.substring(0, fallbackId.length() - 5);
                }

                try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    JsonElement element = GSON.fromJson(reader, JsonElement.class);
                    if (element == null || !element.isJsonObject()) {
                        SimpleEconomy.LOGGER.warn("Quest definition file {} is not an object", file);
                        continue;
                    }

                    QuestDefinition def = parseQuestDefinition(element.getAsJsonObject(), fallbackId);
                    if (def != null) {
                        defs.put(def.id(), def);
                    }
                } catch (Exception ex) {
                    SimpleEconomy.LOGGER.warn("Failed to parse quest definition file {}", file, ex);
                }
            }
        } catch (IOException ex) {
            SimpleEconomy.LOGGER.warn("Failed to read quest definitions from {}", questsDir(), ex);
        }

        return defs;
    }

    @NotNull
    private static Map<QuestCategory, List<String>> loadQuestPools() {
        Map<QuestCategory, List<String>> pools = new EnumMap<>(QuestCategory.class);

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(poolsDir(), "*.json")) {
            for (Path file : stream) {
                String fallbackCategory = file.getFileName().toString();
                if (fallbackCategory.toLowerCase().endsWith(".json")) {
                    fallbackCategory = fallbackCategory.substring(0, fallbackCategory.length() - 5);
                }

                try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                    JsonElement element = GSON.fromJson(reader, JsonElement.class);
                    if (element == null || !element.isJsonObject()) {
                        SimpleEconomy.LOGGER.warn("Quest pool file {} is not an object", file);
                        continue;
                    }

                    var parsed = parseQuestPool(element.getAsJsonObject(), fallbackCategory);
                    if (parsed != null) {
                        pools.put(parsed.category, parsed.quests);
                    }
                } catch (Exception ex) {
                    SimpleEconomy.LOGGER.warn("Failed to parse quest pool file {}", file, ex);
                }
            }
        } catch (IOException ex) {
            SimpleEconomy.LOGGER.warn("Failed to read quest pools from {}", poolsDir(), ex);
        }

        return pools;
    }

    private static QuestDefinition parseQuestDefinition(@NotNull JsonObject json, @NotNull String fallbackId) {
        try {
            String id = json.has("id") ? json.get("id").getAsString() : fallbackId;
            String categoryRaw = json.get("category").getAsString();
            String typeRaw = json.get("type").getAsString();

            QuestCategory category = QuestCategory.fromId(categoryRaw);
            if (category == null) {
                SimpleEconomy.LOGGER.warn("Quest {} has invalid category: {}", id, categoryRaw);
                return null;
            }

            QuestType type;
            try {
                type = QuestType.valueOf(typeRaw.toUpperCase());
            } catch (IllegalArgumentException ex) {
                SimpleEconomy.LOGGER.warn("Quest {} has invalid type: {}", id, typeRaw);
                return null;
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

            return new QuestDefinition(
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
        } catch (Exception ex) {
            SimpleEconomy.LOGGER.warn("Failed to parse quest definition (fallbackId={})", fallbackId, ex);
            return null;
        }
    }

    private static final class PoolParseResult {
        final QuestCategory category;
        final List<String> quests;

        private PoolParseResult(QuestCategory category, List<String> quests) {
            this.category = category;
            this.quests = quests;
        }
    }

    private static PoolParseResult parseQuestPool(@NotNull JsonObject json, @NotNull String fallbackCategory) {
        try {
            String categoryRaw = json.has("category") ? json.get("category").getAsString() : fallbackCategory;
            QuestCategory category = QuestCategory.fromId(categoryRaw);
            if (category == null) {
                SimpleEconomy.LOGGER.warn("Quest pool has invalid category: {}", categoryRaw);
                return null;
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

            return new PoolParseResult(category, quests);
        } catch (Exception ex) {
            SimpleEconomy.LOGGER.warn("Failed to parse quest pool (fallbackCategory={})", fallbackCategory, ex);
            return null;
        }
    }
}
