package qmech.common.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import qmech.common.registries.QMTriggerTypes;

/**
 * The advancement criterion {@code qmech:research_completed}: met while a research counts as complete for the player,
 * whoever in their pool completed it, and taken back when the research goes. Packs use it for their own research;
 * without {@code research} any research meets it:
 *
 * <pre>{@code
 * "criteria": {
 *   "done": {
 *     "trigger": "qmech:research_completed",
 *     "conditions": { "research": "mypack:cold_atoms" }
 *   }
 * }
 * }</pre>
 */
public class ResearchCompletedTrigger extends SimpleCriterionTrigger<ResearchCompletedTrigger.TriggerInstance> {

    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, ResourceLocation research) {
        trigger(player, instance -> instance.matches(research));
    }

    /**
     * @param research the research it asks for, or empty for any
     */
    public record TriggerInstance(Optional<ContextAwarePredicate> player, Optional<ResourceLocation> research) implements SimpleInstance {

        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
                ResourceLocation.CODEC.optionalFieldOf("research").forGetter(TriggerInstance::research)
        ).apply(instance, TriggerInstance::new));

        public static Criterion<TriggerInstance> completed(ResourceLocation research) {
            return QMTriggerTypes.RESEARCH_COMPLETED.get().createCriterion(new TriggerInstance(Optional.empty(), Optional.of(research)));
        }

        public boolean matches(ResourceLocation completed) {
            return research.map(completed::equals).orElse(true);
        }
    }
}
