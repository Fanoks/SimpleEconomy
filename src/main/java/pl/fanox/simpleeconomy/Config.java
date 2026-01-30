package pl.fanox.simpleeconomy;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Mod config values. */
public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.ConfigValue<String> CURRENCY_SYMBOL = BUILDER
            .comment("Currency symbol suffix used in UI/commands (e.g. $, €, zł, ✦)")
            .translation("simpleeconomy.configuration.currencySymbol")
            .define("currencySymbol", "$");

    public static final ModConfigSpec.BooleanValue CURRENCY_USE_COIN_ICON = BUILDER
            .comment(
                    "If true, use the custom coin glyph from assets (simpleeconomy:font/default.json) instead of currencySymbol")
            .translation("simpleeconomy.configuration.currencyUseCoinIcon")
            .define("currencyUseCoinIcon", false);

    static final ModConfigSpec SPEC = BUILDER.build();
}
