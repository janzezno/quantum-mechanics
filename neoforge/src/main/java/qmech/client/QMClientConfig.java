package qmech.client;

import net.neoforged.neoforge.common.ModConfigSpec;
import qmech.common.QMLang;

public final class QMClientConfig {

    public static final ModConfigSpec.DoubleValue MACHINE_HUM_VOLUME;
    public static final ModConfigSpec SPEC;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        builder.translation(QMLang.CONFIG_SOUNDS.key()).push("sounds");
        MACHINE_HUM_VOLUME = builder
                .comment("Volume of the hum working machines make, from 0 (off) to 1. The game's Blocks volume applies on top.")
                .translation(QMLang.CONFIG_MACHINE_HUM_VOLUME.key())
                .defineInRange("machineHumVolume", 1.0, 0.0, 1.0);
        builder.pop();
        SPEC = builder.build();
    }

    private QMClientConfig() {
    }

    public static float machineHumVolume() {
        return SPEC.isLoaded() ? MACHINE_HUM_VOLUME.get().floatValue() : 0.0F;
    }
}
