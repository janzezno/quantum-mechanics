package qmech.common.beamline;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.physics.quantum.SternGerlachSequence;

/** Everything that defines a run on a Spin Detector: the magnets the atoms pass, in order from the oven. */
public record SpinSetup(List<MagnetSetting> magnets) {

    public static final Codec<SpinSetup> CODEC = MagnetSetting.CODEC.listOf().xmap(SpinSetup::new, SpinSetup::magnets);

    public SpinSetup {
        magnets = List.copyOf(magnets);
    }

    public SternGerlachSequence sequence() {
        return new SternGerlachSequence(magnets.stream().map(MagnetSetting::physics).toList());
    }

    public Tag save() {
        return CODEC.encodeStart(NbtOps.INSTANCE, this).getOrThrow();
    }

    /** Null if the data is missing or describes an impossible setup. */
    @Nullable
    public static SpinSetup load(Tag tag) {
        return CODEC.parse(NbtOps.INSTANCE, tag)
                .resultOrPartial(error -> QuantumMechanics.LOGGER.warn("Ignoring an invalid saved spin setup {}: {}", tag, error))
                .orElse(null);
    }
}
