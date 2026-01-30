package pl.fanox.simpleeconomy.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.menu.SellChestMenu;
import pl.fanox.simpleeconomy.scoreboard.MoneyFormatter;
import pl.fanox.simpleeconomy.sell.SellPriceManager;

import java.util.ArrayList;
import java.util.List;

public class SellChestScreen extends AbstractContainerScreen<SellChestMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.withDefaultNamespace("textures/gui/container/generic_54.png");
    private static final int ROWS = 3;

    private static final String KEY_TITLE = "gui.simpleeconomy.sellchest.title";
    private static final String KEY_BUTTON_SELL = "gui.simpleeconomy.sellchest.sell";
    private static final String KEY_BUTTON_HINT = "gui.simpleeconomy.sellchest.hint";
    private static final String KEY_TOTAL = "gui.simpleeconomy.sellchest.total";
    private static final String KEY_WORTH = "gui.simpleeconomy.sellchest.worth";

    private Button sellButton;

    public SellChestScreen(SellChestMenu menu, Inventory inv, Component title) {
        super(menu, inv, Component.translatable(KEY_TITLE));
        this.imageWidth = 176;
        this.imageHeight = 114 + ROWS * 18;
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    protected void init() {
        super.init();
        sellButton = Button.builder(Component.translatable(KEY_BUTTON_SELL), b -> {
                    if (minecraft == null || minecraft.gameMode == null) return;
                    minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 0);
                })
                .tooltip(Tooltip.create(Component.translatable(KEY_BUTTON_HINT)))
                .bounds(leftPos + imageWidth - 60, topPos + 4, 52, 20)
                .build();
        addRenderableWidget(sellButton);
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        int topHeight = 17 + ROWS * 18;
        g.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, topHeight);
        g.blit(TEXTURE, leftPos, topPos + topHeight, 0, 126, imageWidth, 96);

        long total = getTotalValue();
        Component totalText = Component.translatable(KEY_TOTAL, MoneyFormatter.formatWithCurrencyComponent(total));
        g.drawString(font, totalText, leftPos + imageWidth - 8 - font.width(totalText), topPos + 6, 0x404040, false);

        if (sellButton != null) {
            sellButton.active = total > 0L;
        }
    }

    private long getTotalValue() {
        long total = 0L;
        for (int i = 0; i < SellChestMenu.STORAGE_SIZE; i++) {
            var stack = menu.slots.get(i).getItem();
            if (stack.isEmpty()) continue;
            total += SellPriceManager.getTotalPrice(stack);
        }
        return total;
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);
        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    protected void renderTooltip(@NotNull GuiGraphics g, int mouseX, int mouseY) {
        super.renderTooltip(g, mouseX, mouseY);

        if (hoveredSlot == null || !hoveredSlot.hasItem() || minecraft == null) return;

        var stack = hoveredSlot.getItem();
        long worth = SellPriceManager.getTotalPrice(stack);
        if (worth <= 0L) return;
        List<Component> tooltip = new ArrayList<>(getTooltipFromItem(minecraft, stack));
        tooltip.add(Component.translatable(KEY_WORTH, MoneyFormatter.formatWithCurrencyComponent(worth)));
        g.renderTooltip(font, tooltip, stack.getTooltipImage(), mouseX, mouseY);
    }
}
