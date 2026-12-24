package qmech.common.registries;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import qmech.QuantumMechanics;
import qmech.common.energy.SolarCell;
import qmech.common.environment.HeatSource;
import qmech.common.environment.NoiseSource;

public final class QMDataMaps {

    public static final DataMapType<Block, HeatSource> HEAT_SOURCES = DataMapType
            .builder(QuantumMechanics.rl("heat_sources"), Registries.BLOCK, HeatSource.CODEC).build();

    public static final DataMapType<Block, NoiseSource> EM_NOISE_SOURCES = DataMapType
            .builder(QuantumMechanics.rl("em_noise_sources"), Registries.BLOCK, NoiseSource.CODEC).build();

    /** Synced, so a client's menu predicts which items its cell slots take. */
    public static final DataMapType<Item, SolarCell> SOLAR_CELLS = DataMapType
            .builder(QuantumMechanics.rl("solar_cells"), Registries.ITEM, SolarCell.CODEC).synced(SolarCell.CODEC, false).build();

    private QMDataMaps() {
    }

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(HEAT_SOURCES);
        event.register(EM_NOISE_SOURCES);
        event.register(SOLAR_CELLS);
    }
}
