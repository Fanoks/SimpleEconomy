package pl.fanox.simpleeconomy.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.client.ClientQuestData;
import pl.fanox.simpleeconomy.network.payload.client.QuestStatusPayload;
import pl.fanox.simpleeconomy.network.payload.server.RerollQuestPayload;
import pl.fanox.simpleeconomy.scoreboard.MoneyFormatter;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.List;

public class QuestsScreen extends Screen {
    private static final String KEY_TITLE = "gui.simpleeconomy.quests.title";
    private static final String KEY_LOADING = "gui.simpleeconomy.quests.loading";
    private static final String KEY_DISABLED = "gui.simpleeconomy.quests.disabled";
    private static final String KEY_RESET_IN = "gui.simpleeconomy.quests.reset_in";
    private static final String KEY_REROLLS_LEFT = "gui.simpleeconomy.quests.rerolls_left";
    private static final String KEY_CHANCES = "gui.simpleeconomy.quests.chances";
    private static final String KEY_BUTTON_REROLL = "gui.simpleeconomy.quests.button.reroll";

    private static final String KEY_RARITY_COMMON = "gui.simpleeconomy.quests.rarity.common";
    private static final String KEY_RARITY_RARE = "gui.simpleeconomy.quests.rarity.rare";
    private static final String KEY_RARITY_EPIC = "gui.simpleeconomy.quests.rarity.epic";

    private static final String TIME_QUEST_ID = "play_time";

    public QuestsScreen() {
        super(Component.translatable(KEY_TITLE));
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);

        int panelW = Math.min(320, width - 40);
        int panelH = Math.min(220, height - 40);
        int x0 = (width - panelW) / 2;
        int y0 = (height - panelH) / 2;

        g.fill(x0, y0, x0 + panelW, y0 + panelH, 0xCC101010);
        g.drawString(font, title, x0 + 10, y0 + 10, 0xFFFFFF);

        if (ClientQuestData.hasData() && ClientQuestData.isQuestsEnabled()) {
            Component rerolls = Component.translatable(KEY_REROLLS_LEFT, ClientQuestData.getRerollsLeft());
            g.drawString(font, rerolls, x0 + 10, y0 + 28, 0xB0B0B0);

            int[] perc = normalizedPercents(
                    ClientQuestData.getWeightCommon(),
                    ClientQuestData.getWeightRare(),
                    ClientQuestData.getWeightEpic()
            );
            Component chances = Component.translatable(KEY_CHANCES, perc[0], perc[1], perc[2]);
            g.drawString(font, chances, x0 + 10, y0 + 40, 0x909090);
        }

        if (!ClientQuestData.hasData()) {
            g.drawString(font, Component.translatable(KEY_LOADING), x0 + 10, y0 + 28, 0xCCCCCC);
            return;
        }

        if (!ClientQuestData.isQuestsEnabled()) {
            g.drawString(font, Component.translatable(KEY_DISABLED), x0 + 10, y0 + 28, 0xFF7777);
            return;
        }

        List<QuestStatusPayload.Entry> quests = ClientQuestData.getQuests();

        renderResetInfo(g, x0, y0, panelW);

        int listX = x0 + 10;
        int listY = y0 + 58;
        int rowH = 24;
        int maxRows = (panelH - 60) / rowH;

