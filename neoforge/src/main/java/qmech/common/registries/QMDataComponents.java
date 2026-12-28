package qmech.common.registries;

import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import qmech.QuantumMechanics;
import qmech.common.qubit.QubitCellItem;
import qmech.common.qubit.QubitState;
import qmech.common.research.ResearchData;
import qmech.common.research.ResearchPaper;
import qmech.common.scanner.ProbeMagazine;
import qmech.common.scanner.ScanReading;
import qmech.common.scanner.ScannerSettings;

public final class QMDataComponents {

    public static final DeferredRegister.DataComponents DATA_COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE,
            QuantumMechanics.MODID);

    /** Only its presence is visible to the client. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<QubitState>> QUBIT_STATE = DATA_COMPONENTS.registerComponentType(
            "qubit_state", builder -> builder.persistent(QubitState.CODEC).networkSynchronized(QubitCellItem.STATE_STREAM_CODEC));

    /** A pair's label, shared by both cells and visible to the client; set when the pair is made, never by the partner. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> PAIR_TAG = DATA_COMPONENTS.registerComponentType(
            "pair_tag", builder -> builder.persistent(Codec.intRange(0, QubitCellItem.PAIR_TAGS - 1)).networkSynchronized(ByteBufCodecs.VAR_INT));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResearchData>> RESEARCH_DATA = DATA_COMPONENTS.registerComponentType(
            "research_data", builder -> builder.persistent(ResearchData.CODEC).networkSynchronized(ResearchData.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ResearchPaper>> RESEARCH_PAPER = DATA_COMPONENTS.registerComponentType(
            "research_paper", builder -> builder.persistent(ResearchPaper.CODEC).networkSynchronized(ResearchPaper.STREAM_CODEC));

    /** The cells' states travel sealed, like a cell's own. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ProbeMagazine>> PROBE_MAGAZINE = DATA_COMPONENTS.registerComponentType(
            "probe_magazine", builder -> builder.persistent(ProbeMagazine.CODEC).networkSynchronized(ProbeMagazine.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ScannerSettings>> SCANNER_SETTINGS = DATA_COMPONENTS.registerComponentType(
            "scanner_settings", builder -> builder.persistent(ScannerSettings.CODEC).networkSynchronized(ScannerSettings.STREAM_CODEC));

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<ScanReading>> SCAN_READING = DATA_COMPONENTS.registerComponentType(
            "scan_reading", builder -> builder.persistent(ScanReading.CODEC).networkSynchronized(ScanReading.STREAM_CODEC));

    private QMDataComponents() {
    }
}
