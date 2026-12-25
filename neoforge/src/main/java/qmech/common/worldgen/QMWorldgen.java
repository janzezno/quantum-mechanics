package qmech.common.worldgen;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import qmech.QuantumMechanics;

/**
 * Keys of the mod's worldgen entries. The entries themselves are datapack JSON written by
 * {@link qmech.datagen.QMWorldgenProvider}.
 */
public final class QMWorldgen {

    /** As common as Mekanism's lead: veins of up to 9 blocks, like iron's. */
    public static final int NIOBIUM_VEIN_SIZE = 9;
    public static final int NIOBIUM_VEINS_PER_CHUNK = 8;
    /** Niobium spreads over this height range, densest halfway, at Y 0. */
    public static final int NIOBIUM_MIN_Y = -64;
    public static final int NIOBIUM_MAX_Y = 64;

    public static final ResourceKey<ConfiguredFeature<?, ?>> NIOBIUM_ORE_FEATURE = ResourceKey.create(Registries.CONFIGURED_FEATURE, QuantumMechanics.rl("ore_niobium"));
    public static final ResourceKey<PlacedFeature> NIOBIUM_ORE_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, QuantumMechanics.rl("ore_niobium"));
    public static final ResourceKey<BiomeModifier> ADD_NIOBIUM_ORE = ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS, QuantumMechanics.rl("add_niobium_ore"));

    /** A minor mineral of granites and pegmatites: smaller and fewer veins than niobium. */
    public static final int MONAZITE_VEIN_SIZE = 8;
    public static final int MONAZITE_VEINS_PER_CHUNK = 6;
    /** Monazite spreads over this height range, densest halfway, at Y 16. */
    public static final int MONAZITE_MIN_Y = -32;
    public static final int MONAZITE_MAX_Y = 64;

    public static final ResourceKey<ConfiguredFeature<?, ?>> MONAZITE_ORE_FEATURE = ResourceKey.create(Registries.CONFIGURED_FEATURE,
            QuantumMechanics.rl("ore_monazite"));
    public static final ResourceKey<PlacedFeature> MONAZITE_ORE_PLACED = ResourceKey.create(Registries.PLACED_FEATURE, QuantumMechanics.rl("ore_monazite"));
    public static final ResourceKey<BiomeModifier> ADD_MONAZITE_ORE = ResourceKey.create(NeoForgeRegistries.Keys.BIOME_MODIFIERS,
            QuantumMechanics.rl("add_monazite_ore"));

    private QMWorldgen() {
    }
}
