package pl.fanox.simpleeconomy.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.block.PaymentButtonBlock;
import pl.fanox.simpleeconomy.block.entity.PaymentButtonBlockEntity;
import pl.fanox.simpleeconomy.scoreboard.MoneyFormatter;

/** Renders the preview text on the built-in sign plate on the Payment Button model. */
public class PaymentButtonBlockEntityRenderer implements BlockEntityRenderer<PaymentButtonBlockEntity> {
    private static final String KEY_LINE1_DEFAULT = "gui.simpleeconomy.paybutton.line1";
    private static final String KEY_PREVIEW = "gui.simpleeconomy.paybutton.preview";

    private final Font font;

    public PaymentButtonBlockEntityRenderer(@NotNull BlockEntityRendererProvider.Context ctx) {
        this.font = ctx.getFont();
    }

    @Override
    public void render(
            @NotNull PaymentButtonBlockEntity be,
            float partialTick,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffer,
            int packedLight,
            int packedOverlay
    ) {
        if (!be.isConfigured()) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // Keep it readable and not too spammy at long distances.
        double distSqr = mc.player.distanceToSqr(
                be.getBlockPos().getX() + 0.5,
                be.getBlockPos().getY() + 0.5,
                be.getBlockPos().getZ() + 0.5
        );
        if (distSqr > 64 * 64) return;

        String label = be.getLabel();
        Component line1 = (label != null && !label.isBlank())
                ? Component.literal(label)
                : Component.translatable(KEY_LINE1_DEFAULT);

        Component line2 = Component.translatable(
                KEY_PREVIEW,
                MoneyFormatter.formatWithCurrencyComponent(be.getAmount()),
                be.getTargetDisplayNameComponent()
        );

        poseStack.pushPose();

                // Move to the sign plate area (model is oriented via blockstate rotation; we replicate that here).
                Direction facing = Direction.NORTH;
                try {
                        facing = be.getBlockState().getValue(PaymentButtonBlock.FACING);
                } catch (Exception ignored) {
                        // If state isn't available for some reason, fall back to NORTH.
                }

                // Start from block center.
                poseStack.translate(0.5, 0.5, 0.5);
                // Block-model "y" rotations are clockwise; PoseStack rotations use the opposite sign.
                poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));

                // Position: sign plate center is at y=8 (0.5), and its outer face is at z=15 (0.4375).
                // Push outward and higher: avoids z-fighting and keeps text above the button.
                poseStack.translate(0.0, 0.16, 0.468);

                // Scale like a vanilla sign: +X, -Y, +Z.
                float scale = 0.0105f;
                poseStack.scale(scale, -scale, scale);

        int alpha = 0xFF;
        int color = (alpha << 24) | 0xFFFFFF;
        int outline = (alpha << 24) | 0x101010;

                drawCentered(font, poseStack, buffer, line1, 0, -10, color, outline, packedLight);
                drawCentered(font, poseStack, buffer, line2, 0, 2, color, outline, packedLight);

        poseStack.popPose();
    }

    private static void drawCentered(
            @NotNull Font font,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffer,
            @NotNull Component text,
            int x,
            int y,
            int color,
            int outline,
            int packedLight
    ) {
        int w = font.width(text);
        float xx = x - w / 2.0f;

                                // SEE_THROUGH avoids depth-test z-fighting entirely (prevents blinking).
                                // Draw with vanilla-style drop shadow instead of an outline to avoid the "white-black static" look.
                                font.drawInBatch(text, xx, y, color, true, poseStack.last().pose(), buffer, Font.DisplayMode.SEE_THROUGH, 0, packedLight);
    }
}
