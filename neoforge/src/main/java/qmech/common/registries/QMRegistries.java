package qmech.common.registries;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;
import qmech.QuantumMechanics;
import qmech.common.research.ResearchDefinition;
import qmech.common.scanner.ScannerTarget;

public final class QMRegistries {

    public static final ResourceKey<Registry<ResearchDefinition>> RESEARCH = ResourceKey.createRegistryKey(QuantumMechanics.rl("research"));

    public static final ResourceKey<Registry<ScannerTarget>> SCANNER_TARGET = ResourceKey.createRegistryKey(QuantumMechanics.rl("scanner_target"));

    private QMRegistries() {
    }

    public static void registerDatapackRegistries(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(RESEARCH, ResearchDefinition.CODEC, ResearchDefinition.CODEC);
        event.dataPackRegistry(SCANNER_TARGET, ScannerTarget.CODEC, ScannerTarget.CODEC);
    }
}
