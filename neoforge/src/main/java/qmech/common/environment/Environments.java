package qmech.common.environment;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ReferenceOpenHashSet;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.datamaps.DataMapsUpdatedEvent;
import qmech.QuantumMechanics;
import qmech.common.QMConfig;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.Environment;
import qmech.physics.quantum.QubitModel;

/**
 * The environment a qubit sees at a position, and the T₁ and T₂ it gives the mod's qubits. Temperature is the biome's
 * climate cooled with altitude, plus {@code qmech:heat_sources}; electromagnetic noise comes from
 * {@code qmech:em_noise_sources}, from FE holders without an entry ({@link #ENERGY_HOLDER_NOISE}) and from lightning;
 * radiation is the sum of the registered {@link RadiationSource}s. Heat and noise fall off as {@code 1/d²} within
 * {@link #SOURCE_RANGE} blocks. Each chunk section's sources come from one scan, kept until a block in it updates its
 * neighbours, or for at most {@link #SCAN_LIFETIME_TICKS}. Server thread only.
 */
public final class Environments {

    /** The temperature of plains, in K, and the temperature {@link #QUBIT_MODEL} is calibrated at. */
    public static final double ROOM_TEMPERATURE = 288;
    /** Kelvin per unit of vanilla's biome temperature: desert (2.0) is 318 K, snowy plains (0.0) 268 K. */
    public static final double KELVIN_PER_CLIMATE_UNIT = 25;
    public static final double ULTRAWARM_WARMING = 40;
    /** The coldest blocks alone can make it, in K; cryogenic temperatures take machines. */
    public static final double MIN_PASSIVE_TEMPERATURE = 200;
    public static final int SOURCE_RANGE = 8;
    /**
     * Noise one block away from a block entity that offers FE and has no {@code qmech:em_noise_sources} entry. An entry, even
     * a silent {@code 0}, replaces it.
     */
    public static final double ENERGY_HOLDER_NOISE = 0.25;
    public static final int LIGHTNING_RANGE = 32;
    public static final double LIGHTNING_NOISE = 10_000;
    public static final int LIGHTNING_TICKS = 40;
    public static final int SCAN_LIFETIME_TICKS = 200;

    /** 5 GHz superconducting transmons. */
    public static final double QUBIT_FREQUENCY = 5e9;
    /** T₁ at {@link #ROOM_TEMPERATURE} with no noise or radiation, in game seconds. */
    public static final double ROOM_T1 = 600;
    /** Pure dephasing per unit of noise, in 1/s: a running machine one block away halves T₂ at room temperature. */
    public static final double NOISE_DEPHASING = 1 / (2 * ROOM_T1);
    /** Relaxation per Sv/h, in 1/s: 1 Sv/h relaxes as fast as room temperature does. */
    public static final double RADIATION_RELAXATION = 1 / ROOM_T1;
    private static final QubitModel QUBIT_MODEL = QubitModel.calibrated(QUBIT_FREQUENCY, ROOM_TEMPERATURE, ROOM_T1, NOISE_DEPHASING, RADIATION_RELAXATION);

    private static final float PLAINS_CLIMATE = 0.8F;
    private static final int ALTITUDE_COOLING_START = 80;
    private static final int PRUNE_INTERVAL_TICKS = 20;
    private static final SectionSources NO_SOURCES = new SectionSources(List.of(), List.of(), Long.MIN_VALUE);

    private static final Map<ResourceKey<Level>, LevelEnvironment> LEVELS = new HashMap<>();
    private static final List<RadiationSource> RADIATION_SOURCES = new CopyOnWriteArrayList<>();
    /** The blocks with an FE provider registered, found once at startup; only these are asked for FE. */
    private static volatile Set<Block> energyBlocks = Set.of();

    private Environments() {
    }

