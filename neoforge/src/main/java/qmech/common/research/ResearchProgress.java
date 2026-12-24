package qmech.common.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import net.minecraft.resources.ResourceLocation;

/**
 * One pool's research: what it has completed, and which criteria of unfinished research its results already meet.
 * Met criteria are stored by index, so a datapack that reorders a definition's criteria shuffles partial progress, never
 * completed research.
 */
public record ResearchProgress(Set<ResourceLocation> completed, Map<ResourceLocation, Set<Integer>> partial) {

    public static final ResearchProgress NONE = new ResearchProgress(Set.of(), Map.of());

    public static final Codec<ResearchProgress> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.listOf().<Set<ResourceLocation>>xmap(Set::copyOf, ResearchProgress::sorted)
                    .optionalFieldOf("completed", Set.of()).forGetter(ResearchProgress::completed),
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT.listOf().<Set<Integer>>xmap(Set::copyOf, set -> List.copyOf(new TreeSet<>(set))))
                    .optionalFieldOf("partial", Map.of()).forGetter(ResearchProgress::partial)
    ).apply(instance, ResearchProgress::new));

    public ResearchProgress {
        completed = Set.copyOf(completed);
        Map<ResourceLocation, Set<Integer>> copy = new HashMap<>();
        for (Map.Entry<ResourceLocation, Set<Integer>> entry : partial.entrySet()) {
            if (!entry.getValue().isEmpty() && !completed.contains(entry.getKey())) {
                copy.put(entry.getKey(), Set.copyOf(entry.getValue()));
            }
        }
        partial = Map.copyOf(copy);
    }

    public boolean isComplete(ResourceLocation research) {
        return completed.contains(research);
    }

    public Set<Integer> metCriteria(ResourceLocation research) {
        return partial.getOrDefault(research, Set.of());
    }

    public ResearchProgress complete(ResourceLocation research) {
        Set<ResourceLocation> newCompleted = new HashSet<>(completed);
        newCompleted.add(research);
        return new ResearchProgress(newCompleted, partial);
    }

    public ResearchProgress meet(ResourceLocation research, int criterion) {
        Map<ResourceLocation, Set<Integer>> newPartial = new HashMap<>(partial);
        Set<Integer> met = new HashSet<>(metCriteria(research));
        met.add(criterion);
        newPartial.put(research, met);
        return new ResearchProgress(completed, newPartial);
    }

    public ResearchProgress revoke(ResourceLocation research) {
        Set<ResourceLocation> newCompleted = new HashSet<>(completed);
        newCompleted.remove(research);
        Map<ResourceLocation, Set<Integer>> newPartial = new HashMap<>(partial);
        newPartial.remove(research);
        return new ResearchProgress(newCompleted, newPartial);
    }

    // Saved in order, so the same progress always saves the same way.
    private static List<ResourceLocation> sorted(Set<ResourceLocation> ids) {
        return List.copyOf(new TreeSet<>(ids));
    }
}
