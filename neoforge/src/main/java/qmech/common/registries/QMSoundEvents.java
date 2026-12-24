package qmech.common.registries;

import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import qmech.QuantumMechanics;

public final class QMSoundEvents {

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, QuantumMechanics.MODID);

    public static final DeferredHolder<SoundEvent, SoundEvent> MACHINE_HUM = register("machine_hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> DETECTOR_CLICK = register("detector_click");
    public static final DeferredHolder<SoundEvent, SoundEvent> MEASUREMENT = register("measurement");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCANNER_FIND = register("scanner_find");
    public static final DeferredHolder<SoundEvent, SoundEvent> SCANNER_NOTHING = register("scanner_nothing");

    public static final List<DeferredHolder<SoundEvent, SoundEvent>> ALL = List.of(MACHINE_HUM, DETECTOR_CLICK, MEASUREMENT, SCANNER_FIND, SCANNER_NOTHING);

    private QMSoundEvents() {
    }

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(QuantumMechanics.rl(name)));
    }
}
