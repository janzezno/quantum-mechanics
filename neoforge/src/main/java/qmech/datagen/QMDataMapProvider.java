package qmech.datagen;

import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.conditions.ModLoadedCondition;
import net.neoforged.neoforge.common.data.DataMapProvider;
import qmech.common.energy.SolarCell;
import qmech.common.environment.HeatSource;
import qmech.common.environment.NoiseSource;
import qmech.common.machine.MachineBlock;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataMaps;
import qmech.common.registries.QMItems;

public class QMDataMapProvider extends DataMapProvider {

    public QMDataMapProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, lookupProvider);
    }

    @Override
    protected void gather(HolderLookup.Provider provider) {
        Builder<HeatSource, Block> heat = builder(QMDataMaps.HEAT_SOURCES);
        heat(heat, Blocks.LAVA, 40);
        heat(heat, Blocks.LAVA_CAULDRON, 40);
        heat(heat, Blocks.FIRE, 30);
        heat(heat, Blocks.SOUL_FIRE, 30);
        heat(heat, Blocks.CAMPFIRE, 20);
        heat(heat, Blocks.SOUL_CAMPFIRE, 20);
        heat(heat, Blocks.BLAST_FURNACE, 20);
        heat(heat, Blocks.FURNACE, 15);
        heat(heat, Blocks.SMOKER, 15);
        heat(heat, QMBlocks.MINERAL_DIGESTER.get(), 15);
        heat(heat, Blocks.MAGMA_BLOCK, 15);
        heat(heat, Blocks.SNOW_BLOCK, -5);
        heat(heat, Blocks.POWDER_SNOW, -5);
        heat(heat, Blocks.ICE, -10);
        heat(heat, Blocks.PACKED_ICE, -15);
        heat(heat, Blocks.BLUE_ICE, -25);

        Builder<NoiseSource, Block> noise = builder(QMDataMaps.EM_NOISE_SOURCES);
        QMBlocks.BLOCKS.getEntries().stream()
                .filter(block -> block.get() instanceof MachineBlock)
                .forEach(block -> noise.add(block, new NoiseSource(1), false));
        noise.add(QMBlocks.CRYOSTAT_PORT, new NoiseSource(0), false);

        for (OtherModSources.ModSources mod : OtherModSources.ALL) {
            ModLoadedCondition loaded = new ModLoadedCondition(mod.modId());
            mod.heat().forEach(entry -> heat.add(entry.block(), new HeatSource(entry.amount()), false, loaded));
            mod.noise().forEach(entry -> noise.add(entry.block(), new NoiseSource(entry.amount()), false, loaded));
        }

        // Trigonal selenium as Todorov et al. measured it (Nat. Commun. 8, 682, 2017).
        Builder<SolarCell, Item> cells = builder(QMDataMaps.SOLAR_CELLS);
        cells.add(QMItems.SILICON_SOLAR_CELL, new SolarCell(1.12), false);
        cells.add(QMItems.SELENIUM_SOLAR_CELL, new SolarCell(1.95), false);
    }

    @SuppressWarnings("deprecation")
    private static void heat(Builder<HeatSource, Block> builder, Block block, double temperatureChange) {
        builder.add(block.builtInRegistryHolder(), new HeatSource(temperatureChange), false);
    }
}
