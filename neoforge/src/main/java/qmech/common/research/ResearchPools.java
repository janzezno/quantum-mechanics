package qmech.common.research;

import java.util.Objects;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import qmech.common.QMConfig;

/**
 * Which research pool counts for a player under {@link ResearchSharing}: the player's own UUID, their team's, or
 * {@link #SERVER_POOL}. Pools sit side by side in {@link ResearchSavedData}, so switching modes loses none. An FTB Teams
 * player team has its player's UUID, so a player in no party keeps their research in team mode.
 */
public final class ResearchPools {

    /** The one pool of {@link ResearchSharing#SERVER}. No player or team has this UUID. */
    public static final UUID SERVER_POOL = new UUID(0L, 0L);

    /** Everyone on their own: what team mode falls back to without a team mod. */
    private static final Teams NO_TEAMS = (server, player) -> player;

    private static Teams teams = NO_TEAMS;

    private ResearchPools() {
    }

    public static UUID poolOf(MinecraftServer server, UUID player) {
        return switch (QMConfig.SERVER.researchSharing.get()) {
            case PLAYER -> player;
            case TEAM -> teams.teamOf(server, player);
            case SERVER -> SERVER_POOL;
        };
    }

    public static boolean share(MinecraftServer server, UUID player, UUID other) {
        return poolOf(server, player).equals(poolOf(server, other));
    }

    /** Without a team mod, team mode keeps each player apart. */
    public static boolean hasTeams() {
        return teams != NO_TEAMS;
    }

    /** {@code qmech.compat.ftbteams} sets it on start, GameTests for a while. Returns the teams set before. */
    public static Teams setTeams(Teams teams) {
        Teams previous = ResearchPools.teams;
        ResearchPools.teams = Objects.requireNonNull(teams);
        return previous;
    }

    @FunctionalInterface
    public interface Teams {

        /** {@code player} itself for a player in no team. Works for offline players. */
        UUID teamOf(MinecraftServer server, UUID player);
    }
}
