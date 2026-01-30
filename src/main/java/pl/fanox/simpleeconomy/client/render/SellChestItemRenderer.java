package pl.fanox.simpleeconomy.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.NotNull;
import pl.fanox.simpleeconomy.SimpleEconomy;

/** Renders the Sell Chest item as a 3D chest (like vanilla chest item). */
@OnlyIn(Dist.CLIENT)
public class SellChestItemRenderer extends BlockEntityWithoutLevelRenderer {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            SimpleEconomy.MOD_ID,
            "textures/entity/chest/sell_chest.png"
    );

    private final EntityModelSet entityModelSet;

    private ModelPart lid;
    private ModelPart bottom;
    private ModelPart lock;

    public SellChestItemRenderer(@NotNull BlockEntityRenderDispatcher dispatcher, @NotNull EntityModelSet entityModelSet) {
        super(dispatcher, entityModelSet);
        this.entityModelSet = entityModelSet;
        bakeParts();
    }

    private void bakeParts() {
        ModelPart root = entityModelSet.bakeLayer(ModelLayers.CHEST);
        this.bottom = root.getChild("bottom");
        this.lid = root.getChild("lid");
        this.lock = root.getChild("lock");
    }

    @Override
    public void onResourceManagerReload(net.minecraft.server.packs.resources.ResourceManager resourceManager) {
        super.onResourceManagerReload(resourceManager);
        bakeParts();
    }

    @Override
    public void renderByItem(
            @NotNull ItemStack stack,
            @NotNull ItemDisplayContext displayContext,
            @NotNull PoseStack poseStack,
            @NotNull MultiBufferSource buffer,
            int packedLight,
            int packedOverlay
    ) {
        // Closed chest in-hand/inventory.
        float openness = 0.0F;

        poseStack.pushPose();

        // Match vanilla chest orientation: the baked chest layer expects the chest facing south.
        // The item model transform (display section) handles scale/rotation for each context.
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F));
        poseStack.translate(-0.5F, -0.5F, -0.5F);

        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutout(TEXTURE));
        render(poseStack, vc, this.lid, this.lock, this.bottom, openness, packedLight, packedOverlay);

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
