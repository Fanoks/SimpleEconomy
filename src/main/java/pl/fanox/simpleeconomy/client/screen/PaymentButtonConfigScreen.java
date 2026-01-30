package pl.fanox.simpleeconomy.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import pl.fanox.simpleeconomy.block.entity.PaymentButtonBlockEntity;
import pl.fanox.simpleeconomy.menu.PaymentButtonMenu;
import pl.fanox.simpleeconomy.network.payload.server.ConfigurePaymentButtonPayload;
import pl.fanox.simpleeconomy.scoreboard.MoneyFormatter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public class PaymentButtonConfigScreen extends AbstractContainerScreen<PaymentButtonMenu> {
    private static final String KEY_TITLE = "gui.simpleeconomy.paybutton.config.title";
    private static final String KEY_TARGET = "gui.simpleeconomy.paybutton.config.target";
    private static final String KEY_AMOUNT = "gui.simpleeconomy.paybutton.config.amount";
    private static final String KEY_LABEL = "gui.simpleeconomy.paybutton.config.label";
    private static final String KEY_SAVE = "gui.simpleeconomy.paybutton.config.save";
    private static final String KEY_OWNER = "gui.simpleeconomy.paybutton.config.owner";
    private static final String KEY_PREVIEW = "gui.simpleeconomy.paybutton.config.preview";
    private static final String KEY_NOT_OWNER = "command.simpleeconomy.paybutton.not_owner";

    private static final int PANEL_W = 220;
    private static final int PANEL_H = 150;

    private EditBox amountBox;
    private EditBox labelBox;

    private Button prevTarget;
    private Button nextTarget;
    private Button save;

    private List<PlayerInfo> onlinePlayers = List.of();
    /** Selection index: 0 = Server, 1..N = onlinePlayers[selection-1], -1 = none. */
    private int targetIndex = -1;

    public PaymentButtonConfigScreen(PaymentButtonMenu menu, Inventory inv, Component title) {
        super(menu, inv, Component.translatable(KEY_TITLE));
        this.imageWidth = PANEL_W;
        this.imageHeight = PANEL_H;
    }

    @Override
    protected void init() {
        super.init();

        refreshOnlinePlayers();

        int x0 = leftPos;
        int y0 = topPos;

        int row1Y = y0 + 22;
        int row2Y = y0 + 46;
        int row3Y = y0 + 70;

        // Target cycle buttons
        prevTarget = Button.builder(Component.literal("<"), b -> cycleTarget(-1))
                .bounds(x0 + 10, row1Y, 20, 20)
                .build();
        nextTarget = Button.builder(Component.literal(">"), b -> cycleTarget(1))
                .bounds(x0 + PANEL_W - 30, row1Y, 20, 20)
                .build();
        addRenderableWidget(prevTarget);
        addRenderableWidget(nextTarget);

        // Amount
        amountBox = new EditBox(font, x0 + 70, row2Y, PANEL_W - 80, 20, Component.translatable(KEY_AMOUNT));
        amountBox.setMaxLength(18);
        amountBox.setValue(defaultAmountText());
        amountBox.setFilter(s -> s.isEmpty() || s.chars().allMatch(Character::isDigit));
        addRenderableWidget(amountBox);

        // Label
        labelBox = new EditBox(font, x0 + 70, row3Y, PANEL_W - 80, 20, Component.translatable(KEY_LABEL));
        labelBox.setMaxLength(64);
        labelBox.setValue(defaultLabelText());
        addRenderableWidget(labelBox);

        // Save
        save = Button.builder(Component.translatable(KEY_SAVE), b -> onSave())
                .bounds(x0 + PANEL_W - 60, y0 + PANEL_H - 24, 50, 20)
                .build();
        addRenderableWidget(save);

        // Initial target selection based on current block entity value.
        PaymentButtonBlockEntity be = getPayButton();
        if (be != null && be.getTarget() != null) {
            setTargetByUuid(be.getTarget());
        }

        updateEnabledState();
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        // Minimal dark panel.
        g.fill(leftPos, topPos, leftPos + PANEL_W, topPos + PANEL_H, 0xCC101010);
    }

    @Override
    public void render(@NotNull GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g, mouseX, mouseY, partialTick);
        super.render(g, mouseX, mouseY, partialTick);

        int x0 = leftPos;
        int y0 = topPos;

        g.drawString(font, Component.translatable(KEY_TITLE), x0 + 10, y0 + 8, 0xFFFFFF);

        // Labels
        g.drawString(font, Component.translatable(KEY_TARGET), x0 + 35, y0 + 28, 0xB0B0B0);
        g.drawString(font, Component.translatable(KEY_AMOUNT), x0 + 10, y0 + 52, 0xB0B0B0);
        g.drawString(font, Component.translatable(KEY_LABEL), x0 + 10, y0 + 76, 0xB0B0B0);

        // Owner
        g.drawString(font, Component.translatable(KEY_OWNER, ownerLabel()), x0 + 10, y0 + 102, 0x909090);

        // Live preview (what players will see above the block)
        g.drawString(font, Component.translatable(KEY_PREVIEW), x0 + 10, y0 + 114, 0xB0B0B0);
        g.drawString(font, previewLine1(), x0 + 10, y0 + 126, 0xFFFFFF);
        g.drawString(font, previewLine2(), x0 + 10, y0 + 138, 0xFFD080);

        // Target name (stored/current)
        Component targetText = currentSelectedTargetLabel();
        int w = font.width(targetText);
        int cx = x0 + (PANEL_W / 2) - (w / 2);
        g.drawString(font, targetText, cx, y0 + 28, 0xFFFFFF);

        if (!canEdit()) {
            g.drawCenteredString(font, Component.translatable(KEY_NOT_OWNER), x0 + PANEL_W / 2, y0 + PANEL_H - 12, 0xFF7777);
        }

        renderTooltip(g, mouseX, mouseY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (amountBox.keyPressed(keyCode, scanCode, modifiers) || amountBox.canConsumeInput()) return true;
        if (labelBox.keyPressed(keyCode, scanCode, modifiers) || labelBox.canConsumeInput()) return true;
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (amountBox.charTyped(codePoint, modifiers)) return true;
        if (labelBox.charTyped(codePoint, modifiers)) return true;
        return super.charTyped(codePoint, modifiers);
    }

    private void onSave() {
        if (!canEdit()) {
            return;
        }

        long amount = parseAmount(amountBox.getValue());
        String label = labelBox.getValue();

        boolean hasTarget = targetIndex == 0 || (targetIndex > 0 && targetIndex <= onlinePlayers.size());
        UUID targetUuid;
        if (!hasTarget) {
            targetUuid = new UUID(0L, 0L);
        } else if (targetIndex == 0) {
            targetUuid = PaymentButtonBlockEntity.ZERO_UUID;
        } else {
            targetUuid = onlinePlayers.get(targetIndex - 1).getProfile().getId();
        }

        PacketDistributor.sendToServer(new ConfigurePaymentButtonPayload(menu.getPos(), hasTarget, targetUuid, amount, label));

        // Close screen; server will sync BE update.
        onClose();
    }

    private static long parseAmount(@Nullable String text) {
        if (text == null) return 0L;
        String t = text.trim();
        if (t.isEmpty()) return 0L;
        try {
            return Math.max(0L, Long.parseLong(t));
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    private void refreshOnlinePlayers() {
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener conn = mc.getConnection();
        if (conn == null) {
            onlinePlayers = List.of();
            targetIndex = -1;
            return;
        }

        List<PlayerInfo> list = new ArrayList<>(conn.getOnlinePlayers());
        list.sort(Comparator.comparing(p -> p.getProfile().getName(), String.CASE_INSENSITIVE_ORDER));
        onlinePlayers = list;

        int totalOptions = onlinePlayers.size() + 1; // +1 for Server
        if (targetIndex < 0) {
            targetIndex = onlinePlayers.isEmpty() ? 0 : 1;
        } else if (targetIndex >= totalOptions) {
            targetIndex = 0;
        }
    }

    private void cycleTarget(int dir) {
        // Keep list and selection stable if players join/leave while this screen is open.
        refreshOnlinePlayers();

        int totalOptions = onlinePlayers.size() + 1; // +1 for Server
        if (totalOptions <= 0) {
            targetIndex = -1;
            return;
        }
        if (targetIndex < 0) {
            targetIndex = 0;
            return;
        }

        targetIndex = (targetIndex + dir) % totalOptions;
        if (targetIndex < 0) targetIndex += totalOptions;
    }

    @NotNull
    private Component currentSelectedTargetLabel() {
        if (targetIndex == 0) {
            return Component.translatable("word.simpleeconomy.server");
        }

        if (targetIndex > 0 && targetIndex <= onlinePlayers.size()) {
            return Component.literal(onlinePlayers.get(targetIndex - 1).getProfile().getName());
        }

        // Fallback: show stored target if selection is not initialized.
        return currentStoredTargetLabel();
    }

    private void setTargetByUuid(@NotNull UUID uuid) {
        if (PaymentButtonBlockEntity.ZERO_UUID.equals(uuid)) {
            targetIndex = 0;
            return;
        }
        for (int i = 0; i < onlinePlayers.size(); i++) {
            if (onlinePlayers.get(i).getProfile().getId().equals(uuid)) {
                targetIndex = i + 1;
                return;
            }
        }
    }

    @NotNull
    private Component currentStoredTargetLabel() {
        PaymentButtonBlockEntity be = getPayButton();
        if (be == null || be.getTarget() == null) {
            return Component.literal("-");
        }

        if (PaymentButtonBlockEntity.ZERO_UUID.equals(be.getTarget())) {
            return Component.translatable("word.simpleeconomy.server");
        }

        String name = be.getTargetDisplayName();
        if (name.isBlank()) {
            name = be.getTarget().toString();
        }
        boolean online = isOnline(be.getTarget());
        return online ? Component.literal(name) : Component.literal(name + " (offline)");
    }

    private boolean isOnline(@NotNull UUID uuid) {
        for (PlayerInfo p : onlinePlayers) {
            if (p.getProfile().getId().equals(uuid)) return true;
        }
        return false;
    }

    @NotNull
    private Component ownerLabel() {
        PaymentButtonBlockEntity be = getPayButton();
        if (be == null) return Component.literal("-");

        UUID owner = be.getOwner();
        if (owner == null) {
            return Component.literal("-");
        }
        if (PaymentButtonBlockEntity.ZERO_UUID.equals(owner)) {
            return Component.translatable("word.simpleeconomy.server");
        }

        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener conn = mc.getConnection();
        if (conn != null) {
            PlayerInfo info = conn.getPlayerInfo(owner);
            if (info != null) {
                return Component.literal(info.getProfile().getName());
            }
        }
        return Component.literal(owner.toString());
    }

    @NotNull
    private Component previewLine1() {
        String label = labelBox != null ? labelBox.getValue() : "";
        String trimmed = label == null ? "" : label.trim();
        if (trimmed.isEmpty()) {
            return Component.translatable("gui.simpleeconomy.paybutton.line1");
        }
        return Component.literal(trimmed);
    }

    @NotNull
    private Component previewLine2() {
        long amount = parseAmount(amountBox != null ? amountBox.getValue() : "");

        Component target;
        if (targetIndex == 0) {
            target = Component.translatable("word.simpleeconomy.server");
        } else if (targetIndex > 0 && targetIndex <= onlinePlayers.size()) {
            target = Component.literal(onlinePlayers.get(targetIndex - 1).getProfile().getName());
        } else {
            PaymentButtonBlockEntity be = getPayButton();
            if (be != null && be.getTarget() != null) {
                target = be.getTargetDisplayNameComponent();
            } else {
                target = Component.literal("-");
            }
        }

        return Component.translatable(
                "gui.simpleeconomy.paybutton.preview",
                MoneyFormatter.formatWithCurrencyComponent(amount),
                target
        );
    }

    @Nullable
    private PaymentButtonBlockEntity getPayButton() {
        return menu.getPayButton();
    }

    private boolean canEdit() {
        PaymentButtonBlockEntity be = getPayButton();
        Minecraft mc = Minecraft.getInstance();
        if (be == null || mc.player == null) return false;

        if (mc.player.hasPermissions(4)) return true;

        UUID owner = be.getOwner();
        if (owner == null) return true;
        if (PaymentButtonBlockEntity.ZERO_UUID.equals(owner)) return false;
        return owner.equals(mc.player.getUUID());
    }

    private void updateEnabledState() {
        boolean enabled = canEdit();
        prevTarget.active = enabled;
        nextTarget.active = enabled;
        amountBox.setEditable(enabled);
        labelBox.setEditable(enabled);
        save.active = enabled;
    }

    @NotNull
    private String defaultAmountText() {
        PaymentButtonBlockEntity be = getPayButton();
        if (be == null) return "";
        long amt = be.getAmount();
        return amt > 0 ? Long.toString(amt) : "";
    }

    @NotNull
    private String defaultLabelText() {
        PaymentButtonBlockEntity be = getPayButton();
        if (be == null) return "";
        String label = be.getLabel();
        return label == null ? "" : label;
    }
}