        for (int i = 0; i < Math.min(maxRows, quests.size()); i++) {
            renderQuestRow(g, listX, listY + i * rowH, panelW - 20, quests.get(i), mouseX, mouseY);
        }
    }

    private void renderResetInfo(@NotNull GuiGraphics g, int x0, int y0, int panelW) {
        long resetEpochMs = ClientQuestData.getResetEpochMs();
        long resetEveryMs = ClientQuestData.getResetEveryMs();
        if (resetEveryMs <= 0L || resetEpochMs <= 0L) return;

        long now = System.currentTimeMillis();
        long next = resetEpochMs + resetEveryMs;
        long remainingMs = Math.max(0L, next - now);

        String timeText = formatRemainingTime(remainingMs);
        Component info = Component.translatable(KEY_RESET_IN, timeText);
        int w = font.width(info);

        g.drawString(font, info, x0 + panelW - 10 - w, y0 + 10, 0xB0B0B0);
    }

    @NotNull
    private static String formatRemainingTime(long remainingMs) {
        long totalSeconds = Math.max(0L, remainingMs) / 1000L;

        long days = totalSeconds / 86_400L;
        long hours = (totalSeconds % 86_400L) / 3_600L;
        long minutes = (totalSeconds % 3_600L) / 60L;
        long seconds = totalSeconds % 60L;

        if (days > 0) {
            return String.format("%dd %02d:%02d:%02d", days, hours, minutes, seconds);
        }
        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        }
        return String.format("%d:%02d", minutes, seconds);
    }

    /** Returns normalized percentages for (common, rare, epic). */
    private static int[] normalizedPercents(int wCommon, int wRare, int wEpic) {
        int c = Math.max(0, wCommon);
        int r = Math.max(0, wRare);
        int e = Math.max(0, wEpic);

        int sum = c + r + e;
        if (sum <= 0) {
            return new int[] { 0, 0, 0 };
        }

        int pc = (int) Math.round((c * 100.0) / sum);
        int pr = (int) Math.round((r * 100.0) / sum);
        int pe = 100 - pc - pr;
        if (pe < 0) pe = 0;
        return new int[] { pc, pr, pe };
    }

    private void renderQuestRow(@NotNull GuiGraphics g, int x, int y, int w, @NotNull QuestStatusPayload.Entry e, int mouseX, int mouseY) {
        int rowH = 24;

        int frame = switch (e.rarityId()) {
            case "rare" -> 0xFF2A5ED6;
            case "epic" -> 0xFF8A2BE2;
            default -> 0xFF555555;
        };

        // Completed overrides rarity visuals.
        if (e.completed()) {
            frame = 0xFF2E8B57;
        }

        // Outer frame and inner background.
        g.fill(x - 2, y - 2, x + w + 2, y + rowH - 2, frame);
        g.fill(x - 1, y - 1, x + w + 1, y + rowH - 3, 0xAA101010);

        Component name = Component.translatable("quest.simpleeconomy." + e.questId());

        int barW = Math.min(140, w - 10);
        int barX = x;
        int barY = y + 12;
        int barH = 8;

        int target = Math.max(1, e.target());
        int progress = Math.max(0, e.progress());
        float ratio = Math.min(1.0f, (float) progress / (float) target);

        int bg = 0xFF2A2A2A;
        int fg = e.completed() ? 0xFF55FF55 : 0xFF4AA3FF;

        Component rarityLabel = switch (e.rarityId()) {
            case "rare" -> Component.translatable(KEY_RARITY_RARE);
            case "epic" -> Component.translatable(KEY_RARITY_EPIC);
            default -> Component.translatable(KEY_RARITY_COMMON);
        };

        String prefix = switch (e.rarityId()) {
            case "rare" -> "[R]";
            case "epic" -> "[E]";
            default -> "[C]";
        };

        int prefixColor = switch (e.rarityId()) {
            case "rare" -> 0xFF79AFFF;
            case "epic" -> 0xFFD18BFF;
            default -> 0xFFB0B0B0;
        };

        if (e.completed()) {
            prefix = "[✓]";
            prefixColor = 0xFF55FF55;
        }

        g.drawString(font, Component.literal(prefix), x, y, prefixColor);
        int nameX = x + font.width(prefix) + 4;
        g.drawString(font, name, nameX, y, 0xFFFFFF);

        g.fill(barX, barY, barX + barW, barY + barH, bg);
        g.fill(barX, barY, barX + (int) (barW * ratio), barY + barH, fg);

        String progressText = progress + "/" + target;
        g.drawString(font, Component.literal(progressText), barX + barW + 6, y + 10, 0xB0B0B0);

        Component reward = MoneyFormatter.formatWithCurrencyComponent(e.reward());

        boolean canReroll = ClientQuestData.getRerollsLeft() > 0 && !e.completed() && !TIME_QUEST_ID.equals(e.questId());
        Component rerollLabel = Component.translatable(KEY_BUTTON_REROLL);
        int rerollW = font.width(rerollLabel);

        int rerollX = x + w - rerollW;
        int rewardX = rerollX - 8 - font.width(reward);

        g.drawString(font, reward, rewardX, y + 10, 0xFFD080);

        int rerollColor = canReroll ? 0x55FF55 : 0x777777;
        g.drawString(font, rerollLabel, rerollX, y + 10, rerollColor);

        // Hover highlight
        if (canReroll && mouseX >= rerollX - 2 && mouseX <= rerollX + rerollW + 2 && mouseY >= y + 8 && mouseY <= y + 18) {
            g.fill(rerollX - 2, y + 8, rerollX + rerollW + 2, y + 18, 0x2022FF22);
            g.drawString(font, rerollLabel, rerollX, y + 10, 0xFFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);
        if (!ClientQuestData.hasData()) return super.mouseClicked(mouseX, mouseY, button);
        if (!ClientQuestData.isQuestsEnabled()) return super.mouseClicked(mouseX, mouseY, button);

        int panelW = Math.min(320, width - 40);
        int panelH = Math.min(220, height - 40);
        int x0 = (width - panelW) / 2;
        int y0 = (height - panelH) / 2;

        int listX = x0 + 10;
        int listY = y0 + 58;
        int rowH = 24;
        int maxRows = (panelH - 60) / rowH;

        List<QuestStatusPayload.Entry> quests = ClientQuestData.getQuests();
        int rows = Math.min(maxRows, quests.size());
        if (rows <= 0) return super.mouseClicked(mouseX, mouseY, button);

        for (int i = 0; i < rows; i++) {
            int rowTop = listY + i * rowH;
            int rowW = panelW - 20;
            QuestStatusPayload.Entry e = quests.get(i);

            if (TIME_QUEST_ID.equals(e.questId())) continue;

            boolean canReroll = ClientQuestData.getRerollsLeft() > 0 && !e.completed();
            if (!canReroll) continue;

            Component rerollLabel = Component.translatable(KEY_BUTTON_REROLL);
            int rerollW = font.width(rerollLabel);
            int rerollX = listX + rowW - rerollW;

            if (mouseX >= rerollX - 2 && mouseX <= rerollX + rerollW + 2 && mouseY >= rowTop + 8 && mouseY <= rowTop + 18) {
                Minecraft mc = Minecraft.getInstance();
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                PacketDistributor.sendToServer(new RerollQuestPayload(e.questId()));
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        Minecraft mc = Minecraft.getInstance();
        super.onClose();
        if (mc.player != null) {
            // no-op (placeholder for future)
        }
    }
}
