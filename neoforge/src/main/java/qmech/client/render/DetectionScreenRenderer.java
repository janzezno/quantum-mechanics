package qmech.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import org.joml.Matrix4f;
import qmech.common.beamline.BeamlineComponentBlock;
import qmech.common.beamline.DetectionScreenBlockEntity;

/**
 * The front face shows the hits as seen from the source, the back face mirrored, as seen through the screen. The image
 * floats in front of the face, so the block texture's glass is plain in the image's background colour: dots in it
 * showed as dashes around the image at an angle.
 */
public class DetectionScreenRenderer implements BlockEntityRenderer<DetectionScreenBlockEntity> {

    private static final float INSET = 1 / 16.0F;
    /** Against z-fighting. */
    private static final float OFFSET = 0.002F;

    public DetectionScreenRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(DetectionScreenBlockEntity screen, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
            int packedOverlay) {
        // A guide scene's screen lives in GuideME's level: no hits, and only screens removed from the client level are swept.
        if (!(screen.getLevel() instanceof ClientLevel)) {
            return;
        }
        Direction facing = screen.getBlockState().getValue(BeamlineComponentBlock.FACING);
        VertexConsumer consumer = bufferSource.getBuffer(RenderType.text(DetectionScreenTextures.texture(screen)));
        poseStack.pushPose();
        poseStack.translate(0.5F, 0.5F, 0.5F);
        poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        Matrix4f pose = poseStack.last().pose();
        float low = -0.5F + INSET;
        float high = 0.5F - INSET;
        float front = 0.5F + OFFSET;
        // Counter-clockwise as each face's viewer sees it, so neither is culled.
        vertex(consumer, pose, low, low, front, 0, 1);
        vertex(consumer, pose, high, low, front, 1, 1);
        vertex(consumer, pose, high, high, front, 1, 0);
        vertex(consumer, pose, low, high, front, 0, 0);
        vertex(consumer, pose, low, high, -front, 0, 0);
        vertex(consumer, pose, high, high, -front, 1, 0);
        vertex(consumer, pose, high, low, -front, 1, 1);
        vertex(consumer, pose, low, low, -front, 0, 1);
        poseStack.popPose();
    }

    private static void vertex(VertexConsumer consumer, Matrix4f pose, float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z).setColor(255, 255, 255, 255).setUv(u, v).setLight(LightTexture.FULL_BRIGHT);
    }
}
