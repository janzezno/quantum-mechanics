package qmech.common.research;

import net.minecraft.resources.ResourceLocation;

/**
 * The local player's research as the server last sent it, and whether it gates content; for display only. Common code,
 * since the payload handler that fills it is registered on both sides.
 */
public final class ClientResearch {

    private static ResearchProgress progress = ResearchProgress.NONE;
    private static boolean gated = true;

    private ClientResearch() {
    }

    public static ResearchProgress progress() {
        return progress;
    }

    public static boolean isUnlocked(ResourceLocation research) {
        return !gated || progress.isComplete(research);
    }

    public static void accept(ResearchProgress progress, boolean gated) {
        ClientResearch.progress = progress;
        ClientResearch.gated = gated;
    }

    public static void clear() {
        progress = ResearchProgress.NONE;
        gated = true;
    }
}
