package qmech.common.research;

import com.mojang.serialization.Codec;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;

/**
 * Every research pool's research, in {@code data/qmech_research.dat} of the overworld. Kept by the server, not on the
 * player, so it is there while the player is offline (a Workbench crafts for its owner) and survives death. The map is
 * still saved as {@code players}, which every pool was before research could be shared. Only {@link Research} changes it.
 */
public final class ResearchSavedData extends SavedData {

    static final String NAME = "qmech_research";

    private static final String TAG_PLAYERS = "players";
    private static final Codec<Map<UUID, ResearchProgress>> PLAYERS_CODEC = Codec.unboundedMap(UUIDUtil.STRING_CODEC, ResearchProgress.CODEC);
    public static final Factory<ResearchSavedData> FACTORY = new Factory<>(ResearchSavedData::new, ResearchSavedData::load);

    private final Map<UUID, ResearchProgress> pools = new HashMap<>();
    /** What each online player was last sent, for {@link Research#onServerTick}. Not saved. */
    private final Map<UUID, Sent> sent = new HashMap<>();

    private ResearchSavedData() {
    }

    public static ResearchSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public ResearchProgress get(UUID pool) {
        return pools.getOrDefault(pool, ResearchProgress.NONE);
    }

    void set(UUID pool, ResearchProgress progress) {
        if (progress.equals(get(pool))) {
            return;
        }
        if (progress.equals(ResearchProgress.NONE)) {
            pools.remove(pool);
        } else {
            pools.put(pool, progress);
        }
        setDirty();
    }

    @Nullable
    Sent sent(UUID player) {
        return sent.get(player);
    }

    void noteSent(UUID player, Sent what) {
        sent.put(player, what);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        PLAYERS_CODEC.encodeStart(NbtOps.INSTANCE, pools)
                .resultOrPartial(error -> QuantumMechanics.LOGGER.error("Could not save research: {}", error))
                .ifPresent(players -> tag.put(TAG_PLAYERS, players));
        return tag;
    }

    private static ResearchSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        ResearchSavedData data = new ResearchSavedData();
        PLAYERS_CODEC.parse(NbtOps.INSTANCE, tag.get(TAG_PLAYERS))
                .resultOrPartial(error -> QuantumMechanics.LOGGER.error("Could not load some research: {}", error))
                .ifPresent(data.pools::putAll);
        return data;
    }

    record Sent(UUID pool, boolean gated) {
    }
}
