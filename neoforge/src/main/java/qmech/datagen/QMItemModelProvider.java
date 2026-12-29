package qmech.datagen;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelBuilder;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import qmech.QuantumMechanics;
import qmech.common.registries.QMItems;
import qmech.common.scanner.QuantumScannerItem;

public class QMItemModelProvider extends ItemModelProvider {

    public QMItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, QuantumMechanics.MODID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        basicItem(QMItems.LABORATORY_MANUAL.get());
        basicItem(QMItems.RAW_NIOBIUM.get());
        basicItem(QMItems.NIOBIUM_INGOT.get());
        basicItem(QMItems.NIOBIUM_DUST.get());
        basicItem(QMItems.SILICON.get());
        basicItem(QMItems.RAW_MONAZITE.get());
        basicItem(QMItems.MONAZITE_DUST.get());
        basicItem(QMItems.RARE_EARTH_OXIDE.get());
        basicItem(QMItems.GAS_CANISTER.get());
        basicItem(QMItems.HELIUM_CANISTER.get());
        basicItem(QMItems.SELENIUM.get());
        basicItem(QMItems.SILICON_SOLAR_CELL.get());
        basicItem(QMItems.SELENIUM_SOLAR_CELL.get());
        basicItem(QMItems.RESEARCH_DATA.get());
        basicItem(QMItems.QUBIT_CELL.get());
        basicItem(QMItems.QUBIT_CARTRIDGE.get());
        quantumScanner();
        basicItem(QMItems.RESEARCH_PAPER.get());
    }

    /** The last override wins, so frame 0 also covers the top of the turn. */
    private void quantumScanner() {
        int frames = QuantumScannerItem.NEEDLE_FRAMES;
        List<ItemModelBuilder> models = new ArrayList<>();
        for (int frame = 0; frame < frames; frame++) {
            models.add(basicItem(modLoc(String.format(Locale.ROOT, "quantum_scanner_%02d", frame))));
        }
        ItemModelBuilder scanner = withExistingParent("quantum_scanner", mcLoc("item/generated")).texture("layer0", modLoc("item/quantum_scanner_00"));
        for (int frame = 1; frame <= frames; frame++) {
            scanner.override().predicate(QuantumScannerItem.NEEDLE, (frame - 0.5F) / frames).model(models.get(frame % frames)).end();
        }
    }
}
