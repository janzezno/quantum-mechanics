package qmech.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import qmech.common.machine.MachineBlock;
import qmech.common.qubit.BlochViewerBlockEntity;
import qmech.physics.quantum.BlochVector;

public class BlochViewerRenderer implements BlockEntityRenderer<BlochViewerBlockEntity> {

    private static final float RADIUS = 0.39F;
    private static final int GRID = 0x9469CDE9;
    private static final int AXIS = 0xDDE0F9FF;

    private final EntityRenderDispatcher dispatcher;
    private final Font font;

    public BlochViewerRenderer(BlockEntityRendererProvider.Context context) {
        dispatcher = context.getEntityRenderer();
        font = context.getFont();
    }

    @Override
    public AABB getRenderBoundingBox(BlochViewerBlockEntity viewer) {
        return new AABB(viewer.getBlockPos()).expandTowards(0, 1.1, 0).inflate(0.1);
    }

    @Override
    public void render(BlochViewerBlockEntity viewer, float partialTick, PoseStack poses, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlochVector estimate = viewer.estimate();
        if (estimate == null) {
            return;
        }
        float facing = viewer.getBlockState().getValue(MachineBlock.FACING).toYRot();
        poses.pushPose();
        poses.translate(0.5, 1.5, 0.5);
        poses.mulPose(Axis.YP.rotationDegrees(-facing));
        poses.pushPose();
        // From the front, X points right, Y away and Z up. This preserves handedness.
        poses.mulPose(Axis.XP.rotationDegrees(-90));
        poses.scale(RADIUS, RADIUS, RADIUS);
        PoseStack.Pose pose = poses.last();
        VertexConsumer lines = buffers.getBuffer(RenderType.lines());
        for (BlochSphere.Segment segment : BlochSphere.GRID) {
            line(lines, pose, segment.start(), segment.end(), GRID);
        }
        for (BlochSphere.Axis axis : BlochSphere.AXES) {
            line(lines, pose, axis.direction().reverse(), axis.direction(), AXIS);
        }
        Vec3 tip = new Vec3(estimate.x(), estimate.y(), estimate.z());
        line(lines, pose, Vec3.ZERO, tip, BlochSphere.GOLD);
        for (int i = 0; i < 3; i++) {
            Vec3 a = BlochSphere.AXES.get(i).direction().scale(0.09);
            Vec3 b = BlochSphere.AXES.get((i + 1) % 3).direction().scale(0.09);
            line(lines, pose, tip.add(a), tip.add(b), BlochSphere.GOLD);
            line(lines, pose, tip.add(a), tip.subtract(b), BlochSphere.GOLD);
            line(lines, pose, tip.subtract(a), tip.add(b), BlochSphere.GOLD);
            line(lines, pose, tip.subtract(a), tip.subtract(b), BlochSphere.GOLD);
        }
        poses.popPose();

        for (BlochSphere.Axis axis : BlochSphere.AXES) {
            Vec3 end = axis.direction().scale(1.18 * RADIUS);
            poses.pushPose();
            poses.translate(end.x, end.z, -end.y);
            poses.mulPose(Axis.YP.rotationDegrees(facing));
            poses.mulPose(dispatcher.cameraOrientation());
            poses.scale(0.012F, -0.012F, 0.012F);
            String label = axis.basis().symbol();
            font.drawInBatch(label, -font.width(label) / 2.0F, -4, 0xFFFFFFFF, true, poses.last().pose(), buffers, Font.DisplayMode.NORMAL, 0,
                    LightTexture.FULL_BRIGHT);
            poses.popPose();
        }
        poses.popPose();
    }

    private static void line(VertexConsumer lines, PoseStack.Pose pose, Vec3 a, Vec3 b, int color) {
        // The line shader takes a unit tangent as its normal. Skip the degenerate segment at the centre.
        double length = a.distanceTo(b);
        if (length < 1e-6) {
            return;
        }
        float x = (float) ((b.x - a.x) / length);
        float y = (float) ((b.y - a.y) / length);
        float z = (float) ((b.z - a.z) / length);
        lines.addVertex(pose, (float) a.x, (float) a.y, (float) a.z).setColor(color).setNormal(pose, x, y, z);
        lines.addVertex(pose, (float) b.x, (float) b.y, (float) b.z).setColor(color).setNormal(pose, x, y, z);
    }
}
