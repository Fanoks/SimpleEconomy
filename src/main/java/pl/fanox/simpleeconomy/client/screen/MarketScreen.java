package pl.fanox.simpleeconomy.client.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.sounds.SoundEvents;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.client.ClientEconomyData;
import pl.fanox.simpleeconomy.menu.MarketMenu;
import pl.fanox.simpleeconomy.scoreboard.MoneyFormatter;
import pl.fanox.simpleeconomy.SimpleEconomy;

import java.util.List;

public class MarketScreen extends AbstractContainerScreen<MarketMenu> {
    private static final int GUI_WIDTH = 320;
    private static final int GUI_HEIGHT = 166;

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            SimpleEconomy.MOD_ID,
            "textures/gui/market.png"
    );

    private static final int OFFER_ROWS = 6;

    // Side panel (right of offer slots)
    private static final int PANEL_X = 206;
    private static final int PANEL_Y = 18;
    private static final int PANEL_ROW_H = 18;

    private static final int BUTTON_W = 18;
    private static final int BUTTON_H = 10;

    private static final int PRICE_X = 0;
    private static final int MINUS_X = 44;
    private static final int PLUS_X = 70;
    private static final int BUY_X = 44;

    private static final String KEY_PANEL_OWNER = "gui.simpleeconomy.market.panel.owner";
    private static final String KEY_PANEL_CLIENT = "gui.simpleeconomy.market.panel.client";
    private static final String KEY_SERVER_SHOP = "gui.simpleeconomy.market.server_shop";
    private static final String KEY_HINT_MULTIPLIER = "gui.simpleeconomy.market.hint.multiplier";
    private static final String KEY_BUTTON_MINUS = "gui.simpleeconomy.market.button.minus";
    private static final String KEY_BUTTON_PLUS = "gui.simpleeconomy.market.button.plus";
    private static final String KEY_BUTTON_BUY = "gui.simpleeconomy.market.button.buy";
    private static final String KEY_TOOLTIP_MINUS = "gui.simpleeconomy.market.tooltip.minus";
    private static final String KEY_TOOLTIP_PLUS = "gui.simpleeconomy.market.tooltip.plus";
    private static final String KEY_TOOLTIP_BUY = "gui.simpleeconomy.market.tooltip.buy";
    private static final String KEY_TOOLTIP_BUY_HINT = "gui.simpleeconomy.market.tooltip.buy.hint";
    private static final String KEY_TOOLTIP_BUY_HINT_NOT_ENOUGH = "gui.simpleeconomy.market.tooltip.buy.hint.not_enough";
    private static final String KEY_LABEL_STORAGE = "gui.simpleeconomy.market.label.storage";

    private final boolean owner;
    private boolean warnedMissingMarket;

    public MarketScreen(MarketMenu menu, Inventory inv, Component title) {
        super(menu, inv, title);
        this.owner = menu.isOwner();

        // MarketMenu is laid out for a wider custom GUI.
        this.imageWidth = GUI_WIDTH;
        this.imageHeight = GUI_HEIGHT;
    }

    @Override
    protected void containerTick() {
        super.containerTick();

        // If the client can't resolve the block entity for this menu,
        // show a localized warning once and close the container.
        if (menu.getMarket() == null && minecraft != null && minecraft.player != null) {
            if (!warnedMissingMarket) {
                warnedMissingMarket = true;
                minecraft.player.displayClientMessage(
                        Component.translatable("message.simpleeconomy.market.missing"),
                        true
                );
            }
            minecraft.player.closeContainer();
        }
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partial, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;

        // Draw textured background instead of a solid panel.
        g.blit(TEXTURE, x, y, 0, 0, imageWidth, imageHeight, GUI_WIDTH, GUI_HEIGHT);

        renderStorageLabel(g);
        renderPanel(g);
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);
        // Vanilla slot tooltips (item name, etc.).
        renderTooltip(g, mouseX, mouseY);
        // Draw our custom tooltips last so they are visible above slots/widgets.
        renderOverlayTooltip(g, mouseX, mouseY);
    }

    private void renderStorageLabel(@NotNull GuiGraphics g) {
        // Storage slots start at (8, 18) in menu coordinates.
        g.drawString(
                font,
                Component.translatable(KEY_LABEL_STORAGE),
                leftPos + 80,
                topPos + 6,
                0xFFFFFF
        );
    }

    private int rowY(@NotNull Slot offerSlot) {
        return topPos + offerSlot.y + 4;
    }

    private int buyButtonWidthPx() {
        // Used for hover + click hitbox. Includes a tiny padding.
        return font.width(Component.translatable(KEY_BUTTON_BUY)) + 2;
    }

    private boolean renderOverlayTooltip(@NotNull GuiGraphics g, int mouseX, int mouseY) {
        int x = leftPos + PANEL_X;

        if (owner) {
            int multi = currentMultiplier();
            FormattedCharSequence multiHint = Component
                .translatable(KEY_HINT_MULTIPLIER)
                    .getVisualOrderText();

            for (int i = 0; i < OFFER_ROWS; i++) {
                Slot offerSlot = menu.slots.get(i);
            int rowY = rowY(offerSlot);

            if (isHover(mouseX, mouseY, x + MINUS_X - 1, rowY - 1, BUTTON_W, BUTTON_H)) {
                    g.renderTooltip(
                            font,
                            List.of(
                        Component.translatable(KEY_TOOLTIP_MINUS, multi).getVisualOrderText(),
                                    multiHint
                            ),
                            mouseX,
                            mouseY
                    );
                    return true;
                }

            if (isHover(mouseX, mouseY, x + PLUS_X - 1, rowY - 1, BUTTON_W, BUTTON_H)) {
                    g.renderTooltip(
                            font,
                            List.of(
                        Component.translatable(KEY_TOOLTIP_PLUS, multi).getVisualOrderText(),
                                    multiHint
                            ),
                            mouseX,
                            mouseY
                    );
                    return true;
                }
            }

            return false;
        }

        // client
        int buyW = buyButtonWidthPx();
        for (int i = 0; i < OFFER_ROWS; i++) {
            Slot offerSlot = menu.slots.get(i);
            int rowY = rowY(offerSlot);

            if (!isHover(mouseX, mouseY, x + BUY_X - 1, rowY - 1, buyW, BUTTON_H)) continue;

            int price = menu.getPrice(i);
            boolean canAfford = ClientEconomyData.getBalance() >= price;
            FormattedCharSequence hint = Component
                .translatable(canAfford ? KEY_TOOLTIP_BUY_HINT : KEY_TOOLTIP_BUY_HINT_NOT_ENOUGH)
                .getVisualOrderText();

            g.renderTooltip(
                    font,
                    List.of(
                            Component.translatable(
                        KEY_TOOLTIP_BUY,
                                    MoneyFormatter.formatWithCurrencyComponent(price)
                    ).getVisualOrderText(),
                    hint
                    ),
                    mouseX,
                    mouseY
            );
            return true;
        }

        return false;
    }

    private int currentMultiplier() {
        if (hasControlDown()) return 100;
        if (hasShiftDown()) return 10;
        return 1;
    }

    private void renderPanel(GuiGraphics g) {
        int x = leftPos + PANEL_X;
        int y = topPos + PANEL_Y;

        Component minusLabel = Component.translatable(KEY_BUTTON_MINUS);
        Component plusLabel = Component.translatable(KEY_BUTTON_PLUS);
        Component buyLabel = Component.translatable(KEY_BUTTON_BUY);

        g.drawString(
            font,
            Component.translatable(owner ? KEY_PANEL_OWNER : KEY_PANEL_CLIENT),
            x,
            y - 12,
            0xFFFFFF
        );

        if (menu.isServerShop()) {
            g.drawString(
                    font,
                    Component.translatable(KEY_SERVER_SHOP),
                    x,
                    y - 2,
                    0xFFD080
            );
        }
        if (owner) {
            g.drawString(
                font,
                Component.translatable(KEY_HINT_MULTIPLIER),
                x,
                y + 6 * PANEL_ROW_H + 4,
                0xFFFFFF
            );
        }

        for (int i = 0; i < OFFER_ROWS; i++) {
            Slot offerSlot = menu.slots.get(i);
            int rowY = rowY(offerSlot);
            int price = menu.getPrice(i);

            g.drawString(font, MoneyFormatter.formatWithCurrencyComponent(price), x + PRICE_X, rowY, 0xFFFFFF);

            if (owner) {
                g.drawString(font, minusLabel, x + MINUS_X, rowY, 0xFFAAAA);
                g.drawString(font, plusLabel, x + PLUS_X, rowY, 0xAAFFAA);
            } else {
                boolean canAfford = ClientEconomyData.getBalance() >= price;
                int color = canAfford ? 0x55FF55 : 0x808080;
                g.drawString(font, buyLabel, x + BUY_X, rowY, color);
            }
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        // Only LMB is used for our custom controls.
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        // Handle clicks on the custom UI overlays (price controls / buy button).
        if (owner) {
            if (handleOwnerClicks(mouseX, mouseY)) return true;
        } else {
            if (handleClientClicks(mouseX, mouseY)) return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean handleOwnerClicks(double mouseX, double mouseY) {
        if (minecraft == null || minecraft.gameMode == null) return false;

        int x = leftPos + PANEL_X;

        for (int i = 0; i < OFFER_ROWS; i++) {
            Slot offerSlot = menu.slots.get(i);
            int rowY = rowY(offerSlot);

            int multi = currentMultiplier();

            // Click '-' or '+'
            if (isHover(mouseX, mouseY, x + MINUS_X - 1, rowY - 1, BUTTON_W, BUTTON_H)) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                int action = (multi == 1) ? 3 : (multi == 10) ? 4 : 5;
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 1000 + i * 100 + action);
                return true;
            }

            if (isHover(mouseX, mouseY, x + PLUS_X - 1, rowY - 1, BUTTON_W, BUTTON_H)) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                int action = (multi == 1) ? 0 : (multi == 10) ? 1 : 2;
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 1000 + i * 100 + action);
                return true;
            }
        }

        return false;
    }

    private boolean handleClientClicks(double mouseX, double mouseY) {
        if (minecraft == null || minecraft.gameMode == null) return false;

        int x = leftPos + PANEL_X;

        int buyW = buyButtonWidthPx();

        for (int i = 0; i < OFFER_ROWS; i++) {
            Slot offerSlot = menu.slots.get(i);
            int rowY = rowY(offerSlot);

            // Click area is the BUY label (localized).
            if (!isHover(mouseX, mouseY, x + BUY_X - 1, rowY - 1, buyW, BUTTON_H)) continue;

            int price = menu.getPrice(i);
            if (ClientEconomyData.getBalance() < price) {
                // Consume the click: button is visually disabled.
                return true;
            }

            // New encoding: offer*100 + 9
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, 1000 + i * 100 + 9);
            return true;
        }

        return false;
    }

    private boolean isHover(double mouseX, double mouseY, int baseX, int baseY, int width, int height) {
        return mouseX >= baseX && mouseX < baseX + width && mouseY >= baseY && mouseY < baseY + height;
    }
}
