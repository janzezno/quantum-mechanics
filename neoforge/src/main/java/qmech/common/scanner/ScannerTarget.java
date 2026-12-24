package qmech.common.scanner;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryCodecs;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/**
 * A material the Quantum Scanner can be tuned to, an entry of the datapack registry {@code qmech:scanner_target}
 * ({@code data/<namespace>/qmech/scanner_target/<name>.json}), so packs choose what the scanner finds. Each target block
 * adds {@code strength} times the scanner's phase per block ({@link QuantumScannerItem#SENSOR}); only the tuned target's
 * blocks turn the probes.
 * <p>
 * A target whose blocks are empty, such as an ore tag no mod in the pack fills, is hidden ({@link ScannerTargets#all}),
 * so a pack removes one by overriding it with {@code "blocks": []}.
 *
 * @param blocks   the blocks that give off this target's field, usually an ore tag
 * @param icon     the item that names the target in the scanner's screen and tooltip; without one, the first of its
 *                 blocks that has an item
 * @param strength the field of one block relative to the default of 1
 */
public record ScannerTarget(HolderSet<Block> blocks, Optional<Holder<Item>> icon, double strength) {

    public static final Codec<ScannerTarget> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            RegistryCodecs.homogeneousList(Registries.BLOCK).fieldOf("blocks").forGetter(ScannerTarget::blocks),
            ItemStack.ITEM_NON_AIR_CODEC.optionalFieldOf("icon").forGetter(ScannerTarget::icon),
            Codec.doubleRange(0, 100).optionalFieldOf("strength", 1.0).forGetter(ScannerTarget::strength)
    ).apply(instance, ScannerTarget::new));

    public ScannerTarget(HolderSet<Block> blocks, Holder<Item> icon, double strength) {
        this(blocks, Optional.of(icon), strength);
    }

    public boolean isEmpty() {
        return blocks.size() == 0;
    }

    /**
     * The item that names the target: its icon, or the first of its blocks that has an item, or a barrier.
     */
    public ItemStack iconStack() {
        return icon.map(ItemStack::new).orElseGet(() -> blocks.stream()
                .map(block -> block.value().asItem())
                .filter(item -> item != Items.AIR)
                .findFirst()
                .map(ItemStack::new)
                .orElseGet(() -> new ItemStack(Items.BARRIER)));
    }

    public Component name() {
        return iconStack().getHoverName();
    }
}
