package pl.fanox.simpleeconomy.scoreboard;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import org.jetbrains.annotations.NotNull;

public final class EconomyScoreboard {
    public static final String OBJECTIVE_ID = "money";

    private EconomyScoreboard() {}

    public static void setup(@NotNull MinecraftServer server) {
        Scoreboard scoreboard = server.getScoreboard();
        Objective obj = scoreboard.getObjective(OBJECTIVE_ID);

        if (obj == null) {
            obj = scoreboard.addObjective(
                    OBJECTIVE_ID,
                    ObjectiveCriteria.DUMMY,
                    Component.translatable("scoreboard.simpleeconomy.name"),
                    ObjectiveCriteria.RenderType.INTEGER,
                    false,
                    null
            );
        }

        scoreboard.setDisplayObjective(DisplaySlot.LIST, obj);
    }

    public static void update(@NotNull MinecraftServer server, @NotNull ServerPlayer player, long balance) {
        Scoreboard scoreboard = server.getScoreboard();
        Objective obj = scoreboard.getObjective(OBJECTIVE_ID);
        if (obj == null) return;

        int score;
        if (balance > Integer.MAX_VALUE) {
            score = Integer.MAX_VALUE;
        } else if (balance < Integer.MIN_VALUE) {
            score = Integer.MIN_VALUE;
        } else {
            score = (int) balance;
        }

        scoreboard.getOrCreatePlayerScore(player, obj)
                .set(score);
    }
}
