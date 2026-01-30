package pl.fanox.simpleeconomy.quests;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.ServerConfig;
import pl.fanox.simpleeconomy.api.IEconomyHook;
import pl.fanox.simpleeconomy.api.SimpleEconomyAPI;
import pl.fanox.simpleeconomy.scoreboard.MoneyFormatter;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class QuestManager {
    private QuestManager() {}

    private static final String TIME_QUEST_ID = "play_time";

    private static final String TAG_ASSIGNED_RESET_EPOCH_MS = "AssignedResetEpochMs";
    private static final String TAG_ACTIVE = "Active";
    private static final String TAG_PROGRESS = "Progress";
    private static final String TAG_COMPLETED = "Completed";
    private static final String TAG_REROLLS_LEFT = "RerollsLeft";

    public static boolean questsEnabled() {
        return ServerConfig.questsEnabled();
    }

    @NotNull
    public static String getRarityId(@NotNull String questId) {
        QuestDefinition def = QuestDefinitions.get(questId);
        if (def == null) return QuestRarity.COMMON.id();
        return def.rarity().id();
    }

    public static void serverTick(@NotNull MinecraftServer server) {
        if (!questsEnabled()) return;

        ServerLevel level = server.overworld();
        QuestSavedData data = QuestSavedData.get(level);

        long now = System.currentTimeMillis();
        long last = data.getLastResetEpochMs();
        long resetEveryMs = ServerConfig.questsResetMinutes() * 60_000L;

        if (last <= 0L) {
            data.setLastResetEpochMs(now);
            last = now;
        } else if (now - last >= resetEveryMs) {
            data.clearAllProgress();
            data.setLastResetEpochMs(now);
            last = now;

            server.getPlayerList().getPlayers().forEach(p -> p.sendSystemMessage(
                    net.minecraft.network.chat.Component.translatable("message.simpleeconomy.quests.reset")
            ));

            // Assign new random quests for online players on reset.
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                ensureAssigned(p);
            }
        }

        // play_time quest increments once per second
        if (server.getTickCount() % 20 != 0) return;

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.isSpectator()) continue;
            ensureAssigned(player);
            incrementProgress(player, TIME_QUEST_ID, 1);
        }
    }

    public static void ensureAssigned(@NotNull ServerPlayer player) {
        if (!questsEnabled()) return;

        QuestSavedData data = QuestSavedData.get(player.serverLevel());
        long resetEpochMs = data.getLastResetEpochMs();
        if (resetEpochMs <= 0L) {
            resetEpochMs = System.currentTimeMillis();
            data.setLastResetEpochMs(resetEpochMs);
        }

        CompoundTag p = data.getOrCreatePlayer(player.getUUID());
        long assigned = p.getLong(TAG_ASSIGNED_RESET_EPOCH_MS);
        if (assigned == resetEpochMs) {
            // Already assigned for current reset window.
            return;
        }

        assignNew(player, resetEpochMs);
    }

    @NotNull
    public static List<String> getActiveQuests(@NotNull ServerPlayer player) {
        ensureAssigned(player);
        return getActiveQuestsNoEnsure(player);
    }

    @NotNull
    private static List<String> getActiveQuestsNoEnsure(@NotNull ServerPlayer player) {
        List<String> result = new ArrayList<>();

        QuestSavedData data = QuestSavedData.get(player.serverLevel());
        CompoundTag p = data.getOrCreatePlayer(player.getUUID());
        CompoundTag active = p.getCompound(TAG_ACTIVE);

        // Always include play time.
        if (QuestDefinitions.get(TIME_QUEST_ID) != null) {
            result.add(TIME_QUEST_ID);
        }

        for (QuestCategory category : new QuestCategory[] {
                QuestCategory.COMBAT,
                QuestCategory.CRAFTING_BUILDING,
                QuestCategory.MINING
        }) {
            String questId = active.getString(category.id());
            if (questId == null || questId.isBlank()) continue;
            if (QuestDefinitions.get(questId) != null) {
                result.add(questId);
            }
        }

        return result;
    }

    public static void onHostileKilled(@NotNull ServerPlayer killer, @NotNull LivingEntity killed) {
        if (!questsEnabled()) return;

        ensureAssigned(killer);
        for (String questId : getActiveQuestsNoEnsure(killer)) {
            QuestDefinition def = QuestDefinitions.get(questId);
            if (def == null) continue;
            if (def.type() != QuestType.KILL_ENTITY) continue;
            if (def.monsterOnly() && !(killed instanceof Monster)) continue;

            if (def.entity() != null) {
                var key = BuiltInRegistries.ENTITY_TYPE.getKey(killed.getType());
                if (!def.entity().equals(key)) continue;
            }

            incrementProgress(killer, questId, 1);
        }
    }

    public static void onBlockBroken(@NotNull ServerPlayer player, @NotNull BlockState state) {
        if (!questsEnabled()) return;
        if (player.isCreative() || player.isSpectator()) return;

        ensureAssigned(player);

        for (String questId : getActiveQuestsNoEnsure(player)) {
            QuestDefinition def = QuestDefinitions.get(questId);
            if (def == null) continue;
            if (def.type() != QuestType.MINE_BLOCK) continue;

            if (!matchesBlock(def, state)) continue;
            incrementProgress(player, questId, 1);
        }
    }

    public static void onBlockPlaced(@NotNull ServerPlayer player, @NotNull BlockState placedState) {
        if (!questsEnabled()) return;
        if (player.isCreative() || player.isSpectator()) return;
        ensureAssigned(player);

        for (String questId : getActiveQuestsNoEnsure(player)) {
            QuestDefinition def = QuestDefinitions.get(questId);
            if (def == null) continue;
            if (def.type() != QuestType.PLACE_BLOCK) continue;
            if (!matchesBlock(def, placedState)) continue;
            incrementProgress(player, questId, 1);
        }
    }

    public static void onItemCrafted(@NotNull ServerPlayer player, @NotNull ItemStack craftedStack) {
        if (!questsEnabled()) return;
        if (player.isCreative() || player.isSpectator()) return;

        int craftedCount = craftedStack.getCount();
        if (craftedCount <= 0) return;

        ensureAssigned(player);
        for (String questId : getActiveQuestsNoEnsure(player)) {
            QuestDefinition def = QuestDefinitions.get(questId);
            if (def == null) continue;
            if (def.type() != QuestType.CRAFT_ITEM) continue;

            if (!matchesItem(def, craftedStack)) continue;
            incrementProgress(player, questId, craftedCount);
        }
    }

    public static int getTarget(@NotNull String questId) {
        QuestDefinition def = QuestDefinitions.get(questId);
        if (def != null) {
            return def.target();
        }
        return 1;
    }

    public static long getReward(@NotNull String questId) {
        QuestDefinition def = QuestDefinitions.get(questId);
        if (def != null) {
            return def.reward();
        }
        return 1L;
    }

    public static int getProgress(@NotNull ServerPlayer player, @NotNull String questId) {
        ensureAssigned(player);
        QuestSavedData data = QuestSavedData.get(player.serverLevel());
        var p = data.getOrCreatePlayer(player.getUUID());
        var progress = p.getCompound(TAG_PROGRESS);
        return progress.getInt(questId);
    }

    public static boolean isCompleted(@NotNull ServerPlayer player, @NotNull String questId) {
        ensureAssigned(player);
        QuestSavedData data = QuestSavedData.get(player.serverLevel());
        var p = data.getOrCreatePlayer(player.getUUID());
        var completed = p.getCompound(TAG_COMPLETED);
        return completed.getBoolean(questId);
    }

    private static void assignNew(@NotNull ServerPlayer player, long resetEpochMs) {
        QuestSavedData data = QuestSavedData.get(player.serverLevel());
        CompoundTag p = data.getOrCreatePlayer(player.getUUID());

        CompoundTag active = new CompoundTag();

        // Always give time quest.
        active.putString(QuestCategory.TIME.id(), TIME_QUEST_ID);

        String combat = pickFromPool(player, resetEpochMs, QuestCategory.COMBAT, getPoolForCategory(QuestCategory.COMBAT));
        if (combat != null) {
            active.putString(QuestCategory.COMBAT.id(), combat);
        }

        String craftingBuilding = pickFromPool(
                player,
                resetEpochMs,
                QuestCategory.CRAFTING_BUILDING,
                getPoolForCategory(QuestCategory.CRAFTING_BUILDING)
        );
        if (craftingBuilding != null) {
            active.putString(QuestCategory.CRAFTING_BUILDING.id(), craftingBuilding);
        }

        String mining = pickFromPool(player, resetEpochMs, QuestCategory.MINING, getPoolForCategory(QuestCategory.MINING));
        if (mining != null) {
            active.putString(QuestCategory.MINING.id(), mining);
        }

        p.putLong(TAG_ASSIGNED_RESET_EPOCH_MS, resetEpochMs);
        p.put(TAG_ACTIVE, active);
        p.put(TAG_PROGRESS, new CompoundTag());
        p.put(TAG_COMPLETED, new CompoundTag());
        p.putInt(TAG_REROLLS_LEFT, ServerConfig.questsRerollsPerReset());

        data.setDirty();
    }

    public static int getRerollsLeft(@NotNull ServerPlayer player) {
        ensureAssigned(player);
        QuestSavedData data = QuestSavedData.get(player.serverLevel());
        CompoundTag p = data.getOrCreatePlayer(player.getUUID());
        return p.getInt(TAG_REROLLS_LEFT);
    }

    public static boolean rerollQuest(@NotNull ServerPlayer player, @NotNull String questId) {
        if (!questsEnabled()) return false;
        ensureAssigned(player);

        QuestDefinition def = QuestDefinitions.get(questId);
        if (def == null) return false;
        if (def.category() == QuestCategory.TIME) return false;

        QuestSavedData data = QuestSavedData.get(player.serverLevel());
        CompoundTag p = data.getOrCreatePlayer(player.getUUID());

        // Must be currently active.
        CompoundTag active = p.getCompound(TAG_ACTIVE);
        String activeId = active.getString(def.category().id());
        if (!questId.equals(activeId)) return false;

        // Can't reroll completed tasks.
        CompoundTag completed = p.getCompound(TAG_COMPLETED);
        if (completed.getBoolean(questId)) return false;

        int rerollsLeft = p.getInt(TAG_REROLLS_LEFT);
        if (rerollsLeft <= 0) return false;

        List<? extends String> pool = getPoolForCategory(def.category());

        // Use non-deterministic choice here; it's player-triggered.
        Random rng = new Random();
        String newQuestId = pickFromPoolWeighted(rng, def.category(), pool, questId);
        if (newQuestId == null) return false;

        active.putString(def.category().id(), newQuestId);
        p.put(TAG_ACTIVE, active);

        // Reset progress/completion for old and new id.
        CompoundTag progress = p.getCompound(TAG_PROGRESS);
        progress.remove(questId);
        progress.remove(newQuestId);
        p.put(TAG_PROGRESS, progress);

        completed.remove(questId);
        completed.remove(newQuestId);
        p.put(TAG_COMPLETED, completed);

        p.putInt(TAG_REROLLS_LEFT, rerollsLeft - 1);
        data.setDirty();
        return true;
    }

    private static String pickFromPool(
            @NotNull ServerPlayer player,
            long resetEpochMs,
            @NotNull QuestCategory category,
            @NotNull List<? extends String> pool
    ) {
        long seed = player.getUUID().getMostSignificantBits()
                ^ player.getUUID().getLeastSignificantBits()
                ^ resetEpochMs
                ^ ((long) category.ordinal() * 0x9E3779B97F4A7C15L);

        Random rng = new Random(seed);
        return pickFromPoolWeighted(rng, category, pool, null);
    }

    private static String pickFromPoolWeighted(
            @NotNull Random rng,
            @NotNull QuestCategory category,
            @NotNull List<? extends String> pool,
            String excludeQuestId
    ) {
        List<String> common = new ArrayList<>();
        List<String> rare = new ArrayList<>();
        List<String> epic = new ArrayList<>();

        for (String id : pool) {
            if (id == null || id.isBlank()) continue;
            if (excludeQuestId != null && excludeQuestId.equals(id)) continue;

            QuestDefinition def = QuestDefinitions.get(id);
            if (def == null) continue;
            if (def.category() != category) continue;

            switch (def.rarity()) {
                case EPIC -> epic.add(def.id());
                case RARE -> rare.add(def.id());
                default -> common.add(def.id());
            }
        }

        if (common.isEmpty() && rare.isEmpty() && epic.isEmpty()) {
            return null;
        }

        int wCommon = Math.max(0, ServerConfig.questsWeightCommon());
        int wRare = Math.max(0, ServerConfig.questsWeightRare());
        int wEpic = Math.max(0, ServerConfig.questsWeightEpic());

        // If config is set to all zeros, treat all available rarities as equal.
        if (wCommon == 0 && wRare == 0 && wEpic == 0) {
            wCommon = 1;
            wRare = 1;
            wEpic = 1;
        }

        // Remove rarities with no candidates (so they can't be selected).
        if (common.isEmpty()) wCommon = 0;
        if (rare.isEmpty()) wRare = 0;
        if (epic.isEmpty()) wEpic = 0;

        int total = wCommon + wRare + wEpic;
        if (total <= 0) {
            // All weights resolved to 0 due to missing candidates; pick from any available.
            List<String> any = new ArrayList<>(common.size() + rare.size() + epic.size());
            any.addAll(common);
            any.addAll(rare);
            any.addAll(epic);
            return any.get(rng.nextInt(any.size()));
        }

        int roll = rng.nextInt(total);
        if (roll < wCommon) {
            return common.get(rng.nextInt(common.size()));
        }
        roll -= wCommon;
        if (roll < wRare) {
            return rare.get(rng.nextInt(rare.size()));
        }
        return epic.get(rng.nextInt(epic.size()));
    }

    @NotNull
    private static List<? extends String> getPoolForCategory(@NotNull QuestCategory category) {
        if (category == QuestCategory.TIME) {
            return List.of(TIME_QUEST_ID);
        }

        return QuestPools.getPool(category);
    }

    private static void incrementProgress(@NotNull ServerPlayer player, @NotNull String questId, int delta) {
        QuestDefinition def = QuestDefinitions.get(questId);
        if (def == null) {
            return;
        }

        QuestSavedData data = QuestSavedData.get(player.serverLevel());
        var p = data.getOrCreatePlayer(player.getUUID());

        // Only track progress for currently active quests.
        if (!isActive(p, questId)) {
            return;
        }

        CompoundTag progress = p.getCompound(TAG_PROGRESS);
        CompoundTag completed = p.getCompound(TAG_COMPLETED);

        // The play_time quest is designed to be repeatable: after completion it immediately restarts.
        // So we never permanently mark it as completed.
        boolean repeatable = def.type() == QuestType.PLAY_TIME;

        // If an older saved state has it marked as completed, clear that so it can repeat.
        if (repeatable && completed.getBoolean(questId)) {
            completed.remove(questId);
            p.put(TAG_COMPLETED, completed);
            data.setDirty();
        }

        if (!repeatable && completed.getBoolean(questId)) {
            return;
        }

        int oldValue = progress.getInt(questId);
        int newValue = oldValue + delta;
        progress.putInt(questId, newValue);
        p.put(TAG_PROGRESS, progress);
        data.setDirty();

        int target = def.target();
        if (newValue < target) {
            return;
        }

        IEconomyHook eco = SimpleEconomyAPI.ECONOMY;
        if (eco != null) {
            long reward = def.reward();
            eco.deposit(player, reward);
            player.sendSystemMessage(
                    net.minecraft.network.chat.Component.translatable(
                            "message.simpleeconomy.quest.completed",
                            net.minecraft.network.chat.Component.translatable("quest.simpleeconomy." + questId),
                            MoneyFormatter.formatWithCurrencyComponent(reward)
                    )
            );
        }

        if (repeatable) {
            // Roll over any extra progress (for play_time delta is 1, but keep it correct).
            int remainder = newValue - target;
            progress.putInt(questId, Math.max(0, remainder));
            p.put(TAG_PROGRESS, progress);
            data.setDirty();
            return;
        }

        completed.putBoolean(questId, true);
        p.put(TAG_COMPLETED, completed);
        data.setDirty();
    }

    private static boolean isActive(@NotNull CompoundTag playerTag, @NotNull String questId) {
        CompoundTag active = playerTag.getCompound(TAG_ACTIVE);
        for (QuestCategory category : QuestCategory.values()) {
            String q = active.getString(category.id());
            if (questId.equals(q)) {
                return true;
            }
        }
        return false;
    }

    private static boolean matchesItem(@NotNull QuestDefinition def, @NotNull ItemStack stack) {
        if (def.item() == null && def.itemTag() == null) {
            return true;
        }

        if (def.item() != null) {
            var key = BuiltInRegistries.ITEM.getKey(stack.getItem());
            if (def.item().equals(key)) {
                return true;
            }
        }

        if (def.itemTag() != null) {
            TagKey<net.minecraft.world.item.Item> tag = TagKey.create(Registries.ITEM, def.itemTag());
            return stack.is(tag);
        }

        return false;
    }

    private static boolean matchesBlock(@NotNull QuestDefinition def, @NotNull BlockState state) {
        if (def.blockTag() == null && def.blocks().isEmpty()) {
            return true;
        }

        if (def.blockTag() != null) {
            TagKey<Block> tag = TagKey.create(Registries.BLOCK, def.blockTag());
            if (state.is(tag)) {
                return true;
            }
        }

        if (!def.blocks().isEmpty()) {
            var key = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            for (var blockId : def.blocks()) {
                if (blockId.equals(key)) {
                    return true;
                }
            }
        }

        return false;
    }
}
