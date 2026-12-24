package qmech.common.research;

import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;

/**
 * Where a player stands on one research: what the guide shows on a section that research unlocks.
 *
 * @param missing empty unless {@link State#NEEDS_PREREQUISITES}
 */
public record ResearchStatus(ResourceLocation research, State state, List<ResourceLocation> missing) {

    public ResearchStatus {
        missing = List.copyOf(missing);
    }

    public static ResearchStatus of(Map<ResourceLocation, ResearchDefinition> definitions, ResearchProgress progress, ResourceLocation research) {
        ResearchDefinition definition = definitions.get(research);
        if (definition == null) {
            // Locked, like a Laboratory recipe naming research that doesn't exist: nobody can complete it.
            return new ResearchStatus(research, State.UNKNOWN, List.of());
        }
        if (progress.isComplete(research)) {
            return new ResearchStatus(research, State.COMPLETE, List.of());
        }
        List<ResourceLocation> missing = definition.prerequisites().stream().filter(prerequisite -> !progress.isComplete(prerequisite)).toList();
        return new ResearchStatus(research, missing.isEmpty() ? State.AVAILABLE : State.NEEDS_PREREQUISITES, missing);
    }

    public boolean unlocked() {
        return state == State.COMPLETE;
    }

    public enum State {
        COMPLETE,
        AVAILABLE,
        NEEDS_PREREQUISITES,
        UNKNOWN
    }
}
