package qmech.common.beamline;

import net.minecraft.core.BlockPos;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.state.BlockState;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMMenuTypes;

/**
 * An electron gun of adjustable accelerating voltage, firing one electron at a time. Its electrons have the de
 * Broglie wavelength {@code λ = h/p}: 0.17 nm at the default 50 eV, a few thousand times shorter than visible light, so
 * they need slits a few thousand times narrower.
 */
public class ElectronGunBlockEntity extends BeamSourceBlockEntity {

    /** Kinetic energies in electronvolts. */
    public static final SettingScale ENERGIES = SettingScale.decades(10, 10_000);
    public static final int DEFAULT_ENERGY_EV = 50;
    public static final int ENERGY_PER_TICK = 40;

    public ElectronGunBlockEntity(BlockPos pos, BlockState state) {
        super(QMBlockEntityTypes.ELECTRON_GUN.get(), pos, state, DEFAULT_ENERGY_EV);
    }

    @Override
    public BeamParticle particle() {
        return BeamParticle.ELECTRON;
    }

    @Override
    public SettingScale settingScale() {
        return ENERGIES;
    }

    @Override
    public int energyPerTick() {
        return ENERGY_PER_TICK;
    }

    @Override
    public double particleEnergyEv() {
        return setting();
    }

    @Override
    protected MenuType<BeamSourceMenu> menuType() {
        return QMMenuTypes.ELECTRON_GUN.get();
    }
}
