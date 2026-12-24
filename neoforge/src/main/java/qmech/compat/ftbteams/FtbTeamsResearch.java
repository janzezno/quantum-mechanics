package qmech.compat.ftbteams;

import dev.ftb.mods.ftbteams.api.FTBTeamsAPI;
import dev.ftb.mods.ftbteams.api.Team;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import qmech.common.research.ResearchPools;

/**
 * Research sharing's teams from FTB Teams. A player in no party is in their own player team, whose id is their UUID.
 * Loaded only when FTB Teams is present.
 */
public final class FtbTeamsResearch {

    private FtbTeamsResearch() {
    }

    public static void init() {
        ResearchPools.setTeams(FtbTeamsResearch::teamOf);
    }

    static UUID teamOf(MinecraftServer server, UUID player) {
        FTBTeamsAPI.API api = FTBTeamsAPI.api();
        if (!api.isManagerLoaded()) {
            return player;
        }
        return api.getManager().getTeamForPlayerID(player).map(Team::getId).orElse(player);
    }
}
