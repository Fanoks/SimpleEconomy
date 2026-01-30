package pl.fanox.simpleeconomy;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Server-side config for quests / earning mechanics. */
public final class ServerConfig {
    private ServerConfig() {}

        private static final boolean DEFAULT_QUESTS_ENABLED = true;
        private static final int DEFAULT_QUESTS_RESET_MINUTES = 1440;
        private static final int DEFAULT_QUESTS_REROLLS_PER_RESET = 2;
        private static final int DEFAULT_QUESTS_WEIGHT_COMMON = 70;
        private static final int DEFAULT_QUESTS_WEIGHT_RARE = 25;
        private static final int DEFAULT_QUESTS_WEIGHT_EPIC = 5;
        private static final boolean DEFAULT_QUESTS_LOAD_FROM_CONFIG_FOLDER = false;
        private static final boolean DEFAULT_QUESTS_CONFIG_FOLDER_AUTO_COPY_DEFAULTS = true;

        private static final boolean DEFAULT_COIN_DEPOSIT_RATE_LIMIT_ENABLED = true;
        private static final int DEFAULT_COIN_DEPOSIT_MAX_PER_MINUTE = 2000;
        private static final boolean DEFAULT_COIN_DEPOSIT_AUDIT_ENABLED = true;
        private static final int DEFAULT_COIN_DEPOSIT_AUDIT_MIN_AMOUNT = 500;

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue QUESTS_ENABLED = BUILDER
            .comment("If true, players can earn money from server quests")
            .translation("simpleeconomy.configuration.questsEnabled")
            .define("questsEnabled", DEFAULT_QUESTS_ENABLED);

    public static final ModConfigSpec.IntValue QUESTS_RESET_MINUTES = BUILDER
            .comment("How often quest progress resets for everyone (in minutes)")
            .translation("simpleeconomy.configuration.questsResetMinutes")
            .defineInRange("questsResetMinutes", DEFAULT_QUESTS_RESET_MINUTES, 1, 60 * 24 * 365);

    public static final ModConfigSpec.IntValue QUESTS_REROLLS_PER_RESET = BUILDER
            .comment("How many times each player can reroll (redraw) a quest per reset window")
            .translation("simpleeconomy.configuration.questsRerollsPerReset")
            .defineInRange("questsRerollsPerReset", DEFAULT_QUESTS_REROLLS_PER_RESET, 0, 1000);

    public static final ModConfigSpec.IntValue QUESTS_WEIGHT_COMMON = BUILDER
            .comment("Weight for selecting COMMON quests (higher = more frequent)")
            .translation("simpleeconomy.configuration.questsWeightCommon")
            .defineInRange("questsWeightCommon", DEFAULT_QUESTS_WEIGHT_COMMON, 0, 10_000);

    public static final ModConfigSpec.IntValue QUESTS_WEIGHT_RARE = BUILDER
            .comment("Weight for selecting RARE quests (higher = more frequent)")
            .translation("simpleeconomy.configuration.questsWeightRare")
            .defineInRange("questsWeightRare", DEFAULT_QUESTS_WEIGHT_RARE, 0, 10_000);

    public static final ModConfigSpec.IntValue QUESTS_WEIGHT_EPIC = BUILDER
            .comment("Weight for selecting EPIC quests (higher = more frequent)")
            .translation("simpleeconomy.configuration.questsWeightEpic")
            .defineInRange("questsWeightEpic", DEFAULT_QUESTS_WEIGHT_EPIC, 0, 10_000);

    public static final ModConfigSpec.BooleanValue QUESTS_LOAD_FROM_CONFIG_FOLDER = BUILDER
            .comment("If true, quests and quest pools are loaded from config/simpleeconomy/ (server disk) instead of datapacks")
            .translation("simpleeconomy.configuration.questsLoadFromConfigFolder")
            .define("questsLoadFromConfigFolder", DEFAULT_QUESTS_LOAD_FROM_CONFIG_FOLDER);

    public static final ModConfigSpec.BooleanValue QUESTS_CONFIG_FOLDER_AUTO_COPY_DEFAULTS = BUILDER
            .comment("If true and questsLoadFromConfigFolder=true, the mod will auto-copy built-in quest JSON to config/simpleeconomy/ when those folders are empty")
            .translation("simpleeconomy.configuration.questsConfigFolderAutoCopyDefaults")
            .define("questsConfigFolderAutoCopyDefaults", DEFAULT_QUESTS_CONFIG_FOLDER_AUTO_COPY_DEFAULTS);

    public static final ModConfigSpec.BooleanValue COIN_DEPOSIT_RATE_LIMIT_ENABLED = BUILDER
            .comment("If true, coin deposits are rate-limited to mitigate duping/fraud")
            .translation("simpleeconomy.configuration.coinDepositRateLimitEnabled")
            .define("coinDepositRateLimitEnabled", DEFAULT_COIN_DEPOSIT_RATE_LIMIT_ENABLED);

