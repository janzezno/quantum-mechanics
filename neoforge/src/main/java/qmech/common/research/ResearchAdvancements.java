package qmech.common.research;

import java.util.Map;
import java.util.Set;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.CriterionProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import qmech.common.registries.QMTriggerTypes;

/**
 * Keeps players' {@code qmech:research_completed} criteria in step with the research that counts for them: gained when
 * anyone in their pool completes it, lost when it goes (revoked, or out of reach after a team or sharing change).
 * Advancements follow completion, not the gates switch. {@link Research#sync} calls {@link #update}; a datapack reload
 * rebuilds advancements from their files, so {@link #onDatapackSync} updates them again.
 */
public final class ResearchAdvancements {

    private ResearchAdvancements() {
    }

    public static void onDatapackSync(OnDatapackSyncEvent event) {
        event.getRelevantPlayers().forEach(ResearchAdvancements::update);
    }

    /** Only the research criterion is taken back, so an advancement that also asks for something else keeps that part. */
    public static void update(ServerPlayer player) {
        Set<ResourceLocation> completed = Research.progress(player.server, player.getUUID()).completed();
        ResearchCompletedTrigger trigger = QMTriggerTypes.RESEARCH_COMPLETED.get();
        PlayerAdvancements advancements = player.getAdvancements();
        for (AdvancementHolder advancement : player.server.getAdvancements().getAllAdvancements()) {
            for (Map.Entry<String, Criterion<?>> entry : advancement.value().criteria().entrySet()) {
                if (entry.getValue().trigger() == trigger
                        && entry.getValue().triggerInstance() instanceof ResearchCompletedTrigger.TriggerInstance instance
                        && !holds(instance, completed)
                        && isMet(advancements.getOrStartProgress(advancement), entry.getKey())) {
                    advancements.revoke(advancement, entry.getKey());
                }
            }
        }
        for (ResourceLocation research : completed) {
            trigger.trigger(player, research);
        }
    }

    private static boolean holds(ResearchCompletedTrigger.TriggerInstance instance, Set<ResourceLocation> completed) {
        return instance.research().map(completed::contains).orElse(!completed.isEmpty());
    }

    private static boolean isMet(AdvancementProgress progress, String criterion) {
        CriterionProgress criterionProgress = progress.getCriterion(criterion);
        return criterionProgress != null && criterionProgress.isDone();
    }
}
