package qmech.datagen;

import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.common.data.SoundDefinitionsProvider;
import qmech.QuantumMechanics;
import qmech.common.QMLang;
import qmech.common.registries.QMSoundEvents;

/** Volumes live here rather than in code, so a resource pack with louder or quieter audio can retune them. */
public class QMSoundDefinitionsProvider extends SoundDefinitionsProvider {

    public QMSoundDefinitionsProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, QuantumMechanics.MODID, helper);
    }

    @Override
    public void registerSounds() {
        add(QMSoundEvents.MACHINE_HUM, definition().subtitle(QMLang.SUBTITLE_MACHINE_HUM.key())
                .with(sound(QuantumMechanics.rl("machine_hum")).volume(0.35)));
        add(QMSoundEvents.DETECTOR_CLICK, definition().subtitle(QMLang.SUBTITLE_DETECTOR_CLICK.key())
                .with(sound(QuantumMechanics.rl("detector_click")).volume(0.25)));
        add(QMSoundEvents.MEASUREMENT, definition().subtitle(QMLang.SUBTITLE_MEASUREMENT.key())
                .with(sound(QuantumMechanics.rl("measurement")).volume(0.5)));
        add(QMSoundEvents.SCANNER_FIND, definition().subtitle(QMLang.SUBTITLE_SCANNER_FIND.key())
                .with(sound(QuantumMechanics.rl("scanner_find")).volume(0.6)));
        add(QMSoundEvents.SCANNER_NOTHING, definition().subtitle(QMLang.SUBTITLE_SCANNER_NOTHING.key())
                .with(sound(QuantumMechanics.rl("scanner_nothing")).volume(0.6)));
    }
}
