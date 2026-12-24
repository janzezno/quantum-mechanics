package qmech.common.beamline;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import qmech.common.QMLang;
import qmech.common.network.AnalyzerSnapshotPayload;
import qmech.common.network.ButtonMenu;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMMenuTypes;
import qmech.common.research.DoubleSlitResult;
import qmech.common.research.ResearchDataItem;

/**
 * The Quantum Analyzer's view of a Detection Screen. Only the player who has it open gets the screen's data: an
 * {@link AnalyzerSnapshot} every {@value #REFRESH_INTERVAL} ticks, when anything changed. Recording is free: Research
 * Data counts only for its recorder, so copies give nobody anything.
 */
public class QuantumAnalyzerMenu extends AbstractContainerMenu implements ButtonMenu {

    public static final int BUTTON_CLEAR = 0;
    public static final int BUTTON_RECORD = 1;
    public static final int REFRESH_INTERVAL = 10;

    private final ContainerLevelAccess access;
    @Nullable
    private final DetectionScreenBlockEntity screen;
    @Nullable
    private final ServerPlayer viewer;
    private int ticks;
    private int sentRun = -1;
    private long sentHits = -1;
    @Nullable
    private AnalyzerSnapshot snapshot;

    public QuantumAnalyzerMenu(int containerId, Inventory playerInventory, ContainerLevelAccess access, DetectionScreenBlockEntity screen) {
        super(QMMenuTypes.QUANTUM_ANALYZER.get(), containerId);
        this.access = access;
        this.screen = screen;
        this.viewer = playerInventory.player instanceof ServerPlayer serverPlayer ? serverPlayer : null;
    }

    public QuantumAnalyzerMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        super(QMMenuTypes.QUANTUM_ANALYZER.get(), containerId);
        this.access = ContainerLevelAccess.NULL;
        this.screen = null;
        this.viewer = null;
    }

    @Override
    public void broadcastChanges() {
        super.broadcastChanges();
        if (viewer != null && screen != null && ticks++ % REFRESH_INTERVAL == 0 && (screen.run() != sentRun || screen.hits() != sentHits)) {
            sentRun = screen.run();
            sentHits = screen.hits();
            PacketDistributor.sendToPlayer(viewer, new AnalyzerSnapshotPayload(containerId, createSnapshot()));
        }
    }

    public AnalyzerSnapshot createSnapshot() {
        if (screen == null) {
            throw new IllegalStateException("Only the server-side menu reads the screen");
        }
        return AnalyzerSnapshot.of(screen);
    }

    @Nullable
    public AnalyzerSnapshot snapshot() {
        return snapshot;
    }

    public void acceptSnapshot(AnalyzerSnapshot snapshot) {
        this.snapshot = snapshot;
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        if (screen == null) {
            return;
        }
        switch (button) {
            case BUTTON_CLEAR -> {
                if (screen.getLevel() instanceof ServerLevel level) {
                    screen.clear(level);
                }
            }
            case BUTTON_RECORD -> record(player, screen);
            default -> {
            }
        }
    }

    /** Nothing before the first hit; a full inventory drops it at the player's feet. */
    private static void record(ServerPlayer player, DetectionScreenBlockEntity screen) {
        DoubleSlitResult result = DoubleSlitResult.of(screen);
        if (result == null || result.hits() == 0) {
            return;
        }
        ResearchDataItem.giveTo(player, result);
        player.displayClientMessage(QMLang.RECORDED.translate(result.hits()), true);
    }

    @Override
    public boolean stillValid(Player player) {
        return screen == null || !screen.isRemoved() && stillValid(access, player, QMBlocks.QUANTUM_ANALYZER.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
