package qmech.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;
import qmech.common.beamline.AtomOvenBlockEntity;
import qmech.common.beamline.BeamDisplay;
import qmech.common.beamline.BeamProjectorBlockEntity;
import qmech.common.beamline.ElectronGunBlockEntity;

/** A steady picture of ensemble flux. No particle is assigned a path through an interferometer. */
public class BeamRenderer implements BlockEntityRenderer<BeamProjectorBlockEntity> {

    private static final int ATOMS = 0x80DFFF;

    public BeamRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public boolean shouldRenderOffScreen(BeamProjectorBlockEntity source) {
        // Section compilation makes this decision even when the source is off. A later beam may cross two sections.
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(BeamProjectorBlockEntity source) {
        return source.beamBounds();
    }

    @Override
    public void render(BeamProjectorBlockEntity source, float partialTick, PoseStack poses, MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BeamDisplay display = source.display();
        if (display.segments().isEmpty()) {
            return;
        }
        int color = color(source, display.wavelengthNm());
        int core = BeamColors.blend(color, 0xFFFFFF, 0.45);
        // Depth test without depth writes: walls hide the beam, and the outer layer can't hide the core.
        VertexConsumer vertices = buffers.getBuffer(RenderType.debugStructureQuads());
        PoseStack.Pose pose = poses.last();
        for (BeamDisplay.Segment segment : display.segments()) {
            float strength = (float) Math.sqrt(segment.power() / 255.0);
            float radius = 0.009F + 0.021F * strength;
            tube(vertices, pose, segment, radius * 2.8F, color | Math.round(38 * strength) << 24);
            tube(vertices, pose, segment, radius * 1.6F, color | Math.round(94 * strength) << 24);
            tube(vertices, pose, segment, radius, core | Math.round(220 * strength) << 24);
        }
    }

    private static int color(BeamProjectorBlockEntity source, int wavelengthNm) {
        if (source instanceof ElectronGunBlockEntity) {
            return BeamColors.ELECTRON;
        }
        if (source instanceof AtomOvenBlockEntity) {
            return ATOMS;
        }
        return wavelengthNm == 0 ? 0xFFFFFF : BeamColors.photon(wavelengthNm);
    }

    private static void tube(VertexConsumer vertices, PoseStack.Pose pose, BeamDisplay.Segment segment, float radius, int color) {
        int dx = Integer.signum(segment.x2() - segment.x1());
        int dz = Integer.signum(segment.z2() - segment.z1());
        float x1 = segment.x1() + 0.5F + dx * 0.5F;
        float z1 = segment.z1() + 0.5F + dz * 0.5F;
        float x2 = segment.x2() + 0.5F - dx * 0.5F;
        float z2 = segment.z2() + 0.5F - dz * 0.5F;
        float u = radius;
        float v = radius;
        for (int face = 0; face < 4; face++) {
            vertices.addVertex(pose, x1 - dz * u, 0.5F + v, z1 + dx * u).setColor(color);
            vertices.addVertex(pose, x2 - dz * u, 0.5F + v, z2 + dx * u).setColor(color);
            float previous = u;
            u = -v;
            v = previous;
            vertices.addVertex(pose, x2 - dz * u, 0.5F + v, z2 + dx * u).setColor(color);
            vertices.addVertex(pose, x1 - dz * u, 0.5F + v, z1 + dx * u).setColor(color);
        }
    }
}
