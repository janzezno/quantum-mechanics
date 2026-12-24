package qmech.common.registries;

import net.minecraft.resources.ResourceKey;
import qmech.QuantumMechanics;
import qmech.common.research.ResearchDefinition;

public final class QMResearch {

    public static final ResourceKey<ResearchDefinition> PHOTOELECTRIC_EFFECT = key("photoelectric_effect");
    public static final ResourceKey<ResearchDefinition> WAVE_PARTICLE_DUALITY = key("wave_particle_duality");
    public static final ResourceKey<ResearchDefinition> MATTER_WAVES = key("matter_waves");
    public static final ResourceKey<ResearchDefinition> SPIN = key("spin");
    public static final ResourceKey<ResearchDefinition> SUPERPOSITION = key("superposition");
    public static final ResourceKey<ResearchDefinition> MACH_ZEHNDER = key("mach_zehnder");
    public static final ResourceKey<ResearchDefinition> QUANTUM_ERASER = key("quantum_eraser");

    private QMResearch() {
    }

    private static ResourceKey<ResearchDefinition> key(String name) {
        return ResourceKey.create(QMRegistries.RESEARCH, QuantumMechanics.rl(name));
    }
}
