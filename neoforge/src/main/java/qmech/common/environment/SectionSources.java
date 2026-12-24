package qmech.common.environment;

import it.unimi.dsi.fastutil.objects.Reference2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.jetbrains.annotations.Nullable;
import qmech.common.registries.QMDataMaps;

/**
 * The heat and noise sources in one chunk section, as found by a scan of its blocks. {@link Environments} keeps one per
 * section and scans again when a block in the section changes.
 *
 * @param heat      blocks that warm or cool, with their change one block away in K
 * @param noise     blocks that make electromagnetic noise, with their noise one block away
 * @param scannedAt the game time of the scan
 */
record SectionSources(List<Source> heat, List<Source> noise, long scannedAt) {

    record Source(BlockPos pos, double amount) {
    }

    /** The blocks in the data maps, then the FE holders with no noise entry; the palette checks skip most sections. */
    static SectionSources scan(ServerLevel level, LevelChunk chunk, SectionPos sectionPos, long time) {
        List<Source> heat = new ArrayList<>();
        List<Source> noise = new ArrayList<>();
        LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(sectionPos.y()));
        if (section.hasOnlyAir()) {
            return new SectionSources(List.of(), List.of(), time);
        }
        if (section.maybeHas(SectionSources::mayBeSource)) {
            scanMappedBlocks(section, sectionPos, heat, noise);
        }
        if (section.maybeHas(state -> Environments.mayOfferEnergy(state.getBlock()))) {
            scanEnergyHolders(level, chunk, sectionPos, noise);
        }
        return new SectionSources(List.copyOf(heat), List.copyOf(noise), time);
    }

    private static void scanMappedBlocks(LevelChunkSection section, SectionPos sectionPos, List<Source> heat, List<Source> noise) {
        // A section holds few distinct states, and a data map lookup costs far more than an identity map's.
        Reference2ObjectOpenHashMap<BlockState, Strengths> strengths = new Reference2ObjectOpenHashMap<>();
        for (int y = 0; y < SectionPos.SECTION_SIZE; y++) {
            for (int z = 0; z < SectionPos.SECTION_SIZE; z++) {
                for (int x = 0; x < SectionPos.SECTION_SIZE; x++) {
                    Strengths strength = strengths.computeIfAbsent(section.getBlockState(x, y, z), SectionSources::strengths);
                    if (strength == Strengths.NONE) {
                        continue;
                    }
                    BlockPos pos = sectionPos.origin().offset(x, y, z);
                    if (strength.heat() != 0) {
                        heat.add(new Source(pos, strength.heat()));
                    }
                    if (strength.noise() != 0) {
                        noise.add(new Source(pos, strength.noise()));
                    }
                }
            }
        }
    }

    /** A chunk keeps its block entities in one map, so this walks the chunk's and skips other sections'. */
    private static void scanEnergyHolders(ServerLevel level, LevelChunk chunk, SectionPos sectionPos, List<Source> noise) {
        for (BlockEntity blockEntity : chunk.getBlockEntities().values()) {
            BlockPos pos = blockEntity.getBlockPos();
            if (SectionPos.blockToSectionCoord(pos.getY()) != sectionPos.y() || blockEntity.isRemoved()) {
                continue;
            }
            BlockState state = blockEntity.getBlockState();
            // Most block entities (chests, signs) have no FE provider at all, and asking each side would cost seven lookups.
            if (Environments.mayOfferEnergy(state.getBlock()) && noiseSource(state) == null && isOn(state)
                    && offersEnergy(level, pos, state, blockEntity)) {
                noise.add(new Source(pos, Environments.ENERGY_HOLDER_NOISE));
            }
        }
    }

    private static boolean offersEnergy(ServerLevel level, BlockPos pos, BlockState state, BlockEntity blockEntity) {
        if (level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, state, blockEntity, null) != null) {
            return true;
        }
        for (Direction side : Direction.values()) {
            if (level.getCapability(Capabilities.EnergyStorage.BLOCK, pos, state, blockEntity, side) != null) {
                return true;
            }
        }
        return false;
    }

    double heatAt(BlockPos pos) {
        return sumAt(heat, pos);
    }

    double noiseAt(BlockPos pos) {
        return sumAt(noise, pos);
    }

    private static double sumAt(List<Source> sources, BlockPos pos) {
        double sum = 0;
        for (Source source : sources) {
            double distanceSquared = source.pos().distSqr(pos);
            // A block is not its own surroundings.
            if (distanceSquared > 0 && distanceSquared <= Environments.SOURCE_RANGE * Environments.SOURCE_RANGE) {
                sum += source.amount() / distanceSquared;
            }
        }
        return sum;
    }

    private static Strengths strengths(BlockState state) {
        if (!mayBeSource(state) || !isOn(state)) {
            return Strengths.NONE;
        }
        HeatSource heatSource = heatSource(state);
        NoiseSource noiseSource = noiseSource(state);
        return new Strengths(heatSource != null ? heatSource.temperatureChange() : 0, noiseSource != null ? noiseSource.noise() : 0);
    }

    private record Strengths(double heat, double noise) {

        static final Strengths NONE = new Strengths(0, 0);
    }

    private static boolean mayBeSource(BlockState state) {
        return heatSource(state) != null || noiseSource(state) != null;
    }

    @Nullable
    private static HeatSource heatSource(BlockState state) {
        return state.getBlockHolder().getData(QMDataMaps.HEAT_SOURCES);
    }

    @Nullable
    private static NoiseSource noiseSource(BlockState state) {
        return state.getBlockHolder().getData(QMDataMaps.EM_NOISE_SOURCES);
    }

    /**
     * Whether a source is running: a block with a {@code lit}, {@code active} or {@code powered} property counts only
     * while it is true ({@code powered} is how AE2 says a device has grid power). The properties are matched by name,
     * because a block state looks its properties up by identity and other mods define their own.
     */
    static boolean isOn(BlockState state) {
        for (Map.Entry<Property<?>, Comparable<?>> entry : state.getValues().entrySet()) {
            String name = entry.getKey().getName();
            if ((name.equals("lit") || name.equals("active") || name.equals("powered")) && Boolean.FALSE.equals(entry.getValue())) {
                return false;
            }
        }
        return true;
    }
}
