package pl.fanox.simpleeconomy.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.SimpleEconomy;
import pl.fanox.simpleeconomy.block.SellChestBlock;
import pl.fanox.simpleeconomy.block.entity.SellChestBlockEntity;

/** Renders Sell Chest like a vanilla chest, including animated lid. */
@OnlyIn(Dist.CLIENT)
public class SellChestBlockEntityRenderer implements BlockEntityRenderer<SellChestBlockEntity> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            SimpleEconomy.MOD_ID,
            "textures/entity/chest/sell_chest.png"
    );

    private final ModelPart lid;
    private final ModelPart bottom;
    private final ModelPart lock;

    public SellChestBlockEntityRenderer(@NotNull BlockEntityRendererProvider.Context ctx) {
        ModelPart root = ctx.bakeLayer(ModelLayers.CHEST);
        this.bottom = root.getChild("bottom");
        this.lid = root.getChild("lid");
        this.lock = root.getChild("lock");
    }

    @Override
    public void render(
            @NotNull SellChestBlockEntity be,
            float partialTick,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffer,
            int packedLight,
            int packedOverlay
    ) {
        Level level = be.getLevel();
        BlockState state = level != null
            ? be.getBlockState()
            : Blocks.CHEST.defaultBlockState().setValue(SellChestBlock.FACING, Direction.SOUTH);

        Direction facing = state.hasProperty(SellChestBlock.FACING) ? state.getValue(SellChestBlock.FACING) : Direction.SOUTH;

        poseStack.pushPose();

        // Rotate like a normal chest.
        poseStack.translate(0.5, 0.5, 0.5);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        poseStack.translate(-0.5, -0.5, -0.5);

        float open = be.getOpenNess(partialTick);
        open = 1.0F - open;
        open = 1.0F - open * open * open;

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutout(TEXTURE));
        render(poseStack, vc, this.lid, this.lock, this.bottom, open, packedLight, packedOverlay);

        poseStack.popPose();
    }

    private static void render(
            @NotNull PoseStack poseStack,
            @NotNull VertexConsumer vertexConsumer,
            @NotNull ModelPart lid,
            @NotNull ModelPart lock,
            @NotNull ModelPart bottom,
            float openness,
            int packedLight,
            int packedOverlay
    ) {
        lid.xRot = -(openness * ((float) Math.PI / 2F));
        lock.xRot = lid.xRot;
        lid.render(poseStack, vertexConsumer, packedLight, packedOverlay);
        lock.render(poseStack, vertexConsumer, packedLight, packedOverlay);
        bottom.render(poseStack, vertexConsumer, packedLight, packedOverlay);
    }
}
