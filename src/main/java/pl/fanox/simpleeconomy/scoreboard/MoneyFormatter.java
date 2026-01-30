package pl.fanox.simpleeconomy.scoreboard;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.Config;
import pl.fanox.simpleeconomy.SimpleEconomy;

import java.util.Locale;

public final class MoneyFormatter {
    private MoneyFormatter() {}

    private static final ResourceLocation DEFAULT_CURRENCY_FONT =
            ResourceLocation.fromNamespaceAndPath(SimpleEconomy.MOD_ID, "default");

    public static String format(long value) {
        long abs = Math.abs(value);

        if (abs >= 1_000_000_000)
            return String.format(Locale.ROOT, "%.2fB", value / 1_000_000_000.0);
        if (abs >= 1_000_000)
            return String.format(Locale.ROOT, "%.2fM", value / 1_000_000.0);
        if (abs >= 1_000)
            return String.format(Locale.ROOT, "%.2fk", value / 1_000.0);

        return String.valueOf(value);
    }

    @NotNull
    public static String formatWithCurrency(long value) {
        String symbol = Config.CURRENCY_SYMBOL.get();
        if (symbol == null || symbol.isBlank()) symbol = "$";

        // Keep user-provided spacing if they include it (e.g. " zł").
        if (!symbol.isEmpty() && Character.isWhitespace(symbol.charAt(0))) {
            return format(value) + symbol;
        }

        return format(value) + " " + symbol;
    }

    /**
     * Formats a value as a Component with currency suffix.
     * Supports rendering the mod's coin glyph (\uE001) using the font defined in
     * assets/simpleeconomy/font/default.json.
     */
    @NotNull
    public static Component formatWithCurrencyComponent(long value) {
        MutableComponent amount = Component.literal(format(value));
        return amount.append(currencySuffixComponent());
    }

    @NotNull
    private static Component currencySuffixComponent() {
        if (Config.CURRENCY_USE_COIN_ICON.get()) {
            // The coin glyph is defined in assets/simpleeconomy/font/default.json as \uE001.
            return Component.literal(" \uE001").withStyle(style -> style.withFont(DEFAULT_CURRENCY_FONT));
        }

        String symbol = Config.CURRENCY_SYMBOL.get();
        if (symbol == null || symbol.isBlank()) symbol = "$";

        // If the symbol uses a private-use glyph (e.g. \uE001), render it with our font so it doesn't appear as boxes.
        // This is useful if you directly set currencySymbol to "\uE001" in the config.
        if (containsPrivateUse(symbol)) {
            if (!symbol.isEmpty() && Character.isWhitespace(symbol.charAt(0))) {
                return Component.literal(symbol).withStyle(style -> style.withFont(DEFAULT_CURRENCY_FONT));
            }

            return Component.literal(" " + symbol).withStyle(style -> style.withFont(DEFAULT_CURRENCY_FONT));
        }

        // Keep user-provided spacing if they include it (e.g. " zł").
        if (!symbol.isEmpty() && Character.isWhitespace(symbol.charAt(0))) {
            return Component.literal(symbol);
        }

        return Component.literal(" " + symbol);
    }

    private static boolean containsPrivateUse(@NotNull String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            // Basic Multilingual Plane Private Use Area: U+E000..U+F8FF
            if (c >= '\uE000' && c <= '\uF8FF') return true;
        }
        return false;
    }
}
