package qmech.common.scanner;

import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import qmech.QuantumMechanics;
import qmech.common.network.ButtonMenu;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMMenuTypes;
import qmech.common.registries.QMRegistries;

/**
 * The Quantum Scanner's screen: target, and loading and unloading its magazine. It has no slots.
 * <p>
 * The screen reads the scanner through menu data ({@code DATA_*}), never the stack in the client's hand: the server
 * sends slot changes for the open menu only, so while this one is open the held scanner and the inventory reach the
 * client only once it closes.
 */
public class QuantumScannerMenu extends AbstractContainerMenu implements ButtonMenu {

    public static final int BUTTON_TARGET_DOWN = 0;
    public static final int BUTTON_TARGET_UP = 1;
    public static final int BUTTON_LOAD = 2;
    public static final int BUTTON_UNLOAD = 3;

    /** The target's index in {@link ScannerTargets#all}, or −1 without targets. */
    public static final int DATA_TARGET = 0;
    public static final int DATA_PREPARED = 1;
    public static final int DATA_SPENT = 2;
    /** The last reading's target index, −1 for a target since removed, or −2 without a reading. */
    public static final int DATA_READING_TARGET = 3;
    public static final int DATA_READING_SHOTS = 4;
    public static final int DATA_READING_STRENGTH_PLUS = 5;
    public static final int DATA_READING_CONTRAST_PLUS = 6;
    public static final int DATA_READING_AXIS_PLUS_X = 7;
    public static final int DATA_READING_AXIS_PLUS_Y = 8;
    public static final int DATA_READING_AXIS_PLUS_Z = 9;
    public static final int DATA_COUNT = 10;
    private static final int NO_READING = -2;

    private final InteractionHand hand;
    private final ContainerData data;

    public QuantumScannerMenu(int containerId, Inventory playerInventory, InteractionHand hand) {
        this(containerId, hand, new ScannerData(playerInventory.player, hand));
    }

    public QuantumScannerMenu(int containerId, Inventory playerInventory, RegistryFriendlyByteBuf extraData) {
        this(containerId, extraData.readEnum(InteractionHand.class), new SimpleContainerData(DATA_COUNT));
    }

    private QuantumScannerMenu(int containerId, InteractionHand hand, ContainerData data) {
        super(QMMenuTypes.QUANTUM_SCANNER.get(), containerId);
        this.hand = hand;
        this.data = data;
        addDataSlots(data);
    }

    public ContainerData data() {
        return data;
    }

    public int prepared() {
        return data.get(DATA_PREPARED);
    }

    public int spent() {
        return data.get(DATA_SPENT);
    }

    public Holder.@Nullable Reference<ScannerTarget> target(HolderLookup.Provider registries) {
        List<Holder.Reference<ScannerTarget>> targets = ScannerTargets.all(registries);
        int index = data.get(DATA_TARGET);
        return index >= 0 && index < targets.size() ? targets.get(index) : null;
    }

    public int targetCount(HolderLookup.Provider registries) {
        return ScannerTargets.all(registries).size();
    }

    /**
     * The last reading, or null before the first scan. A reading of a target a datapack has since removed comes back
     * under an unknown id.
     */
    public @Nullable ScanReading reading(HolderLookup.Provider registries) {
        int index = data.get(DATA_READING_TARGET);
        if (index == NO_READING) {
            return null;
        }
        List<Holder.Reference<ScannerTarget>> targets = ScannerTargets.all(registries);
        ResourceKey<ScannerTarget> target = index >= 0 && index < targets.size() ? targets.get(index).key()
                : ResourceKey.create(QMRegistries.SCANNER_TARGET, QuantumMechanics.rl("unknown"));
        // The reading clamps whatever doesn't fit.
        return new ScanReading(target, data.get(DATA_READING_SHOTS), data.get(DATA_READING_STRENGTH_PLUS), data.get(DATA_READING_CONTRAST_PLUS),
                data.get(DATA_READING_AXIS_PLUS_X), data.get(DATA_READING_AXIS_PLUS_Y), data.get(DATA_READING_AXIS_PLUS_Z));
    }

    public InteractionHand hand() {
        return hand;
    }

    public ItemStack scanner(Player player) {
        return player.getItemInHand(hand);
    }

    @Override
    public void clickButton(ServerPlayer player, int button) {
        ItemStack scanner = scanner(player);
        ScannerSettings settings = scanner.getOrDefault(QMDataComponents.SCANNER_SETTINGS, ScannerSettings.DEFAULT);
        switch (button) {
            case BUTTON_TARGET_DOWN, BUTTON_TARGET_UP -> {
                Holder.Reference<ScannerTarget> target = ScannerTargets.step(player.registryAccess(), settings, button == BUTTON_TARGET_UP);
                if (target != null) {
                    scanner.set(QMDataComponents.SCANNER_SETTINGS, settings.withTarget(target.key()));
                }
            }
            case BUTTON_LOAD -> QuantumScannerItem.load(player, scanner);
            case BUTTON_UNLOAD -> QuantumScannerItem.unload(player, scanner);
            default -> {
            }
        }
    }

    /**
     * Reads the scanner in the player's hand on the server each time the menu broadcasts.
     */
    private record ScannerData(Player player, InteractionHand hand) implements ContainerData {

        @Override
        public int get(int index) {
            ItemStack scanner = player.getItemInHand(hand);
            ScannerSettings settings = scanner.getOrDefault(QMDataComponents.SCANNER_SETTINGS, ScannerSettings.DEFAULT);
            ProbeMagazine magazine = scanner.getOrDefault(QMDataComponents.PROBE_MAGAZINE, ProbeMagazine.EMPTY);
            ScanReading reading = scanner.get(QMDataComponents.SCAN_READING);
            return switch (index) {
                case DATA_TARGET -> indexOf(ScannerTargets.resolve(player.registryAccess(), settings));
                case DATA_PREPARED -> magazine.prepared().size();
                case DATA_SPENT -> magazine.spent();
                case DATA_READING_TARGET -> reading == null ? NO_READING : indexOf(player.registryAccess().lookup(QMRegistries.SCANNER_TARGET)
                        .flatMap(lookup -> lookup.get(reading.target())).orElse(null));
                case DATA_READING_SHOTS -> reading == null ? 0 : reading.shots();
                case DATA_READING_STRENGTH_PLUS -> reading == null ? 0 : reading.strengthPlus();
                case DATA_READING_CONTRAST_PLUS -> reading == null ? 0 : reading.contrastPlus();
                case DATA_READING_AXIS_PLUS_X -> reading == null ? 0 : reading.axisPlusX();
                case DATA_READING_AXIS_PLUS_Y -> reading == null ? 0 : reading.axisPlusY();
                case DATA_READING_AXIS_PLUS_Z -> reading == null ? 0 : reading.axisPlusZ();
                default -> 0;
            };
        }

        private int indexOf(Holder.@Nullable Reference<ScannerTarget> target) {
            return target == null ? -1 : ScannerTargets.all(player.registryAccess()).indexOf(target);
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return DATA_COUNT;
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean stillValid(Player player) {
        return scanner(player).is(QMItems.QUANTUM_SCANNER.get());
    }
}