    public static final ModConfigSpec.IntValue COIN_DEPOSIT_MAX_PER_MINUTE = BUILDER
            .comment("Maximum amount of coins a player can deposit per minute")
            .translation("simpleeconomy.configuration.coinDepositMaxPerMinute")
            .defineInRange("coinDepositMaxPerMinute", DEFAULT_COIN_DEPOSIT_MAX_PER_MINUTE, 0, 1_000_000);

    public static final ModConfigSpec.BooleanValue COIN_DEPOSIT_AUDIT_ENABLED = BUILDER
            .comment("If true, logs large coin deposits and denied attempts to the server log")
            .translation("simpleeconomy.configuration.coinDepositAuditEnabled")
            .define("coinDepositAuditEnabled", DEFAULT_COIN_DEPOSIT_AUDIT_ENABLED);

    public static final ModConfigSpec.IntValue COIN_DEPOSIT_AUDIT_MIN_AMOUNT = BUILDER
            .comment("Only deposits >= this amount will be logged (denied attempts are always logged when audit is enabled)")
            .translation("simpleeconomy.configuration.coinDepositAuditMinAmount")
            .defineInRange("coinDepositAuditMinAmount", DEFAULT_COIN_DEPOSIT_AUDIT_MIN_AMOUNT, 0, 1_000_000);

    public static final ModConfigSpec SPEC = BUILDER.build();

        /**
         * Server config values are loaded per-world. During very early lifecycle phases (e.g. datapack reload while
         * creating/loading a world), accessing the raw config values can throw:
         * "Cannot get config value before config is loaded".
         *
         * These helpers provide safe access with sensible defaults until the server config is available.
         */
        public static boolean questsEnabled() {
                try {
                        return QUESTS_ENABLED.get();
                } catch (IllegalStateException ex) {
                        return DEFAULT_QUESTS_ENABLED;
                }
        }

        public static int questsResetMinutes() {
                try {
                        return QUESTS_RESET_MINUTES.getAsInt();
                } catch (IllegalStateException ex) {
                        return DEFAULT_QUESTS_RESET_MINUTES;
                }
        }

        public static int questsRerollsPerReset() {
                try {
                        return QUESTS_REROLLS_PER_RESET.getAsInt();
                } catch (IllegalStateException ex) {
                        return DEFAULT_QUESTS_REROLLS_PER_RESET;
                }
        }

        public static int questsWeightCommon() {
                try {
                        return QUESTS_WEIGHT_COMMON.getAsInt();
                } catch (IllegalStateException ex) {
                        return DEFAULT_QUESTS_WEIGHT_COMMON;
                }
        }

        public static int questsWeightRare() {
                try {
                        return QUESTS_WEIGHT_RARE.getAsInt();
                } catch (IllegalStateException ex) {
                        return DEFAULT_QUESTS_WEIGHT_RARE;
                }
        }

        public static int questsWeightEpic() {
                try {
                        return QUESTS_WEIGHT_EPIC.getAsInt();
                } catch (IllegalStateException ex) {
                        return DEFAULT_QUESTS_WEIGHT_EPIC;
                }
        }

        public static boolean questsLoadFromConfigFolder() {
                try {
                        return QUESTS_LOAD_FROM_CONFIG_FOLDER.get();
                } catch (IllegalStateException ex) {
                        return DEFAULT_QUESTS_LOAD_FROM_CONFIG_FOLDER;
                }
        }

        public static boolean questsConfigFolderAutoCopyDefaults() {
                try {
                        return QUESTS_CONFIG_FOLDER_AUTO_COPY_DEFAULTS.get();
                } catch (IllegalStateException ex) {
                        return DEFAULT_QUESTS_CONFIG_FOLDER_AUTO_COPY_DEFAULTS;
                }
        }

        public static boolean coinDepositRateLimitEnabled() {
                try {
                        return COIN_DEPOSIT_RATE_LIMIT_ENABLED.get();
                } catch (IllegalStateException ex) {
                        return DEFAULT_COIN_DEPOSIT_RATE_LIMIT_ENABLED;
                }
        }

        public static int coinDepositMaxPerMinute() {
                try {
                        return COIN_DEPOSIT_MAX_PER_MINUTE.getAsInt();
                } catch (IllegalStateException ex) {
                        return DEFAULT_COIN_DEPOSIT_MAX_PER_MINUTE;
                }
        }

        public static boolean coinDepositAuditEnabled() {
                try {
                        return COIN_DEPOSIT_AUDIT_ENABLED.get();
                } catch (IllegalStateException ex) {
                        return DEFAULT_COIN_DEPOSIT_AUDIT_ENABLED;
                }
        }

        public static int coinDepositAuditMinAmount() {
                try {
                        return COIN_DEPOSIT_AUDIT_MIN_AMOUNT.getAsInt();
                } catch (IllegalStateException ex) {
                        return DEFAULT_COIN_DEPOSIT_AUDIT_MIN_AMOUNT;
                }
        }
}
