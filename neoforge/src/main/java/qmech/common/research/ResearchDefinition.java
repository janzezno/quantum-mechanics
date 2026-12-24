package qmech.common.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * A research, from the {@code qmech:research} datapack registry: its prerequisites and the experiment results that
 * complete it. Gated content names the research it needs (a Laboratory recipe's {@code research} field), so a research
 * doesn't list what it unlocks. Its name and description are the translation keys {@code research.<namespace>.<path>}
 * and {@code research.<namespace>.<path>.description}.
 * <p>
 * JSON, at {@code data/<namespace>/qmech/research/<path>.json}:
 * <pre>{@code
 * {
 *   "icon": "qmech:detection_screen",
 *   "prerequisites": ["qmech:photoelectric_effect"],  // optional
 *   "criteria": [{"type": "qmech:double_slit", ...}]   // see ExperimentCriterion; at least one
 * }
 * }</pre>
 * Each criterion needs a result of its own: one result never meets two criteria of the same research.
 */
public record ResearchDefinition(Item icon, List<ResourceLocation> prerequisites, List<ExperimentCriterion> criteria) {

    public static final Codec<ResearchDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("icon").forGetter(ResearchDefinition::icon),
            ResourceLocation.CODEC.listOf().optionalFieldOf("prerequisites", List.of()).forGetter(ResearchDefinition::prerequisites),
            ExperimentCriterion.CODEC.listOf(1, Integer.MAX_VALUE).fieldOf("criteria").forGetter(ResearchDefinition::criteria)
    ).apply(instance, ResearchDefinition::new));

    public ResearchDefinition {
        prerequisites = List.copyOf(prerequisites);
        criteria = List.copyOf(criteria);
    }

    public static String nameKey(ResourceLocation id) {
        return id.toLanguageKey("research");
    }

    public static String descriptionKey(ResourceLocation id) {
        return id.toLanguageKey("research", "description");
    }

    /** Its id when no language file names it, as for research a datapack adds without a resource pack. */
    public static MutableComponent name(ResourceLocation id) {
        return Component.translatableWithFallback(nameKey(id), id.toString());
    }

    public static MutableComponent description(ResourceLocation id) {
        return Component.translatableWithFallback(descriptionKey(id), "");
    }
}
