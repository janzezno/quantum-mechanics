package qmech.common;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import qmech.QuantumMechanics;

public final class QMTags {

    private QMTags() {
    }

    public static final class Blocks {

        public static final TagKey<Block> ORES_NIOBIUM = common("ores/niobium");
        public static final TagKey<Block> ORES_MONAZITE = common("ores/monazite");
        public static final TagKey<Block> STORAGE_BLOCKS_NIOBIUM = common("storage_blocks/niobium");
        public static final TagKey<Block> STORAGE_BLOCKS_RAW_NIOBIUM = common("storage_blocks/raw_niobium");
        public static final TagKey<Block> STORAGE_BLOCKS_RAW_MONAZITE = common("storage_blocks/raw_monazite");
        /** Besides air. */
        public static final TagKey<Block> BEAM_TRANSPARENT = TagKey.create(Registries.BLOCK, QuantumMechanics.rl("beam_transparent"));
        public static final TagKey<Block> DECOHERENCE_SHIELDS = TagKey.create(Registries.BLOCK, QuantumMechanics.rl("decoherence_shields"));

        private Blocks() {
        }

        private static TagKey<Block> common(String path) {
            return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("c", path));
        }
    }

    public static final class Items {

        public static final TagKey<Item> ORES_NIOBIUM = common("ores/niobium");
        public static final TagKey<Item> RAW_MATERIALS_NIOBIUM = common("raw_materials/niobium");
        public static final TagKey<Item> INGOTS_NIOBIUM = common("ingots/niobium");
        public static final TagKey<Item> ORES_MONAZITE = common("ores/monazite");
        public static final TagKey<Item> RAW_MATERIALS_MONAZITE = common("raw_materials/monazite");
        public static final TagKey<Item> DUSTS_NIOBIUM = common("dusts/niobium");
        public static final TagKey<Item> DUSTS_MONAZITE = common("dusts/monazite");
        public static final TagKey<Item> STORAGE_BLOCKS_NIOBIUM = common("storage_blocks/niobium");
        public static final TagKey<Item> STORAGE_BLOCKS_RAW_NIOBIUM = common("storage_blocks/raw_niobium");
        public static final TagKey<Item> STORAGE_BLOCKS_RAW_MONAZITE = common("storage_blocks/raw_monazite");
        public static final TagKey<Item> GAS_CANISTERS = TagKey.create(Registries.ITEM, QuantumMechanics.rl("gas_canisters"));
        /** AE2's tag, so the two mods' silicon are interchangeable. */
        public static final TagKey<Item> SILICON = common("silicon");

        private Items() {
        }

        private static TagKey<Item> common(String path) {
            return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
        }
    }
}