    public static Environment sample(ServerLevel level, BlockPos pos) {
        LevelEnvironment environment = LEVELS.computeIfAbsent(level.dimension(), key -> new LevelEnvironment());
        long time = level.getGameTime();
        double temperature = climateTemperature(level, pos);
        double noise = environment.lightningNoise(pos, time);
        int sectionX = SectionPos.blockToSectionCoord(pos.getX());
        int sectionY = SectionPos.blockToSectionCoord(pos.getY());
        int sectionZ = SectionPos.blockToSectionCoord(pos.getZ());
        for (int dy = -1; dy <= 1; dy++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    SectionSources sources = environment.sources(level, sectionX + dx, sectionY + dy, sectionZ + dz, time);
                    temperature += sources.heatAt(pos);
                    noise += sources.noiseAt(pos);
                }
            }
        }
        return new Environment(Math.max(MIN_PASSIVE_TEMPERATURE, temperature), noise, radiation(level, pos));
    }

    public static Decoherence decoherence(ServerLevel level, BlockPos pos) {
        return decoherence(sample(level, pos));
    }

    /** Applies the pack's time scale, the same way for ambient samples and storage interiors. */
    public static Decoherence decoherence(Environment environment) {
        return QUBIT_MODEL.decoherence(environment, QMConfig.SERVER.coherenceTimeMultiplier.get());
    }

    public static double climateTemperature(ServerLevel level, BlockPos pos) {
        Biome biome = level.getBiome(pos).value();
        Biome.ClimateSettings climate = biome.getModifiedClimateSettings();
        float temperature = climate.temperatureModifier().modifyTemperature(pos, climate.temperature());
        // Vanilla's cooling above y = 80 (Biome.getHeightAdjustedTemperature) without its noise term, so a reading
        // doesn't jitter from block to block.
        if (pos.getY() > ALTITUDE_COOLING_START) {
            temperature -= (pos.getY() - ALTITUDE_COOLING_START) * 0.05F / 40.0F;
        }
        double kelvin = ROOM_TEMPERATURE + KELVIN_PER_CLIMATE_UNIT * (temperature - PLAINS_CLIMATE);
        return level.dimensionType().ultraWarm() ? kelvin + ULTRAWARM_WARMING : kelvin;
    }

    /**
     * Adds a source of radiation, such as another mod's radiation system.
     */
    public static void registerRadiationSource(RadiationSource source) {
        RADIATION_SOURCES.add(source);
    }

    public static void unregisterRadiationSource(RadiationSource source) {
        RADIATION_SOURCES.remove(source);
    }

    private static double radiation(ServerLevel level, BlockPos pos) {
        double dose = 0;
        for (RadiationSource source : RADIATION_SOURCES) {
            double sourceDose = source.doseRate(level, pos);
            if (sourceDose > 0 && sourceDose < Double.POSITIVE_INFINITY) {
                dose += sourceDose;
            } else if (!(sourceDose == 0)) {
                QuantumMechanics.LOGGER.warn("Ignoring a radiation dose of {} Sv/h at {} from {}", sourceDose, pos, source);
            }
        }
        return dose;
    }

    /**
     * Whether {@code block} has an FE provider registered, so that its block entity may offer FE. A scan asks only these
     * blocks, and skips a section that holds none of them without looking at its block entities.
     */
    public static boolean mayOfferEnergy(Block block) {
        return energyBlocks.contains(block);
    }

    /**
     * Records the blocks with an FE provider. Registered at the lowest priority, so it runs after other mods register
     * theirs.
     */
    public static void onRegisterCapabilities(RegisterCapabilitiesEvent event) {
        Set<Block> blocks = new ReferenceOpenHashSet<>();
        for (Block block : BuiltInRegistries.BLOCK) {
            if (event.isBlockRegistered(Capabilities.EnergyStorage.BLOCK, block)) {
                blocks.add(block);
            }
        }
        energyBlocks = blocks;
    }

    public static void onNeighborNotify(BlockEvent.NeighborNotifyEvent event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LevelEnvironment environment = LEVELS.get(level.dimension());
            if (environment != null) {
                environment.sections.remove(SectionPos.asLong(event.getPos()));
            }
        }
    }

    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof LightningBolt bolt && event.getLevel() instanceof ServerLevel level && !event.loadedFromDisk()) {
            LEVELS.computeIfAbsent(level.dimension(), key -> new LevelEnvironment()).strikes.add(new Strike(bolt.blockPosition(), level.getGameTime()));
        }
    }

    public static void onLevelTick(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && level.getGameTime() % PRUNE_INTERVAL_TICKS == 0) {
            LevelEnvironment environment = LEVELS.get(level.dimension());
            if (environment != null) {
                environment.prune(level.getGameTime());
            }
        }
    }

    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ServerLevel level) {
            LEVELS.remove(level.dimension());
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        LEVELS.clear();
    }

    public static void onDataMapsUpdated(DataMapsUpdatedEvent event) {
        // A reload may change which blocks are sources; every scan has to be done again.
        LEVELS.values().forEach(environment -> environment.sections.clear());
    }

    private record Strike(BlockPos pos, long time) {
    }

    private static final class LevelEnvironment {

        private final Long2ObjectOpenHashMap<SectionSources> sections = new Long2ObjectOpenHashMap<>();
        private final List<Strike> strikes = new ArrayList<>();

        SectionSources sources(ServerLevel level, int sectionX, int sectionY, int sectionZ, long time) {
            long key = SectionPos.asLong(sectionX, sectionY, sectionZ);
            SectionSources cached = sections.get(key);
            if (cached != null && isFresh(cached, time)) {
                return cached;
            }
            if (sectionY < level.getMinSection() || sectionY >= level.getMaxSection()) {
                return NO_SOURCES;
            }
            // Never load a chunk for a reading, and keep nothing for one that isn't loaded: no event would tell us
            // when it loads.
            LevelChunk chunk = level.getChunkSource().getChunkNow(sectionX, sectionZ);
            if (chunk == null) {
                return NO_SOURCES;
            }
            SectionSources scanned = SectionSources.scan(level, chunk, SectionPos.of(sectionX, sectionY, sectionZ), time);
            sections.put(key, scanned);
            return scanned;
        }

        double lightningNoise(BlockPos pos, long time) {
            double noise = 0;
            for (Strike strike : strikes) {
                long age = time - strike.time();
                double distanceSquared = Math.max(1, strike.pos().distSqr(pos));
                if (age >= 0 && age < LIGHTNING_TICKS && distanceSquared <= LIGHTNING_RANGE * LIGHTNING_RANGE) {
                    noise += LIGHTNING_NOISE / distanceSquared;
                }
            }
            return noise;
        }

        void prune(long time) {
            sections.values().removeIf(sources -> !isFresh(sources, time));
            strikes.removeIf(strike -> time - strike.time() >= LIGHTNING_TICKS);
        }

        private static boolean isFresh(SectionSources sources, long time) {
            return time >= sources.scannedAt() && time - sources.scannedAt() < SCAN_LIFETIME_TICKS;
        }
    }
}
