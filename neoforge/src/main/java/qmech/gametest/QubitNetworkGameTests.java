package qmech.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import qmech.QuantumMechanics;
import qmech.common.qubit.QubitCellItem;
import qmech.common.qubit.QubitState;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.scanner.ProbeMagazine;
import qmech.common.scanner.QuantumScannerItem;
import qmech.physics.quantum.BlochVector;

/** Feeds the same batches through an ME Chest and QIO Importers and reads the storage items; neither mod is on the compile classpath. */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class QubitNetworkGameTests {

    private static final BlockPos STORAGE = new BlockPos(1, 1, 1);
    private static final BlochVector PLUS = new BlochVector(1, 0, 0);

    /** A single preparation line fills a scanner one tick at a time. Only the timestamps differ. */
    private static List<ItemStack> sequentialCells(long now) {
        List<ItemStack> cells = new ArrayList<>();
        for (int i = 0; i < ProbeMagazine.CAPACITY; i++) {
            cells.add(cell(QubitState.prepared(PLUS, now - i)));
        }
        return cells;
    }

    /** Four types: empty shells, identical fresh probes, a different vector, and a measured probe with the original vector. */
    private static List<ItemStack> controlCells(long now) {
        List<ItemStack> cells = new ArrayList<>();
        for (int left = ProbeMagazine.CAPACITY; left > 0; left -= QubitCellItem.EMPTY_STACK) {
            cells.add(QMItems.QUBIT_CELL.toStack(Math.min(left, QubitCellItem.EMPTY_STACK)));
        }
        for (int i = 0; i < QuantumScannerItem.SHOTS; i++) {
            cells.add(cell(QubitState.prepared(PLUS, now)));
        }
        cells.add(cell(QubitState.prepared(new BlochVector(0, 0, 1), now)));
        cells.add(cell(new QubitState(PLUS, true, now)));
        return cells;
    }

    private static ItemStack cell(QubitState state) {
        ItemStack cell = QMItems.QUBIT_CELL.toStack();
        cell.set(QMDataComponents.QUBIT_STATE, state);
        return cell;
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void oneScannerLoadFillsFourMeItemCells(GameTestHelper helper) {
        testMeChest(helper, sequentialCells(helper.getLevel().getGameTime()), List.of(63, 63, 63, 63));
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void meStorageGroupsOnlyIdenticalCells(GameTestHelper helper) {
        testMeChest(helper, controlCells(helper.getLevel().getGameTime()), List.of(4));
    }

    private static void testMeChest(GameTestHelper helper, List<ItemStack> cells, List<Integer> expectedTypes) {
        helper.setBlock(STORAGE.above(), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:creative_energy_cell")));
        helper.setBlock(STORAGE, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:chest")).defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.NORTH));
        helper.runAfterDelay(20, () -> {
            int next = 0;
            for (int types : expectedTypes) {
                IItemHandler front = chestFace(helper, Direction.NORTH);
                ItemStack disk = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ae2:item_storage_cell_1k")));
                helper.assertTrue(front.insertItem(0, disk, false).isEmpty(), "ME Chest refused its storage cell");
                IItemHandler input = chestFace(helper, Direction.SOUTH);
                int count = 0;
                while (next < cells.size()) {
                    ItemStack stack = cells.get(next);
                    if (!input.insertItem(0, stack, false).isEmpty()) {
                        break;
                    }
                    count += stack.getCount();
                    next++;
                }
                ItemStack filled = front.extractItem(0, 1, false);
                CompoundTag saved = (CompoundTag) filled.save(helper.getLevel().registryAccess());
                ListTag entries = saved.getCompound("components").getList("ae2:storage_cell_inv", Tag.TAG_COMPOUND);
                helper.assertValueEqual(entries.size(), types, "types on ME cell");
                long stored = 0;
                for (int i = 0; i < entries.size(); i++) {
                    stored += entries.getCompound(i).getLong("#");
                }
                helper.assertValueEqual(stored, (long) count, "items on ME cell");
            }
            helper.assertValueEqual(next, cells.size(), "stacks accepted by ME Chest");
            helper.succeed();
        });
    }

    private static IItemHandler chestFace(GameTestHelper helper, Direction side) {
        IItemHandler face = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(STORAGE), side);
        helper.assertTrue(face != null, "missing ME Chest inventory on " + side);
        return face;
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7, timeoutTicks = 400)
    public static void oneScannerLoadNeedsTwoBaseQioDrives(GameTestHelper helper) {
        testQio(helper, sequentialCells(helper.getLevel().getGameTime()), List.of(124, 128));
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_7X7X7, timeoutTicks = 400)
    public static void qioGroupsOnlyIdenticalCells(GameTestHelper helper) {
        testQio(helper, controlCells(helper.getLevel().getGameTime()), List.of(4));
    }

    private static void testQio(GameTestHelper helper, List<ItemStack> cells, List<Integer> expectedTypes) {
        // Restore a unique public frequency and installed drives as Mekanism 10.7.20 saves them. An owner would
        // trigger a username lookup on the GameTest server, which has no profile cache.
        CompoundTag identity = new CompoundTag();
        identity.putString("name", UUID.randomUUID().toString());
        identity.putString("security_mode", "public");
        CompoundTag frequency = new CompoundTag();
        frequency.put("QIO", identity);
        BlockEntity array = driveArray(helper, frequency, expectedTypes.size());
        int count = cells.stream().mapToInt(ItemStack::getCount).sum();
        List<BarrelBlockEntity> barrels = feedImporters(helper, frequency, cells);
        helper.succeedWhen(() -> {
            helper.assertTrue(barrels.stream().allMatch(BarrelBlockEntity::isEmpty), "waiting for QIO imports");
            ListTag items = array.saveWithoutMetadata(helper.getLevel().registryAccess()).getList("items", Tag.TAG_COMPOUND);
            List<Integer> types = new ArrayList<>();
            long stored = 0;
            for (int i = 0; i < items.size(); i++) {
                CompoundTag metadata = items.getCompound(i).getCompound("item").getCompound("components").getCompound("mekanism:drive_metadata");
                types.add(metadata.getInt("types"));
                stored += metadata.getLong("count");
            }
            helper.assertValueEqual(types.stream().sorted().toList(), expectedTypes, "types on QIO drives");
            helper.assertValueEqual(stored, (long) count, "items on QIO drives");
        });
    }

    private static BlockEntity driveArray(GameTestHelper helper, CompoundTag frequency, int driveCount) {
        HolderLookup.Provider registries = helper.getLevel().registryAccess();
        ListTag drives = new ListTag();
        for (int i = 0; i < driveCount; i++) {
            CompoundTag slot = new CompoundTag();
            slot.putByte("slot", (byte) i);
            ItemStack drive = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("mekanism:qio_drive_base")));
            slot.put("item", drive.save(registries));
            drives.add(slot);
        }
        helper.setBlock(STORAGE, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:qio_drive_array")));
        BlockEntity array = helper.getBlockEntity(STORAGE);
        CompoundTag saved = array.saveWithoutMetadata(registries);
        saved.put("component_frequency", frequency);
        saved.put("items", drives);
        array.loadWithComponents(saved, registries);
        return array;
    }

    private static List<BarrelBlockEntity> feedImporters(GameTestHelper helper, CompoundTag frequency, List<ItemStack> cells) {
        HolderLookup.Provider registries = helper.getLevel().registryAccess();
        // A stock importer takes one type per cycle. Give each barrel its own importer to keep the test short.
        List<BarrelBlockEntity> barrels = new ArrayList<>();
        int next = 0;
        while (next < cells.size()) {
            int index = barrels.size();
            BlockPos pos = new BlockPos(index % 7, 1, 3 + 2 * (index / 7));
            helper.setBlock(pos.south(), Blocks.BARREL);
            BarrelBlockEntity barrel = helper.getBlockEntity(pos.south());
            barrels.add(barrel);
            for (int slot = 0; slot < barrel.getContainerSize() && next < cells.size(); slot++) {
                barrel.setItem(slot, cells.get(next++));
            }
            helper.setBlock(pos, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:qio_importer")).defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.NORTH));
            BlockEntity importer = helper.getBlockEntity(pos);
            CompoundTag tag = importer.saveWithoutMetadata(registries);
            tag.put("component_frequency", frequency);
            importer.loadWithComponents(tag, registries);
        }
        return barrels;
    }
}
