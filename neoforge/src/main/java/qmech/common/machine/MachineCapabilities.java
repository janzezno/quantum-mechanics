package qmech.common.machine;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import qmech.common.environment.CryostatPortBlockEntity;
import qmech.common.registries.QMBlockEntityTypes;

public final class MachineCapabilities {

    private MachineCapabilities() {
    }

    public static void register(RegisterCapabilitiesEvent event) {
        registerMachine(event, QMBlockEntityTypes.BASIC_GENERATOR.get());
        registerMachine(event, QMBlockEntityTypes.LABORATORY_WORKBENCH.get());
        registerMachine(event, QMBlockEntityTypes.MINERAL_DIGESTER.get());
        registerMachine(event, QMBlockEntityTypes.RESEARCH_STATION.get());
        registerMachine(event, QMBlockEntityTypes.LIGHT_SOURCE.get());
        registerMachine(event, QMBlockEntityTypes.LASER_EMITTER.get());
        registerMachine(event, QMBlockEntityTypes.ELECTRON_GUN.get());
        registerMachine(event, QMBlockEntityTypes.ATOM_OVEN.get());
        registerMachine(event, QMBlockEntityTypes.QUBIT_GENERATOR.get());
        registerMachine(event, QMBlockEntityTypes.GATE_STATION.get());
        registerMachine(event, QMBlockEntityTypes.MEASUREMENT_CHAMBER.get());
        registerMachine(event, QMBlockEntityTypes.BLOCH_VIEWER.get());
        registerMachine(event, QMBlockEntityTypes.QUBIT_STORAGE.get());
        registerMachine(event, QMBlockEntityTypes.SCANNER_DOCK.get());
        registerMachine(event, QMBlockEntityTypes.CRYOCOOLER.get());
        registerMachine(event, QMBlockEntityTypes.DILUTION_REFRIGERATOR.get());
        registerMachine(event, QMBlockEntityTypes.ENTANGLEMENT_SOURCE.get());
        registerMachine(event, QMBlockEntityTypes.BELL_TEST_APPARATUS.get());
        registerMachine(event, QMBlockEntityTypes.PHOTONIC_GENERATOR.get());
        registerMachine(event, QMBlockEntityTypes.POWER_LASER.get());
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, QMBlockEntityTypes.CRYOSTAT_PORT.get(), CryostatPortBlockEntity::energyCapability);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, QMBlockEntityTypes.CRYOSTAT_PORT.get(), CryostatPortBlockEntity::itemCapability);
    }

    private static <M extends MachineBlockEntity> void registerMachine(RegisterCapabilitiesEvent event, BlockEntityType<M> type) {
        event.registerBlockEntity(Capabilities.EnergyStorage.BLOCK, type, MachineBlockEntity::energyCapability);
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, type, MachineBlockEntity::itemCapability);
    }
}
