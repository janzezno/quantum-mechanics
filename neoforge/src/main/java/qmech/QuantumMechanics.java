package qmech;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import qmech.common.QMConfig;
import qmech.common.energy.cable.CableNetworks;
import qmech.common.environment.EnvironmentCommand;
import qmech.common.environment.Environments;
import qmech.common.guide.LaboratoryManualItem;
import qmech.common.machine.MachineCapabilities;
import qmech.common.network.QMPayloads;
import qmech.common.qubit.QubitSeal;
import qmech.common.qubit.Qubits;
import qmech.common.registries.QMAttachmentTypes;
import qmech.common.registries.QMBlockEntityTypes;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMCreativeTabs;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMDataMaps;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMMenuTypes;
import qmech.common.registries.QMRecipeSerializers;
import qmech.common.registries.QMRecipeTypes;
import qmech.common.registries.QMRegistries;
import qmech.common.registries.QMSoundEvents;
import qmech.common.registries.QMTriggerTypes;
import qmech.common.research.Research;
import qmech.common.research.ResearchAdvancements;
import qmech.common.research.ResearchCommand;
import qmech.common.simulation.LevelSimulations;
import qmech.compat.ftbteams.FtbTeamsResearch;
import qmech.datagen.QMDataGenerator;

@Mod(QuantumMechanics.MODID)
public class QuantumMechanics {

    public static final String MODID = "qmech";
    public static final String MOD_NAME = "Quantum Mechanics";
    public static final Logger LOGGER = LogUtils.getLogger();

    public QuantumMechanics(IEventBus modEventBus, ModContainer modContainer) {
        QMBlocks.BLOCKS.register(modEventBus);
        QMItems.ITEMS.register(modEventBus);
        QMDataComponents.DATA_COMPONENTS.register(modEventBus);
        QMAttachmentTypes.ATTACHMENT_TYPES.register(modEventBus);
        QMBlockEntityTypes.BLOCK_ENTITY_TYPES.register(modEventBus);
        QMMenuTypes.MENU_TYPES.register(modEventBus);
        QMRecipeTypes.RECIPE_TYPES.register(modEventBus);
        QMRecipeSerializers.RECIPE_SERIALIZERS.register(modEventBus);
        QMTriggerTypes.TRIGGER_TYPES.register(modEventBus);
        QMSoundEvents.SOUND_EVENTS.register(modEventBus);
        QMCreativeTabs.CREATIVE_TABS.register(modEventBus);

        modContainer.registerConfig(ModConfig.Type.SERVER, QMConfig.SERVER_SPEC);

        modEventBus.addListener(QMRegistries::registerDatapackRegistries);
        modEventBus.addListener(QMDataMaps::register);
        modEventBus.addListener(MachineCapabilities::register);
        modEventBus.addListener(CableNetworks::registerCapabilities);
        modEventBus.addListener(EventPriority.LOWEST, Environments::onRegisterCapabilities);
        modEventBus.addListener(QMPayloads::register);
        modEventBus.addListener(QMDataGenerator::gatherData);

        NeoForge.EVENT_BUS.addListener(LevelSimulations::onLevelTick);
        NeoForge.EVENT_BUS.addListener(LevelSimulations::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(LevelSimulations::onServerStopped);
        NeoForge.EVENT_BUS.addListener(ResearchCommand::register);
        NeoForge.EVENT_BUS.addListener(EnvironmentCommand::register);
        NeoForge.EVENT_BUS.addListener(Environments::onNeighborNotify);
        NeoForge.EVENT_BUS.addListener(Environments::onEntityJoinLevel);
        NeoForge.EVENT_BUS.addListener(Environments::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Environments::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(Environments::onServerStopped);
        NeoForge.EVENT_BUS.addListener(QubitSeal::onServerAboutToStart);
        NeoForge.EVENT_BUS.addListener(QubitSeal::onServerStopped);
        NeoForge.EVENT_BUS.addListener(Qubits::onEntityLeaveLevel);
        NeoForge.EVENT_BUS.addListener(Environments::onDataMapsUpdated);
        NeoForge.EVENT_BUS.addListener(Research::onServerStarted);
        NeoForge.EVENT_BUS.addListener(Research::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(Research::onServerTick);
        NeoForge.EVENT_BUS.addListener(ResearchAdvancements::onDatapackSync);
        NeoForge.EVENT_BUS.addListener(LaboratoryManualItem::onPlayerLoggedIn);
        NeoForge.EVENT_BUS.addListener(CableNetworks::onChunkLoad);
        NeoForge.EVENT_BUS.addListener(CableNetworks::onChunkUnload);
        NeoForge.EVENT_BUS.addListener(CableNetworks::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(CableNetworks::onServerStopped);

        if (ModList.get().isLoaded("ftbteams")) {
            FtbTeamsResearch.init();
        }
    }

    public static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(MODID, path);
    }
}
