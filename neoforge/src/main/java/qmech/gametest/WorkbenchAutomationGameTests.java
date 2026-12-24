package qmech.gametest;

import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import qmech.QuantumMechanics;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.machine.RelativeSide;
import qmech.common.machine.SideConfig;
import qmech.common.machine.SideMode;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMResearch;
import qmech.common.research.Research;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class WorkbenchAutomationGameTests {

    private static final BlockPos BENCH = new BlockPos(1, 0, 1);
    private static final BlockPos SOURCE = BENCH.above();

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void workbenchRefusesLockedDeliveriesUntilItsOwnerUnlocksTheRecipe(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity bench = workbench(helper);
        UUID owner = UUID.randomUUID();
        bench.setOwner(owner);
        bench.energy().setEnergy(LaboratoryWorkbenchBlockEntity.CAPACITY);
        ServerLevel level = helper.getLevel();
        IItemHandler in = level.getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(BENCH), Direction.UP);
        ItemStack niobium = QMItems.NIOBIUM_INGOT.toStack();
        helper.assertTrue(ItemHandlerHelper.insertItem(in, new ItemStack(Items.IRON_INGOT, 2), false).isEmpty(), "partial delivery of iron");
        helper.assertFalse(ItemHandlerHelper.insertItem(in, niobium, true).isEmpty(), "a provider could send a locked Slit Plate");
        helper.assertFalse(ItemHandlerHelper.insertItem(in, niobium, false).isEmpty(), "a pipe delivered the locked Slit Plate");
        helper.assertTrue(in.getStackInSlot(1).isEmpty(), "refused niobium in the grid");

        Research.grant(level.getServer(), owner, QMResearch.PHOTOELECTRIC_EFFECT.location());
        helper.assertTrue(ItemHandlerHelper.insertItem(in, niobium, true).isEmpty(), "the same handler missed the grant");
        helper.assertTrue(in.getStackInSlot(1).isEmpty(), "simulation changed the grid");
        Research.revoke(level.getServer(), owner, QMResearch.PHOTOELECTRIC_EFFECT.location());
        helper.assertFalse(ItemHandlerHelper.insertItem(in, niobium, false).isEmpty(), "the same handler missed the revoke");
        Research.grant(level.getServer(), owner, QMResearch.PHOTOELECTRIC_EFFECT.location());
        helper.assertTrue(ItemHandlerHelper.insertItem(in, niobium, false).isEmpty(), "unlocked delivery failed");
        helper.succeedWhen(() -> helper.assertTrue(in.getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT).is(QMItems.SLIT_PLATE.get()),
                "waiting for a Slit Plate"));
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void workbenchAcceptsPartialAndUnrelatedDeliveriesButRefusesALockedTopUp(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity bench = workbench(helper);
        IItemHandler items = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(BENCH), null);
        helper.assertTrue(items.insertItem(0, QMItems.NIOBIUM_INGOT.toStack(2), false).isEmpty(), "partial delivery");
        ItemStack topUp = QMItems.NIOBIUM_INGOT.toStack(4);
        helper.assertTrue(items.isItemValid(0, topUp), "slot validity must ignore the grid");
        helper.assertValueEqual(items.insertItem(0, topUp, true).getCount(), 4, "simulated remainder for a locked Niobium Cable");
        helper.assertValueEqual(items.insertItem(0, topUp, false).getCount(), 4, "real remainder for a locked Niobium Cable");
        helper.assertValueEqual(bench.inventory().getStackInSlot(0).getCount(), 2, "niobium left after both attempts");
        helper.assertTrue(items.insertItem(1, new ItemStack(Items.DIRT), false).isEmpty(), "unrelated item");
        helper.assertTrue(items.insertItem(0, topUp, false).isEmpty(), "with a stray item there is no matching recipe");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void workbenchChecksTheWholeGridButPlayersCanStillSeeTheLock(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity bench = workbench(helper);
        IItemHandler items = bench.itemCapability(Direction.UP);
        helper.assertTrue(items.insertItem(0, new ItemStack(Items.IRON_INGOT), false).isEmpty(), "first iron");
        helper.assertTrue(items.insertItem(1, new ItemStack(Items.GLASS_PANE), false).isEmpty(), "glass pane");
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        helper.assertFalse(items.insertItem(8, iron, false).isEmpty(), "split stacks completed a locked Mirror");
        helper.assertTrue(bench.inventory().insertItem(8, iron, false).isEmpty(), "player input was filtered");
        helper.runAfterDelay(2, () -> {
            helper.assertValueEqual(bench.missingResearch(), QMResearch.MATTER_WAVES.location(), "research shown for the manual recipe");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 300)
    public static void aLogisticalTransporterRoutesOnlyAfterTheOwnerUnlocksTheRecipe(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        LaboratoryWorkbenchBlockEntity bench = workbenchWithIron(helper, owner);
        helper.setBlock(SOURCE.above(), Blocks.CHEST);
        helper.setBlock(SOURCE, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("mekanism:basic_logistical_transporter")));
        helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    IItemHandler pipe = transporterInput(helper);
                    ItemStack ingot = QMItems.NIOBIUM_INGOT.toStack();
                    helper.assertFalse(pipe.insertItem(0, ingot, false).isEmpty(), "the transporter routed to a locked recipe");
                    Research.grant(helper.getLevel().getServer(), owner, QMResearch.PHOTOELECTRIC_EFFECT.location());
                })
                .thenExecuteAfter(5, () -> {
                    IItemHandler pipe = transporterInput(helper);
                    helper.assertTrue(pipe.insertItem(0, QMItems.NIOBIUM_INGOT.toStack(), false).isEmpty(), "the transporter found no route after grant");
                })
                .thenWaitUntil(() -> helper.assertTrue(bench.inventory().getStackInSlot(1).is(QMItems.NIOBIUM_INGOT.get()), "waiting for delivery"))
                .thenSucceed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3, timeoutTicks = 550)
    public static void aPatternProviderRetriesALockedDeliveryAndGetsTheResultOnTheSameFace(GameTestHelper helper) {
        UUID owner = UUID.randomUUID();
        LaboratoryWorkbenchBlockEntity bench = workbenchWithIron(helper, owner);
        bench.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.TOP, SideMode.BOTH);
        bench.sideConfig().setEject(true);
        helper.setBlock(SOURCE.above(), BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:creative_energy_cell")));
        helper.setBlock(SOURCE, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("ae2:pattern_provider")));
        // AE2 19.2.20 saves undelivered ingredients in sendList. Resume a processing pattern with one
        // ingredient still queued, so the real provider retries it without a crafting CPU or a player.
        BlockEntity provider = helper.getBlockEntity(SOURCE);
        CompoundTag tag = provider.saveWithoutMetadata(helper.getLevel().registryAccess());
        CompoundTag ingot = new CompoundTag();
        ingot.putString("#t", "ae2:i");
        ingot.putString("id", "qmech:niobium_ingot");
        ingot.putLong("#", 1);
        ListTag pending = new ListTag();
        pending.add(ingot);
        tag.put("sendList", pending);
        tag.putByte("sendDirection", (byte) Direction.DOWN.get3DDataValue());
        provider.loadWithComponents(tag, helper.getLevel().registryAccess());
        helper.startSequence()
                .thenExecuteAfter(80, () -> {
                    helper.assertTrue(bench.inventory().getStackInSlot(1).isEmpty(), "the provider delivered a locked recipe");
                    Research.grant(helper.getLevel().getServer(), owner, QMResearch.PHOTOELECTRIC_EFFECT.location());
                })
                .thenWaitUntil(() -> helper.assertTrue(bench.inventory().getStackInSlot(1).is(QMItems.NIOBIUM_INGOT.get()), "waiting for retry"))
                .thenExecute(() -> bench.energy().setEnergy(LaboratoryWorkbenchBlockEntity.CAPACITY))
                .thenWaitUntil(() -> {
                    // Without network storage, the finished plate stays in the provider's return inventory.
                    CompoundTag saved = provider.saveWithoutMetadata(helper.getLevel().registryAccess());
                    ListTag returns = saved.getList("returnInv", Tag.TAG_COMPOUND);
                    helper.assertValueEqual(returns.size(), 1, "stacks returned to the provider");
                    helper.assertValueEqual(returns.getCompound(0).getString("id"), "qmech:slit_plate", "returned item");
                    helper.assertValueEqual(returns.getCompound(0).getLong("#"), 1L, "returned plates");
                    helper.assertTrue(bench.inventory().getStackInSlot(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT).isEmpty(), "plate left in the workbench");
                })
                .thenSucceed();
    }

    private static IItemHandler transporterInput(GameTestHelper helper) {
        IItemHandler pipe = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(SOURCE), Direction.UP);
        helper.assertTrue(pipe != null, "missing transporter input");
        return pipe;
    }

    private static LaboratoryWorkbenchBlockEntity workbench(GameTestHelper helper) {
        helper.setBlock(BENCH, QMBlocks.LABORATORY_WORKBENCH.get());
        LaboratoryWorkbenchBlockEntity bench = helper.getBlockEntity(BENCH);
        bench.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.TOP, SideMode.INPUT);
        return bench;
    }

    private static LaboratoryWorkbenchBlockEntity workbenchWithIron(GameTestHelper helper, UUID owner) {
        LaboratoryWorkbenchBlockEntity bench = workbench(helper);
        bench.setOwner(owner);
        bench.inventory().setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 2));
        return bench;
    }
}
