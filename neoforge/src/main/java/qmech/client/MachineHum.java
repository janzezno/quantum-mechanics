package qmech.client;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.level.LevelEvent;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.MachineRunningEvent;

public final class MachineHum extends AbstractTickableSoundInstance {

    /** Past this distance a hum is inaudible (linear attenuation over 16 blocks), so it gives up its channel. */
    private static final double RANGE = 24.0;

    private static final Map<BlockPos, MachineHum> PLAYING = new HashMap<>();

    private final MachineBlockEntity machine;

    private MachineHum(MachineBlockEntity machine, SoundEvent sound) {
        super(sound, SoundSource.BLOCKS, machine.getLevel().getRandom());
        this.machine = machine;
        Vec3 centre = Vec3.atCenterOf(machine.getBlockPos());
        this.x = centre.x;
        this.y = centre.y;
        this.z = centre.z;
        this.looping = true;
        this.delay = 0;
        this.volume = QMClientConfig.machineHumVolume();
    }

    static void onMachineRunning(MachineRunningEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        MachineBlockEntity machine = event.machine();
        if (minecraft.player == null || machine.getLevel() != minecraft.level || QMClientConfig.machineHumVolume() <= 0.0F || !inRange(machine)) {
            return;
        }
        SoundManager sounds = minecraft.getSoundManager();
        MachineHum playing = PLAYING.get(machine.getBlockPos());
        // The sound engine may drop a loop without a last tick (a sound reload, too many channels).
        if (playing != null && playing.machine == machine && !playing.isStopped() && sounds.isActive(playing)) {
            return;
        }
        MachineHum hum = new MachineHum(machine, event.sound());
        PLAYING.put(machine.getBlockPos().immutable(), hum);
        sounds.play(hum);
    }

    static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            PLAYING.clear();
        }
    }

    @Override
    public void tick() {
        BlockState state = machine.getBlockState();
        float volume = QMClientConfig.machineHumVolume();
        if (machine.isRemoved() || machine.getLevel() != Minecraft.getInstance().level || !state.hasProperty(MachineBlock.ACTIVE)
                || !state.getValue(MachineBlock.ACTIVE) || volume <= 0.0F || !inRange(machine)) {
            stop();
            PLAYING.remove(machine.getBlockPos(), this);
            return;
        }
        this.volume = volume;
    }

    private static boolean inRange(MachineBlockEntity machine) {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.player != null && minecraft.player.distanceToSqr(Vec3.atCenterOf(machine.getBlockPos())) <= RANGE * RANGE;
    }
}
