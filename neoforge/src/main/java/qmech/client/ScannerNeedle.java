package qmech.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ClampedItemPropertyFunction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMDataComponents;
import qmech.common.scanner.QuantumScannerItem;
import qmech.common.scanner.ScanReading;
import qmech.physics.quantum.RamseySensing;

/**
 * The share of a turn clockwise from straight ahead, picking one of {@link QuantumScannerItem#NEEDLE_FRAMES} frames.
 * After a find it holds the measured bearing as its holder turns but not as they walk; a find straight above or below
 * swings it wide; with no find it spins.
 */
public final class ScannerNeedle implements ClampedItemPropertyFunction {

    public static final ResourceLocation PROPERTY = QuantumScannerItem.NEEDLE;
    private static final int SPIN_TICKS = 40;

    @Override
    public float unclampedCall(ItemStack stack, @Nullable ClientLevel level, @Nullable LivingEntity holder, int seed) {
        Entity entity = holder != null ? holder : stack.getEntityRepresentation();
        if (entity == null) {
            return 0;
        }
        Level world = level != null ? level : entity.level();
        long ticks = world.getGameTime() + seed;
        ScanReading reading = stack.get(QMDataComponents.SCAN_READING);
        if (reading == null || reading.verdict(world.registryAccess()) != RamseySensing.Verdict.DETECTED) {
            return (float) Math.floorMod(ticks, SPIN_TICKS) / SPIN_TICKS;
        }
        return reading.needle(entity.getVisualRotationYInDegrees(), ticks);
    }
}
