package qmech.common.research;

import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.TranslatableEnum;
import qmech.common.QMLang;

/** The server config's {@code research.sharing}: which research pool counts for a player ({@link ResearchPools#poolOf}). */
public enum ResearchSharing implements TranslatableEnum {
    PLAYER,
    /**
     * The team owns its research: a member who joins gets all of it, one who leaves keeps none. Teams are FTB Teams
     * parties; a player in none, or a server without FTB Teams, counts as a team of one.
     */
    TEAM,
    SERVER;

    @Override
    public Component getTranslatedName() {
        return switch (this) {
            case PLAYER -> QMLang.CONFIG_SHARING_PLAYER.translate();
            case TEAM -> QMLang.CONFIG_SHARING_TEAM.translate();
            case SERVER -> QMLang.CONFIG_SHARING_SERVER.translate();
        };
    }
}
