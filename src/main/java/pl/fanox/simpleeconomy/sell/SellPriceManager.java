package pl.fanox.simpleeconomy.sell;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.loading.FMLPaths;
import org.jetbrains.annotations.NotNull;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Loads sell prices from config/simpleeconomy/sell_prices.json.
 *
 * Supported formats:
 *
 * 1) Unit prices (backwards-compatible):
 * {
 *   "minecraft:cobblestone": 1,
 *   "minecraft:diamond": 1000
 * }
 *
 * 2) Unit + bundle prices (stack pricing):
 * {
 *   "minecraft:potato": {
 *     "unit": 0,
 *     "bundles": [
 *       { "count": 64, "price": 10 }
 *     ]
 *   }
 * }
 */
public final class SellPriceManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final String FILE_NAME = "sell_prices.json";

    private static volatile boolean loaded;
    private static Map<ResourceLocation, PriceRule> prices = Map.of();
    private static volatile int loadedCount;

    public record SellResult(long totalPrice, int consumedCount) {
        public static final SellResult EMPTY = new SellResult(0L, 0);
    }

    private record BulkPrice(int count, long price) {}

    private record PriceRule(long unitPrice, @NotNull List<BulkPrice> bundles) {}

    private SellPriceManager() {}

    public static Path baseDir() {
        // Keep sell prices next to quests (not inside the quests folder).
        return FMLPaths.CONFIGDIR.get().resolve("simpleeconomy");
    }

    public static Path filePath() {
        return baseDir().resolve(FILE_NAME);
    }

    public static Path previousFilePathInQuestsFolder() {
        // Path used in 0.9.0 development builds after an earlier change.
        return baseDir().resolve("quests").resolve(FILE_NAME);
    }

    public static int getLoadedCount() {
        return loadedCount;
    }

    public static void ensureLoaded() {
        if (loaded) return;
        reload();
    }

    public static synchronized void reload() {
        Path baseDir = baseDir();
        Path file = filePath();
        Path previousFileInQuestsFolder = previousFilePathInQuestsFolder();

        try {
            Files.createDirectories(baseDir);

            // One-time migration: move config/simpleeconomy/quests/sell_prices.json back to config/simpleeconomy/sell_prices.json.
            if (!Files.exists(file) && Files.exists(previousFileInQuestsFolder)) {
                try {
                    Files.move(previousFileInQuestsFolder, file, StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException ignored) {
                    // If move fails (e.g., file is locked), fall back to copying.
                    try {
                        Files.copy(previousFileInQuestsFolder, file, StandardCopyOption.REPLACE_EXISTING);
                    } catch (IOException ignored2) {
                        // If even copy fails, just proceed with generation/reading at the new path.
                    }
                }
            }

            if (!Files.exists(file)) {
                writeGeneratedFile(file);
            }

            Map<ResourceLocation, PriceRule> out = new HashMap<>();

            try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                JsonElement root = com.google.gson.JsonParser.parseReader(reader);
                if (root != null && root.isJsonObject()) {
                    JsonObject obj = root.getAsJsonObject();
                    for (var e : obj.entrySet()) {
                        String key = e.getKey();
                        ResourceLocation id = ResourceLocation.tryParse(key);
                        if (id == null) continue;

                        JsonElement valueEl = e.getValue();
                        if (valueEl == null || valueEl.isJsonNull()) continue;

                        // Format 1: number = unit price
                        if (valueEl.isJsonPrimitive()) {
                            long unit;
                            try {
                                unit = valueEl.getAsLong();
                            } catch (Exception ignored) {
                                continue;
                            }
                            if (unit <= 0L) continue;
                            out.put(id, new PriceRule(unit, List.of()));
                            continue;
                        }

                        // Format 2: object = unit + bundle rules
                        if (valueEl.isJsonObject()) {
                            JsonObject ruleObj = valueEl.getAsJsonObject();

                            long unit = 0L;
                            if (ruleObj.has("unit")) {
                                try {
                                    unit = ruleObj.get("unit").getAsLong();
                                } catch (Exception ignored) {
                                    unit = 0L;
                                }
                            }

                            List<BulkPrice> bundles = new ArrayList<>();
                            if (ruleObj.has("bundles") && ruleObj.get("bundles").isJsonArray()) {
                                for (JsonElement bundleEl : ruleObj.getAsJsonArray("bundles")) {
                                    if (bundleEl == null || !bundleEl.isJsonObject()) continue;
                                    JsonObject bundleObj = bundleEl.getAsJsonObject();

                                    int count;
                                    long price;
                                    try {
                                        count = bundleObj.get("count").getAsInt();
                                        price = bundleObj.get("price").getAsLong();
                                    } catch (Exception ignored) {
                                        continue;
                                    }

                                    if (count <= 0) continue;
                                    if (price <= 0L) continue;
                                    bundles.add(new BulkPrice(count, price));
                                }
                            }

                            if (unit <= 0L && bundles.isEmpty()) continue;

                            // Large bundles first for deterministic calculation.
                            bundles.sort(Comparator.comparingInt(BulkPrice::count).reversed());
                            out.put(id, new PriceRule(Math.max(0L, unit), List.copyOf(bundles)));
                        }
                    }
                }
            }

            prices = Map.copyOf(out);
            loaded = true;
            loadedCount = prices.size();
        } catch (IOException e) {
            prices = Map.of();
            loaded = true;
            loadedCount = 0;
        }
    }

    /**
     * Generate a sell price file for (most) registered items.
     * @return number of entries written, or -1 if the file exists and overwrite=false.
     */
    public static synchronized int generate(boolean overwrite) {
        Path baseDir = baseDir();
        Path file = filePath();

        try {
            Files.createDirectories(baseDir);
            if (Files.exists(file) && !overwrite) {
                return -1;
            }

            int count = writeGeneratedFile(file);
            loaded = false;
            reload();
            return count;
        } catch (IOException e) {
            return 0;
        }
    }

    public static long getUnitPrice(@NotNull ItemStack stack) {
        if (stack.isEmpty()) return 0L;
        ensureLoaded();

        Item item = stack.getItem();
        ResourceLocation id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item);
        if (id == null) return 0L;
        PriceRule rule = prices.get(id);
        return rule == null ? 0L : rule.unitPrice();
    }

    /**
     * Calculates how much money a stack is worth and how many items would be consumed.
     *
     * Bundle rules are applied first (largest bundle size first), then any remaining items
     * are sold at unit price (if unit price is > 0).
     */
    public static @NotNull SellResult getSellResult(@NotNull ItemStack stack) {
        if (stack.isEmpty()) return SellResult.EMPTY;
        ensureLoaded();

        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (id == null) return SellResult.EMPTY;

        PriceRule rule = prices.get(id);
        if (rule == null) return SellResult.EMPTY;

        int remaining = stack.getCount();
        long total = 0L;
        int consumed = 0;

        for (BulkPrice bundle : rule.bundles()) {
            if (remaining < bundle.count()) continue;
            int times = remaining / bundle.count();
            if (times <= 0) continue;

            total += bundle.price() * (long) times;
            int used = bundle.count() * times;
            remaining -= used;
            consumed += used;
        }

        if (rule.unitPrice() > 0L && remaining > 0) {
            total += rule.unitPrice() * (long) remaining;
            consumed += remaining;
        }

        if (total <= 0L || consumed <= 0) return SellResult.EMPTY;
        return new SellResult(total, consumed);
    }

    public static long getTotalPrice(@NotNull ItemStack stack) {
        return getSellResult(stack).totalPrice();
    }

    /**
     * Write a large generated file with heuristic prices.
     * @return number of entries written
     */
    private static int writeGeneratedFile(@NotNull Path file) throws IOException {
        JsonObject obj = new JsonObject();

        Set<String> blacklist = defaultBlacklist();

        List<ResourceLocation> ids = new ArrayList<>();
        for (ResourceLocation id : BuiltInRegistries.ITEM.keySet()) {
            if (id == null) continue;
            if ("minecraft".equals(id.getNamespace()) && "air".equals(id.getPath())) continue;
            if (blacklist.contains(id.toString())) continue;
            if (id.getPath().endsWith("_spawn_egg")) continue;
            ids.add(id);
        }
        ids.sort(Comparator.comparing(ResourceLocation::toString));

        int count = 0;
        for (ResourceLocation id : ids) {
            long price = guessPrice(id);
            if (price <= 0L) continue;
            obj.addProperty(id.toString(), price);
            count++;
        }

        try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            writer.write(GSON.toJson(obj));
        }

        return count;
    }

    private static @NotNull Set<String> defaultBlacklist() {
        Set<String> out = new HashSet<>();

        // Unobtainable / admin-only / debug items
        out.add("minecraft:barrier");
        out.add("minecraft:command_block");
        out.add("minecraft:chain_command_block");
        out.add("minecraft:repeating_command_block");
        out.add("minecraft:structure_block");
        out.add("minecraft:structure_void");
        out.add("minecraft:jigsaw");
        out.add("minecraft:debug_stick");
        out.add("minecraft:light");
        out.add("minecraft:knowledge_book");

        return out;
    }

    private static long guessPrice(@NotNull ResourceLocation id) {
        String path = id.getPath();

        // Base price for "everything". Intentionally low.
        long base = 1L;

        // Material-based heuristics.
        if (path.contains("netherite")) base = 2000L;
        else if (path.contains("ancient_debris")) base = 800L;
        else if (path.contains("diamond")) base = 250L;
        else if (path.contains("emerald")) base = 200L;
        else if (path.contains("gold")) base = 20L;
        else if (path.contains("iron")) base = 10L;
        else if (path.contains("copper")) base = 5L;
        else if (path.contains("lapis")) base = 8L;
        else if (path.contains("redstone")) base = 2L;
        else if (path.contains("quartz")) base = 4L;
        else if (path.contains("amethyst")) base = 6L;
        else if (path.contains("coal")) base = 3L;

        // Common building resources.
        if (path.endsWith("_log") || path.endsWith("_stem") || path.endsWith("_hyphae")) base = 2L;
        if (path.endsWith("_planks")) base = 1L;

        // Food staples.
        if (path.equals("wheat")) base = 2L;
        if (path.equals("bread")) base = 6L;
        if (path.equals("carrot") || path.equals("potato")) base = 2L;

        // Forms.
        if (path.endsWith("_nugget")) base = Math.max(1L, base / 9L);
        if (path.endsWith("_block")) base = Math.max(1L, base * 9L);

        // Items that should remain expensive even with suffix rules.
        if (path.equals("netherite_scrap")) base = 600L;
        if (path.equals("netherite_ingot")) base = 2400L;

        // Avoid pricing some special items (keep them unsellable).
        if (path.equals("dragon_egg") || path.equals("elytra")) return 0L;

        return Math.max(1L, base);
    }
}
