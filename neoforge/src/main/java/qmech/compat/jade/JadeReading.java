package qmech.compat.jade;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import qmech.common.QMLang;
import qmech.common.beamline.DetectionScreenBlockEntity;
import qmech.common.beamline.LaserEmitterBlockEntity;
import qmech.common.beamline.PhotoelectricCellBlockEntity;
import qmech.common.beamline.QuantumAnalyzerBlock;
import qmech.common.beamline.SinglePhotonDetectorBlockEntity;
import qmech.common.beamline.SpinDetectorBlockEntity;
import qmech.common.energy.BasicGeneratorBlockEntity;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.MachineInventory;
import qmech.common.materials.MineralDigesterBlockEntity;
import qmech.common.qubit.BellTestApparatusBlockEntity;
import qmech.common.qubit.BlochViewerBlockEntity;
import qmech.common.qubit.EntanglementSourceBlockEntity;
import qmech.common.qubit.MeasurementChamberBlockEntity;
import qmech.common.qubit.QubitCellItem;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.research.ResearchStationBlockEntity;
import qmech.common.scanner.ProbeMagazine;

/** A missing number hides its line, so a detector with zero hits can still show a dark port. */
public enum JadeReading {
    PROGRESS(QMLang.PROGRESS),
    FUEL(QMLang.JADE_FUEL),
    SENT(QMLang.PORT_EMITTED),
    HITS(QMLang.HITS),
    PHOTONS(QMLang.CELL_PHOTONS),
    ELECTRONS(QMLang.CELL_ELECTRONS),
    ATOMS(QMLang.SPIN_ATOMS),
    MEASUREMENTS(QMLang.MEASUREMENT_COUNTED),
    PAIR_QUALITY(QMLang.JADE_PAIR_QUALITY),
    PREPARED(QMLang.JADE_PREPARED),
    EMPTY(QMLang.JADE_EMPTY);

    private final QMLang label;

    JadeReading(QMLang label) {
        this.label = label;
    }

    Component line(CompoundTag data) {
        return label.translate(data.getLong(name()));
    }

    private void put(CompoundTag data, long value) {
        data.putLong(name(), value);
    }

    private void percent(CompoundTag data, int ticks, int duration) {
        if (ticks > 0 && duration > 0) {
            put(data, Math.round(100.0 * ticks / duration));
        }
    }

    public static CompoundTag read(Level level, BlockPos pos) {
        CompoundTag data = new CompoundTag();
        BlockEntity target = level.getBlockState(pos).is(QMBlocks.QUANTUM_ANALYZER.get())
                ? QuantumAnalyzerBlock.findScreen(level, pos) : level.getBlockEntity(pos);
        switch (target) {
            case BasicGeneratorBlockEntity generator ->
                FUEL.percent(data, generator.burnTime(), generator.menuData().get(BasicGeneratorBlockEntity.DATA_BURN_DURATION));
            case LaboratoryWorkbenchBlockEntity bench ->
                PROGRESS.percent(data, bench.progress(), bench.menuData().get(LaboratoryWorkbenchBlockEntity.DATA_TIME));
            case MineralDigesterBlockEntity digester ->
                PROGRESS.percent(data, digester.progress(), digester.menuData().get(MineralDigesterBlockEntity.DATA_TIME));
            case ResearchStationBlockEntity station -> PROGRESS.percent(data, station.progress(), station.job().time());
            case DetectionScreenBlockEntity screen -> HITS.put(data, screen.hits());
            case PhotoelectricCellBlockEntity cell -> {
                PHOTONS.put(data, cell.photons());
                ELECTRONS.put(data, cell.electrons());
            }
            case SpinDetectorBlockEntity detector -> ATOMS.put(data, detector.emitted());
            case LaserEmitterBlockEntity laser -> SENT.put(data, laser.emitted());
            case SinglePhotonDetectorBlockEntity detector -> {
                SENT.put(data, detector.emitted());
                HITS.put(data, detector.hits());
            }
            // The chamber's draw counter includes repeat measurements, which don't count towards research.
            case MeasurementChamberBlockEntity chamber -> MEASUREMENTS.put(data, chamber.count(0) + chamber.count(1));
            case BlochViewerBlockEntity viewer -> MEASUREMENTS.put(data, viewer.counted());
            case BellTestApparatusBlockEntity apparatus -> PROGRESS.percent(data, apparatus.measured(), apparatus.pairs());
            case EntanglementSourceBlockEntity source -> {
                PROGRESS.percent(data, source.progress(), EntanglementSourceBlockEntity.TICKS_PER_PAIR);
                if (!Double.isNaN(source.visibility())) {
                    PAIR_QUALITY.put(data, Math.round(100 * source.visibility()));
                }
            }
            case null, default -> {
            }
        }
        if (target instanceof MachineBlockEntity machine) {
            cells(data, machine.inventory());
        }
        return data;
    }

    private static void cells(CompoundTag data, MachineInventory inventory) {
        int prepared = 0;
        int empty = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            ItemStack stack = inventory.getStackInSlot(slot);
            if (stack.getItem() instanceof QubitCellItem item) {
                if (stack.has(QMDataComponents.QUBIT_STATE)) {
                    prepared += stack.getCount() * item.cells();
                } else {
                    empty += stack.getCount() * item.cells();
                }
            } else if (stack.is(QMItems.QUANTUM_SCANNER.get())) {
                ProbeMagazine magazine = stack.getOrDefault(QMDataComponents.PROBE_MAGAZINE, ProbeMagazine.EMPTY);
                prepared += magazine.prepared().size();
                empty += magazine.spent();
            }
        }
        if (prepared > 0) {
            PREPARED.put(data, prepared);
        }
        if (empty > 0) {
            EMPTY.put(data, empty);
        }
    }
}
