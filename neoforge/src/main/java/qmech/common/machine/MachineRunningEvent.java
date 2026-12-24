package qmech.common.machine;

import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.Event;

/** Posted on the client for each active machine with a running sound, so common code never names client sound classes. */
public final class MachineRunningEvent extends Event {

    private final MachineBlockEntity machine;
    private final SoundEvent sound;

    public MachineRunningEvent(MachineBlockEntity machine, SoundEvent sound) {
        this.machine = machine;
        this.sound = sound;
    }

    public MachineBlockEntity machine() {
        return machine;
    }

    public SoundEvent sound() {
        return sound;
    }
}
