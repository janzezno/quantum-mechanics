package qmech.common.registries;

import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import qmech.QuantumMechanics;
import qmech.common.scanner.ScannerTarget;

/** One target per ore, by its {@code c:ores/<material>} tag. A target whose tag no mod in the pack fills is hidden. */
public final class QMScannerTargets {

    public static final ResourceKey<ScannerTarget> MONAZITE = key("monazite");
    public static final ResourceKey<ScannerTarget> NIOBIUM = key("niobium");
    public static final ResourceKey<ScannerTarget> DIAMOND = key("diamond");

    /** {@code netherite_scrap} is Ancient Debris. */
    public static final List<String> VANILLA_ORES = List.of("coal", "copper", "diamond", "emerald", "gold", "iron", "lapis", "netherite_scrap",
            "quartz", "redstone");
    public static final List<String> OTHER_MOD_ORES = List.of("aluminum", "apatite", "cinnabar", "cobalt", "fluorite", "iridium", "lead", "nickel",
            "niter", "osmium", "platinum", "ruby", "sapphire", "silver", "sulfur", "tin", "uranium", "uraninite", "zinc");

    private QMScannerTargets() {
    }

    public static ResourceKey<ScannerTarget> key(String material) {
        return ResourceKey.create(QMRegistries.SCANNER_TARGET, QuantumMechanics.rl(material));
    }

    public static TagKey<Block> oreTag(String material) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", "ores/" + material));
    }
}
