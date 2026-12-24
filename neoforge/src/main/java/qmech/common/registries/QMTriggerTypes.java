package qmech.common.registries;

import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import qmech.QuantumMechanics;
import qmech.common.research.ResearchCompletedTrigger;

public final class QMTriggerTypes {

    public static final DeferredRegister<CriterionTrigger<?>> TRIGGER_TYPES = DeferredRegister.create(Registries.TRIGGER_TYPE, QuantumMechanics.MODID);

    public static final DeferredHolder<CriterionTrigger<?>, ResearchCompletedTrigger> RESEARCH_COMPLETED = TRIGGER_TYPES.register("research_completed",
            ResearchCompletedTrigger::new);

    private QMTriggerTypes() {
    }
}
