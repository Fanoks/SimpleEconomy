package pl.fanox.simpleeconomy.fraud;

import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.ServerConfig;
import pl.fanox.simpleeconomy.SimpleEconomy;

import net.minecraft.server.level.ServerPlayer;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Simple anti-fraud layer for coin deposits.
 *
 * Goal: limit how fast a player can convert physical coin items into balance,
 * and produce audit logs for large deposits / denied attempts.
 */
public final class CoinDepositGuard {
    private CoinDepositGuard() {}

    // 60 seconds in ticks.
    private static final long WINDOW_TICKS = 20L * 60L;

    private static final class Window {
        long startTick;
        long sum;
    }

    private static final Map<UUID, Window> windows = new HashMap<>();

    /**
     * Returns true if the deposit is allowed. If allowed, records it into the player's window.
     * If denied, sends an audit log (and the caller should not consume the items).
     */
    public static boolean tryDeposit(@NotNull ServerPlayer player, int amount) {
        if (amount <= 0) return false;

        long now = player.serverLevel().getGameTime();

        int maxPerMinute = ServerConfig.coinDepositMaxPerMinute();
        boolean limitEnabled = ServerConfig.coinDepositRateLimitEnabled();

        Window window = windows.computeIfAbsent(player.getUUID(), ignored -> {
            Window w = new Window();
            w.startTick = now;
            w.sum = 0L;
            return w;
        });

        // Roll window if needed.
        if (now - window.startTick >= WINDOW_TICKS) {
            window.startTick = now;
            window.sum = 0L;
        }

        if (limitEnabled) {
            long next = window.sum + (long) amount;
            if (next > (long) maxPerMinute) {
                if (ServerConfig.coinDepositAuditEnabled()) {
                    long ticksLeft = Math.max(0L, WINDOW_TICKS - (now - window.startTick));
                    double secondsLeft = ticksLeft / 20.0;

                    SimpleEconomy.LOGGER.warn(
                            "[SimpleEconomy][CoinDeposit][DENY] player={} uuid={} amount={} windowSum={} maxPerMinute={} resetInSeconds={}",
                            player.getGameProfile().getName(),
                            player.getUUID(),
                            amount,
                            window.sum,
                            maxPerMinute,
                            String.format(java.util.Locale.ROOT, "%.1f", secondsLeft)
                    );
                }

                return false;
            }
        }

        // Allowed: record.
        window.sum += (long) amount;

        if (ServerConfig.coinDepositAuditEnabled() && amount >= ServerConfig.coinDepositAuditMinAmount()) {
            SimpleEconomy.LOGGER.info(
                    "[SimpleEconomy][CoinDeposit][OK] player={} uuid={} amount={} windowSum={} maxPerMinute={}",
                    player.getGameProfile().getName(),
                    player.getUUID(),
                    amount,
                    window.sum,
                    maxPerMinute
            );
        }

        return true;
    }
}
