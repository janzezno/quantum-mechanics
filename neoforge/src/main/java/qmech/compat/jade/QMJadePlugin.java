package qmech.compat.jade;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.beamline.DetectionScreenBlock;
import qmech.common.beamline.PhotoelectricCellBlock;
import qmech.common.beamline.QuantumAnalyzerBlock;
import qmech.common.beamline.SinglePhotonDetectorBlock;
import qmech.common.beamline.SpinDetectorBlock;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.MachineInventory;
import qmech.common.qubit.QubitCellItem;
import qmech.common.qubit.QubitStorageBlockEntity;
import qmech.common.registries.QMItems;
import qmech.common.scanner.ScannerDockBlockEntity;
import snownee.jade.api.Accessor;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;
import snownee.jade.api.view.HideThingsExtensionProvider;
import snownee.jade.api.view.ItemView;
import snownee.jade.api.view.ViewGroup;

@WailaPlugin
public final class QMJadePlugin implements IWailaPlugin {

    private static final List<Class<? extends Block>> BLOCKS = List.of(MachineBlock.class, DetectionScreenBlock.class, QuantumAnalyzerBlock.class,
            PhotoelectricCellBlock.class, SpinDetectorBlock.class, SinglePhotonDetectorBlock.class);

    @Override
    public void register(IWailaCommonRegistration registration) {
        for (Class<? extends Block> block : BLOCKS) {
            registration.registerBlockDataProvider(Readings.INSTANCE, block);
        }
        registration.registerItemStorage(new CellPreview(), MachineBlockEntity.class);
        // Both machines register the base class's FE capability but have zero capacity.
        registration.registerEnergyStorage(HideThingsExtensionProvider.instance(), QubitStorageBlockEntity.class);
        registration.registerEnergyStorage(HideThingsExtensionProvider.instance(), ScannerDockBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        for (Class<? extends Block> block : BLOCKS) {
            registration.registerBlockComponent(Readings.INSTANCE, block);
        }
    }

    private enum Readings implements IServerDataProvider<BlockAccessor>, IBlockComponentProvider {
        INSTANCE;

        private static final ResourceLocation ID = QuantumMechanics.rl("readings");
        private static final JadeReading[] LINES = JadeReading.values();

        @Override
        public ResourceLocation getUid() {
            return ID;
        }

        @Override
        public void appendServerData(CompoundTag tag, BlockAccessor accessor) {
            CompoundTag data = JadeReading.read(accessor.getLevel(), accessor.getPosition());
            if (!data.isEmpty()) {
                tag.put(ID.toString(), data);
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData().getCompound(ID.toString());
            for (JadeReading reading : LINES) {
                if (data.contains(reading.name())) {
                    tooltip.add(reading.line(data));
                }
            }
        }
    }

    /**
     * Jade falls back to its own inventory preview on null, which would group prepared cells by their hidden components and
     * send a whole scanner magazine.
     */
    private static final class CellPreview extends HideThingsExtensionProvider<ItemStack, ItemView> {
        @Override
        @Nullable
        public List<ViewGroup<ItemStack>> getGroups(Accessor<?> accessor) {
            if (accessor.getTarget() instanceof MachineBlockEntity machine) {
                MachineInventory inventory = machine.inventory();
                for (int slot = 0; slot < inventory.getSlots(); slot++) {
                    ItemStack stack = inventory.getStackInSlot(slot);
                    if (stack.getItem() instanceof QubitCellItem || stack.is(QMItems.QUANTUM_SCANNER.get())) {
                        return List.of();
                    }
                }
            }
            return null;
        }
    }
}
