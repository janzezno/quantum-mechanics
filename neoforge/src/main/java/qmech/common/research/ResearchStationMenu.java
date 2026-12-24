package qmech.common.research;

import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.DataSlot;
import org.jetbrains.annotations.Nullable;
import qmech.common.machine.MachineMenu;
import qmech.common.network.ButtonMenu;
import qmech.common.registries.QMMenuTypes;

/** Button {@code n} picks research {@code n} as a {@link Research#menuValue} for papers, 0 stops; only the owner may pick. */
public class ResearchStationMenu extends MachineMenu implements ButtonMenu {

    public static final int INPUT_X = 30;
    public static final int INPUT_Y = 20;
    public static final int PAPER_X = 30;
    public static final int PAPER_Y = 52;
    public static final int OUTPUT_X = 84;
    public static final int OUTPUT_Y = 36;
    public static final int INVENTORY_X = 43;
    public static final int INVENTORY_Y = 116;

    @Nullable
    private final ResearchStationBlockEntity station;
    /** 1 if the player with this menu open owns the station. */
    private final DataSlot viewerIsOwner = DataSlot.standalone();

    public ResearchStationMenu(int containerId, Inventory playerInventory, ResearchStationBlockEntity station) {
        super(QMMenuTypes.RESEARCH_STATION.get(), containerId, station);
        this.station = station;
        UUID owner = station.owner();
        viewerIsOwner.set(owner != null && owner.equals(playerInventory.player.getUUID()) ? 1 : 0);
        addSlots(playerInventory);
    }

    public ResearchStationMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.RESEARCH_STATION.get(), containerId, ResearchStationBlockEntity.SLOTS, ResearchStationBlockEntity.DATA_COUNT);
        this.station = null;
        addSlots(playerInventory);
    }

    private void addSlots(Inventory playerInventory) {
        addDataSlot(viewerIsOwner);
        addMachineSlot(ResearchStationBlockEntity.INPUT_SLOT, INPUT_X, INPUT_Y);
        addMachineSlot(ResearchStationBlockEntity.PAPER_SLOT, PAPER_X, PAPER_Y);
        addMachineSlot(ResearchStationBlockEntity.OUTPUT_SLOT, OUTPUT_X, OUTPUT_Y);
        addPlayerInventory(playerInventory, INVENTORY_X, INVENTORY_Y);
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (station == null || station.getLevel() == null || !player.getUUID().equals(station.owner())) {
            return;
        }
        ResourceLocation research = Research.fromMenuValue(station.getLevel().registryAccess(), button);
        if (button == 0 || research != null) {
            station.setWriteResearch(research);
        }
    }

    public boolean viewerIsOwner() {
        return viewerIsOwner.get() == 1;
    }

    public ResearchStationBlockEntity.Job job() {
        return ResearchStationBlockEntity.Job.byId(value(ResearchStationBlockEntity.DATA_JOB));
    }

    public ResearchStationBlockEntity.Outcome outcome() {
        return ResearchStationBlockEntity.Outcome.byId(value(ResearchStationBlockEntity.DATA_OUTCOME));
    }

    public float jobProgress() {
        int time = job().time();
        return time > 0 ? Math.clamp((float) value(ResearchStationBlockEntity.DATA_PROGRESS) / time, 0.0F, 1.0F) : 0.0F;
    }
}
