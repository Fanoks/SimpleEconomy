package pl.fanox.simpleeconomy.quests;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public record QuestDefinition(
        @NotNull String id,
        @NotNull QuestCategory category,
        @NotNull QuestType type,
    @NotNull QuestRarity rarity,
        int target,
        long reward,
        boolean monsterOnly,
        @Nullable ResourceLocation entity,
        @Nullable ResourceLocation blockTag,
        @NotNull List<ResourceLocation> blocks,
        @Nullable ResourceLocation itemTag,
        @Nullable ResourceLocation item
) {
    public QuestDefinition {
        if (rarity == null) {
            throw new IllegalArgumentException("rarity must not be null");
        }
        if (target < 1) {
            throw new IllegalArgumentException("target must be >= 1");
        }
        if (reward < 1) {
            throw new IllegalArgumentException("reward must be >= 1");
        }
        blocks = List.copyOf(blocks);
    }
}
