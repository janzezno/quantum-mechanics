package qmech.datagen;

import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.DatapackBuiltinEntriesProvider;
import qmech.QuantumMechanics;
import qmech.common.QMTags;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMRegistries;
import qmech.common.registries.QMScannerTargets;
import qmech.common.scanner.ScannerTarget;

/** One target per ore by its {@code c:ores} tag, so every mod's ore of a material counts. */
public class QMScannerTargetProvider extends DatapackBuiltinEntriesProvider {

    private static final RegistrySetBuilder ENTRIES = new RegistrySetBuilder().add(QMRegistries.SCANNER_TARGET, QMScannerTargetProvider::targets);

    public QMScannerTargetProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, ENTRIES, Set.of(QuantumMechanics.MODID));
    }

    @Override
    public String getName() {
        return "Scanner targets";
    }

    private static void targets(BootstrapContext<ScannerTarget> context) {
        HolderGetter<Block> blocks = context.lookup(Registries.BLOCK);
        context.register(QMScannerTargets.NIOBIUM, new ScannerTarget(blocks.getOrThrow(QMTags.Blocks.ORES_NIOBIUM),
                BuiltInRegistries.ITEM.wrapAsHolder(QMBlocks.NIOBIUM_ORE.asItem()), 1));
        context.register(QMScannerTargets.MONAZITE, new ScannerTarget(blocks.getOrThrow(QMTags.Blocks.ORES_MONAZITE),
                BuiltInRegistries.ITEM.wrapAsHolder(QMBlocks.MONAZITE_ORE.asItem()), 1));
        for (String material : Stream.concat(QMScannerTargets.VANILLA_ORES.stream(), QMScannerTargets.OTHER_MOD_ORES.stream()).toList()) {
            context.register(QMScannerTargets.key(material), new ScannerTarget(blocks.getOrThrow(QMScannerTargets.oreTag(material)), Optional.empty(), 1));
        }
    }
}
