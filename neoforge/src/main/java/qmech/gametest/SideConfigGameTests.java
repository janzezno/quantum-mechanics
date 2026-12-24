package qmech.gametest;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.IItemHandler;
import qmech.QuantumMechanics;
import qmech.common.energy.BasicGeneratorBlockEntity;
import qmech.common.laboratory.LaboratoryWorkbenchBlockEntity;
import qmech.common.machine.MachineBlock;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.machine.MachineMenu;
import qmech.common.machine.RedstoneControl;
import qmech.common.machine.RelativeSide;
import qmech.common.machine.SideConfig;
import qmech.common.machine.SideMode;
import qmech.common.materials.MineralDigesterBlockEntity;
import qmech.common.network.MenuActionPayload;
import qmech.common.network.SetSideConfigPayload;
import qmech.common.qubit.GateStationBlockEntity;
import qmech.common.qubit.QubitGeneratorBlockEntity;
import qmech.common.qubit.QubitMachineBlockEntity;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;

@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class SideConfigGameTests {

    private static final BlockPos CENTER = new BlockPos(1, 1, 1);
    private static final BlockPos ABOVE = CENTER.above();

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyFaceKeepsTheOldAccessByDefault(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), CENTER, Direction.NORTH);
        workbench.inventory().insertOutput(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT, new ItemStack(QMItems.SILICON.get(), 6), false);
        for (Direction side : Direction.values()) {
            IItemHandler items = items(helper, CENTER, side);
            helper.assertTrue(items != null, "items on " + side);
            helper.assertTrue(items.insertItem(0, new ItemStack(Items.SAND), true).isEmpty(), "inserting through " + side);
            helper.assertValueEqual(items.extractItem(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT, 1, false).getCount(), 1, "extracting through " + side);
            IEnergyStorage energy = energy(helper, CENTER, side);
            helper.assertTrue(energy != null && energy.canReceive() && !energy.canExtract(), "the workbench takes energy on " + side);
        }
        SideConfig config = workbench.sideConfig();
        helper.assertValueEqual(config.modes(SideConfig.Type.ENERGY).size(), 2, "a consumer offers Off and In");
        helper.assertValueEqual(config.mode(SideConfig.Type.ENERGY, RelativeSide.TOP), SideMode.INPUT, "a consumer's default");
        helper.assertValueEqual(config.mode(SideConfig.Type.ITEMS, RelativeSide.TOP), SideMode.BOTH, "the item default");
        helper.assertTrue(!config.eject(), "eject starts off");

        BasicGeneratorBlockEntity generator = place(helper, QMBlocks.BASIC_GENERATOR.get(), ABOVE, Direction.NORTH);
        helper.assertValueEqual(generator.sideConfig().mode(SideConfig.Type.ENERGY, RelativeSide.BACK), SideMode.OUTPUT, "a generator's default");
        IEnergyStorage generatorEnergy = energy(helper, ABOVE, Direction.SOUTH);
        helper.assertTrue(generatorEnergy != null && generatorEnergy.canExtract() && !generatorEnergy.canReceive(), "the generator gives energy");

        place(helper, QMBlocks.LIGHT_SOURCE.get(), new BlockPos(0, 1, 0), Direction.NORTH);
        helper.assertTrue(items(helper, new BlockPos(0, 1, 0), Direction.UP) == null, "a machine without slots offers no items");
        helper.assertTrue(energy(helper, new BlockPos(0, 1, 0), Direction.UP) != null, "a machine without slots still takes energy");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aFaceSetToOffExposesNothing(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), CENTER, Direction.NORTH);
        workbench.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.BOTTOM, SideMode.NONE);
        workbench.sideConfig().setMode(SideConfig.Type.ENERGY, RelativeSide.BOTTOM, SideMode.NONE);

        helper.assertTrue(items(helper, CENTER, Direction.DOWN) == null, "items below");
        helper.assertTrue(energy(helper, CENTER, Direction.DOWN) == null, "energy below");
        helper.assertTrue(items(helper, CENTER, Direction.UP) != null, "items above");
        helper.assertTrue(energy(helper, CENTER, Direction.UP) != null, "energy above");
        helper.assertTrue(!workbench.sideConfig().setMode(SideConfig.Type.ENERGY, RelativeSide.TOP, SideMode.OUTPUT), "a consumer can't give energy");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void inAndOutFacesRestrictPipes(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), CENTER, Direction.NORTH);
        workbench.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.TOP, SideMode.INPUT);
        workbench.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.BOTTOM, SideMode.OUTPUT);
        workbench.inventory().insertOutput(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT, new ItemStack(QMItems.SILICON.get(), 4), false);
        IItemHandler in = items(helper, CENTER, Direction.UP);
        IItemHandler out = items(helper, CENTER, Direction.DOWN);

        helper.assertTrue(in.insertItem(0, new ItemStack(Items.SAND, 2), false).isEmpty(), "In accepts inputs");
        helper.assertTrue(in.extractItem(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT, 1, false).isEmpty(), "In gives no outputs");
        helper.assertValueEqual(out.insertItem(1, new ItemStack(Items.SAND), false).getCount(), 1, "Out refuses inputs");
        helper.assertTrue(!out.isItemValid(1, new ItemStack(Items.SAND)), "Out reports inputs as invalid");
        helper.assertValueEqual(out.extractItem(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT, 3, false).getCount(), 3, "Out gives outputs");
        helper.assertTrue(out.extractItem(0, 1, false).isEmpty(), "Out keeps inputs the slot accepts");

        BasicGeneratorBlockEntity generator = place(helper, QMBlocks.BASIC_GENERATOR.get(), ABOVE, Direction.NORTH);
        generator.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.TOP, SideMode.OUTPUT);
        generator.inventory().setStackInSlot(BasicGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.BUCKET));
        helper.assertTrue(items(helper, ABOVE, Direction.UP).extractItem(BasicGeneratorBlockEntity.FUEL_SLOT, 1, false).is(Items.BUCKET),
                "Out gives the bucket a lava bucket leaves");

        IEnergyStorage generatorEnergy = energy(helper, ABOVE, Direction.UP);
        generator.energy().setEnergy(1_000);
        generator.sideConfig().setMode(SideConfig.Type.ENERGY, RelativeSide.TOP, SideMode.NONE);
        helper.assertTrue(energy(helper, ABOVE, Direction.UP) == null, "energy off on top");
        helper.assertTrue(generatorEnergy.getEnergyStored() == 1_000, "the old view still reads the buffer");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void facesTurnWithTheMachine(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), CENTER, Direction.NORTH);
        workbench.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.LEFT, SideMode.NONE);
        // Facing north, the front looks north; a player in front looks south, with east on their left.
        helper.assertTrue(items(helper, CENTER, Direction.EAST) == null, "left of a north-facing machine is east");
        helper.assertTrue(items(helper, CENTER, Direction.WEST) != null, "right of a north-facing machine");
        helper.assertValueEqual(workbench.sideMode(SideConfig.Type.ITEMS, Direction.EAST), SideMode.NONE, "sideMode east");

        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(CENTER);
        BlockCapabilityCache<IItemHandler, Direction> south = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, level, absolute, Direction.SOUTH);
        helper.assertTrue(south.getCapability() != null, "south before turning");

        // The same block in another state keeps its block entity, and with it the configuration.
        level.setBlock(absolute, level.getBlockState(absolute).setValue(MachineBlock.FACING, Direction.EAST), Block.UPDATE_ALL);
        helper.assertTrue(helper.getBlockEntity(CENTER) == workbench, "turning keeps the block entity");
        helper.assertTrue(items(helper, CENTER, Direction.SOUTH) == null, "left of an east-facing machine is south");
        helper.assertTrue(items(helper, CENTER, Direction.EAST) != null, "east is the front now");
        helper.assertTrue(south.getCapability() == null, "a cache sees the turn");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aConfigChangeInvalidatesCachedCapabilities(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), CENTER, Direction.NORTH);
        ServerLevel level = helper.getLevel();
        BlockPos absolute = helper.absolutePos(CENTER);
        BlockCapabilityCache<IItemHandler, Direction> items = BlockCapabilityCache.create(Capabilities.ItemHandler.BLOCK, level, absolute, Direction.UP);
        BlockCapabilityCache<IEnergyStorage, Direction> energy = BlockCapabilityCache.create(Capabilities.EnergyStorage.BLOCK, level, absolute, Direction.UP);
        helper.assertTrue(items.getCapability() != null && energy.getCapability() != null, "before");

        workbench.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.TOP, SideMode.NONE);
        workbench.sideConfig().setMode(SideConfig.Type.ENERGY, RelativeSide.TOP, SideMode.NONE);
        helper.assertTrue(items.getCapability() == null && energy.getCapability() == null, "after turning the top off");

        workbench.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.TOP, SideMode.INPUT);
        IItemHandler in = items.getCapability();
        helper.assertTrue(in != null && in.extractItem(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT, 1, true).isEmpty(), "after setting the top to In");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theConfigSurvivesSavingAndOldSavesGetTheDefaults(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), CENTER, Direction.NORTH);
        workbench.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.BACK, SideMode.OUTPUT);
        workbench.sideConfig().setMode(SideConfig.Type.ENERGY, RelativeSide.LEFT, SideMode.NONE);
        workbench.sideConfig().setEject(true);
        int configured = workbench.sideConfig().pack();
        CompoundTag saved = workbench.saveWithoutMetadata(helper.getLevel().registryAccess());

        LaboratoryWorkbenchBlockEntity copy = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), ABOVE, Direction.NORTH);
        int defaults = copy.sideConfig().pack();
        copy.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertValueEqual(copy.sideConfig().pack(), configured, "the loaded configuration");
        helper.assertTrue(energy(helper, ABOVE, Direction.EAST) == null, "the loaded configuration's capabilities");

        LaboratoryWorkbenchBlockEntity old = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), new BlockPos(0, 1, 0), Direction.NORTH);
        CompoundTag oldSave = saved.copy();
        oldSave.remove("side_config");
        old.loadWithComponents(oldSave, helper.getLevel().registryAccess());
        helper.assertValueEqual(old.sideConfig().pack(), defaults, "a save from before side configuration");

        CompoundTag odd = saved.copy();
        odd.getCompound("side_config").getCompound("items").putString("back", "sideways");
        odd.getCompound("side_config").getCompound("energy").putString("top", "output");
        LaboratoryWorkbenchBlockEntity strange = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), new BlockPos(2, 1, 0), Direction.NORTH);
        strange.loadWithComponents(odd, helper.getLevel().registryAccess());
        helper.assertValueEqual(strange.sideConfig().mode(SideConfig.Type.ITEMS, RelativeSide.BACK), SideMode.BOTH, "an unknown mode");
        helper.assertValueEqual(strange.sideConfig().mode(SideConfig.Type.ENERGY, RelativeSide.TOP), SideMode.INPUT, "a mode the machine doesn't offer");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theMenuSyncsTheConfigAndTheServerKeepsOnlyWhatTheMachineOffers(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), CENTER, Direction.NORTH);
        BlockPos pos = helper.absolutePos(CENTER);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            player.moveTo(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 2.5);
            int containerId = 7;
            MachineMenu menu = (MachineMenu) workbench.createMenu(containerId, player.getInventory(), player);
            player.containerMenu = menu;
            helper.assertValueEqual(menu.value(MachineBlockEntity.DATA_SIDE_CONFIG), workbench.sideConfig().pack(), "the menu value");
            helper.assertValueEqual(menu.value(MachineBlockEntity.DATA_SIDE_ABILITIES), workbench.sideConfig().abilities(), "the abilities value");

            SideConfig request = menu.sideConfig();
            helper.assertValueEqual(request.pack(), workbench.sideConfig().pack(), "the client's copy round-trips");
            helper.assertValueEqual(request.modes(SideConfig.Type.ENERGY), workbench.sideConfig().modes(SideConfig.Type.ENERGY), "the client's modes");
            request.setMode(SideConfig.Type.ITEMS, RelativeSide.RIGHT, SideMode.NONE);
            request.setEject(true);
            // A forged value from a client that claims every ability: energy output on a consumer, and an Out 2 face on a
            // machine with one output.
            SideConfig forger = SideConfig.unpack(request.pack(), ~0);
            forger.setMode(SideConfig.Type.ENERGY, RelativeSide.FRONT, SideMode.OUTPUT);
            forger.setMode(SideConfig.Type.ITEMS, RelativeSide.LEFT, SideMode.OUTPUT_2);
            MenuActionPayload.dispatch(new SetSideConfigPayload(containerId, forger.pack()), player);

            SideConfig config = workbench.sideConfig();
            helper.assertValueEqual(config.mode(SideConfig.Type.ITEMS, RelativeSide.RIGHT), SideMode.NONE, "the requested item mode");
            helper.assertTrue(config.eject(), "the requested eject");
            helper.assertValueEqual(config.mode(SideConfig.Type.ENERGY, RelativeSide.FRONT), SideMode.INPUT, "energy output refused");
            helper.assertValueEqual(config.mode(SideConfig.Type.ITEMS, RelativeSide.LEFT), SideMode.BOTH, "Out 2 refused");
            helper.assertValueEqual(config.modes(SideConfig.Type.ENERGY).size(), 2, "abilities unchanged");
        } finally {
            player.containerMenu = player.inventoryMenu;
            helper.getLevel().getServer().getPlayerList().remove(player);
        }

        MachineBlockEntity lamp = place(helper, QMBlocks.LIGHT_SOURCE.get(), ABOVE, Direction.NORTH);
        helper.assertTrue(!lamp.sideConfig().setEject(true), "a machine without slots never ejects");
        helper.assertTrue(!lamp.sideConfig().configurable(SideConfig.Type.ITEMS), "nor offers item modes");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void ejectPushesThroughDefaultFacesButSkipsInAndOff(GameTestHelper helper) {
        LaboratoryWorkbenchBlockEntity workbench = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), CENTER, Direction.NORTH);
        BlockPos east = CENTER.east();
        BlockPos west = CENTER.west();
        helper.setBlock(east, Blocks.CHEST);
        helper.setBlock(west, Blocks.CHEST);
        helper.setBlock(ABOVE, Blocks.CHEST);
        // Facing north: leave east on the default In+Out and turn west off.
        workbench.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.RIGHT, SideMode.NONE);
        workbench.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.TOP, SideMode.INPUT);
        workbench.setRedstoneControl(RedstoneControl.NEVER);
        workbench.inventory().insertOutput(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT, new ItemStack(QMItems.SILICON.get(), 64), false);
        workbench.inventory().insertItem(0, new ItemStack(Items.SAND, 5), false);

        helper.runAfterDelay(MachineBlockEntity.EJECT_INTERVAL + 2, () -> {
            helper.assertValueEqual(count(helper, east), 0, "nothing moves with eject off");
            workbench.sideConfig().setEject(true);
            helper.runAfterDelay(2, () -> {
                helper.assertValueEqual(count(helper, east), 64, "a whole stack in one ejection, whatever the redstone control");
                helper.assertValueEqual(count(helper, west), 0, "nothing into an Off face");
                helper.assertValueEqual(count(helper, ABOVE), 0, "nothing into an In face");
                helper.assertValueEqual(workbench.inventory().getStackInSlot(0).getCount(), 5, "inputs stay");
                workbench.inventory().insertOutput(LaboratoryWorkbenchBlockEntity.OUTPUT_SLOT, new ItemStack(QMItems.SILICON.get(), 10), false);
                helper.runAfterDelay(MachineBlockEntity.EJECT_INTERVAL / 2, () -> {
                    helper.assertValueEqual(count(helper, east), 64, "no ejection before the interval is up");
                    helper.runAfterDelay(MachineBlockEntity.EJECT_INTERVAL, () -> {
                        helper.assertValueEqual(count(helper, east), 74, "the next ejection");
                        helper.succeed();
                    });
                });
            });
        });
    }

    /** The guide's Machine Configuration chain: a generator ejecting into a Gate Station hands over each cell within half a second. */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aQubitGeneratorEjectsIntoTheGateStationBesideIt(GameTestHelper helper) {
        QubitGeneratorBlockEntity generator = place(helper, QMBlocks.QUBIT_GENERATOR.get(), CENTER, Direction.NORTH);
        GateStationBlockEntity station = place(helper, QMBlocks.GATE_STATION.get(), CENTER.east(), Direction.NORTH);
        generator.energy().setEnergy(QubitMachineBlockEntity.CAPACITY);
        station.energy().setEnergy(QubitMachineBlockEntity.CAPACITY);
        // Facing north, the generator's left face touches the station to the east.
        generator.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.LEFT, SideMode.OUTPUT);
        generator.sideConfig().setEject(true);

        // Insert just after an ejection, the worst case: the cell waits out a whole interval.
        helper.runAfterDelay(2, () -> {
            generator.inventory().insertItem(QubitMachineBlockEntity.INPUT, QMItems.QUBIT_CELL.toStack(), false);
            helper.runAfterDelay(MachineBlockEntity.EJECT_INTERVAL + 1, () -> {
                helper.assertTrue(generator.inventory().getStackInSlot(QubitMachineBlockEntity.OUTPUT).isEmpty(), "the generator's output");
                ItemStack cell = station.inventory().getStackInSlot(QubitMachineBlockEntity.OUTPUT);
                helper.assertTrue(cell.is(QMItems.QUBIT_CELL.get()) && cell.has(QMDataComponents.QUBIT_STATE), "a processed cell in the station");
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void ejectKeepsWhatTheTargetRefusesAndEmptiesLeftovers(GameTestHelper helper) {
        BasicGeneratorBlockEntity generator = place(helper, QMBlocks.BASIC_GENERATOR.get(), CENTER, Direction.NORTH);
        helper.setBlock(ABOVE, Blocks.CHEST);
        ChestBlockEntity chest = helper.getBlockEntity(ABOVE);
        for (int slot = 1; slot < chest.getContainerSize(); slot++) {
            chest.setItem(slot, new ItemStack(Items.DIRT, 64));
        }
        chest.setItem(0, new ItemStack(Items.BUCKET, 15));
        generator.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.TOP, SideMode.OUTPUT);
        generator.sideConfig().setEject(true);
        generator.inventory().setStackInSlot(BasicGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.BUCKET));

        helper.runAfterDelay(2, () -> {
            helper.assertValueEqual(chest.getItem(0).getCount(), 16, "the bucket a lava bucket leaves");
            helper.assertTrue(generator.inventory().getStackInSlot(BasicGeneratorBlockEntity.FUEL_SLOT).isEmpty(), "the fuel slot");
            generator.inventory().setStackInSlot(BasicGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.BUCKET));
            helper.runAfterDelay(MachineBlockEntity.EJECT_INTERVAL + 1, () -> {
                helper.assertValueEqual(chest.getItem(0).getCount(), 16, "a full chest");
                helper.assertTrue(generator.inventory().getStackInSlot(BasicGeneratorBlockEntity.FUEL_SLOT).is(Items.BUCKET), "what the chest refused stays");
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theGeneratorPushesEnergyOnlyThroughOutFaces(GameTestHelper helper) {
        BasicGeneratorBlockEntity generator = place(helper, QMBlocks.BASIC_GENERATOR.get(), CENTER, Direction.NORTH);
        LaboratoryWorkbenchBlockEntity east = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), CENTER.east(), Direction.NORTH);
        LaboratoryWorkbenchBlockEntity west = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), CENTER.west(), Direction.NORTH);
        LaboratoryWorkbenchBlockEntity above = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), ABOVE, Direction.NORTH);
        // Facing north: west is the generator's right face.
        generator.sideConfig().setMode(SideConfig.Type.ENERGY, RelativeSide.RIGHT, SideMode.NONE);
        above.sideConfig().setMode(SideConfig.Type.ENERGY, RelativeSide.BOTTOM, SideMode.NONE);
        generator.energy().setEnergy(BasicGeneratorBlockEntity.CAPACITY);

        helper.runAfterDelay(5, () -> {
            helper.assertTrue(east.energy().getEnergyStored() > 0, "energy through the Out face");
            helper.assertValueEqual(west.energy().getEnergyStored(), 0, "energy through the Off face");
            helper.assertValueEqual(above.energy().getEnergyStored(), 0, "energy into a neighbour's Off face");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyAMachineWithTwoOutputsOffersOut1AndOut2(GameTestHelper helper) {
        MineralDigesterBlockEntity digester = place(helper, QMBlocks.MINERAL_DIGESTER.get(), CENTER, Direction.NORTH);
        helper.assertValueEqual(digester.sideConfig().modes(SideConfig.Type.ITEMS),
                List.of(SideMode.NONE, SideMode.INPUT, SideMode.OUTPUT, SideMode.OUTPUT_1, SideMode.OUTPUT_2, SideMode.BOTH), "the digester's item modes");
        helper.assertValueEqual(digester.sideConfig().defaultMode(SideConfig.Type.ITEMS), SideMode.BOTH, "the digester's default");
        helper.assertFalse(digester.sideConfig().modes(SideConfig.Type.ENERGY).contains(SideMode.OUTPUT_1), "Out 1 for energy");
        LaboratoryWorkbenchBlockEntity workbench = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), ABOVE, Direction.NORTH);
        helper.assertValueEqual(workbench.sideConfig().modes(SideConfig.Type.ITEMS), List.of(SideMode.NONE, SideMode.INPUT, SideMode.OUTPUT, SideMode.BOTH),
                "the workbench's item modes");
        helper.assertFalse(workbench.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.BACK, SideMode.OUTPUT_2), "Out 2 on one output");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void out1AndOut2FacesEachServeOneOutput(GameTestHelper helper) {
        MineralDigesterBlockEntity digester = place(helper, QMBlocks.MINERAL_DIGESTER.get(), CENTER, Direction.NORTH);
        // Facing north: east is the left face, west the right face, south the back.
        digester.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.LEFT, SideMode.OUTPUT_1);
        digester.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.RIGHT, SideMode.OUTPUT_2);
        digester.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.BACK, SideMode.OUTPUT);
        digester.setRedstoneControl(RedstoneControl.NEVER);
        digester.inventory().setStackInSlot(MineralDigesterBlockEntity.MINERAL_SLOT, new ItemStack(QMItems.RAW_MONAZITE.get(), 4));
        digester.inventory().insertOutput(MineralDigesterBlockEntity.RESULT_SLOT, new ItemStack(QMItems.RARE_EARTH_OXIDE.get(), 4), false);
        digester.inventory().insertOutput(MineralDigesterBlockEntity.BYPRODUCT_SLOT, new ItemStack(QMItems.HELIUM_CANISTER.get(), 4), false);

        IItemHandler first = items(helper, CENTER, Direction.EAST);
        IItemHandler second = items(helper, CENTER, Direction.WEST);
        IItemHandler both = items(helper, CENTER, Direction.SOUTH);
        helper.assertTrue(first != null && second != null && both != null, "a missing item handler");
        for (IItemHandler face : List.of(first, second)) {
            helper.assertValueEqual(face.insertItem(MineralDigesterBlockEntity.MINERAL_SLOT, new ItemStack(QMItems.RAW_MONAZITE.get()), true).getCount(), 1,
                    "an Out 1 or Out 2 face took an input");
            helper.assertTrue(face.extractItem(MineralDigesterBlockEntity.MINERAL_SLOT, 1, true).isEmpty(), "an Out 1 or Out 2 face gave an input");
        }
        helper.assertValueEqual(first.extractItem(MineralDigesterBlockEntity.RESULT_SLOT, 1, false).getCount(), 1, "Out 1 gives the main output");
        helper.assertTrue(first.extractItem(MineralDigesterBlockEntity.BYPRODUCT_SLOT, 1, true).isEmpty(), "Out 1 gave the second output");
        helper.assertValueEqual(second.extractItem(MineralDigesterBlockEntity.BYPRODUCT_SLOT, 1, false).getCount(), 1, "Out 2 gives the second output");
        helper.assertTrue(second.extractItem(MineralDigesterBlockEntity.RESULT_SLOT, 1, true).isEmpty(), "Out 2 gave the main output");
        helper.assertValueEqual(both.extractItem(MineralDigesterBlockEntity.RESULT_SLOT, 1, false).getCount(), 1, "Out gives the main output");
        helper.assertValueEqual(both.extractItem(MineralDigesterBlockEntity.BYPRODUCT_SLOT, 1, false).getCount(), 1, "Out gives the second output");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void ejectSendsEachOutputToItsOwnFace(GameTestHelper helper) {
        MineralDigesterBlockEntity digester = place(helper, QMBlocks.MINERAL_DIGESTER.get(), CENTER, Direction.NORTH);
        BlockPos east = CENTER.east();
        BlockPos west = CENTER.west();
        helper.setBlock(east, Blocks.CHEST);
        helper.setBlock(west, Blocks.CHEST);
        digester.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.LEFT, SideMode.OUTPUT_1);
        digester.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.RIGHT, SideMode.OUTPUT_2);
        digester.setRedstoneControl(RedstoneControl.NEVER);
        digester.inventory().insertOutput(MineralDigesterBlockEntity.RESULT_SLOT, new ItemStack(QMItems.RARE_EARTH_OXIDE.get(), 6), false);
        digester.inventory().insertOutput(MineralDigesterBlockEntity.BYPRODUCT_SLOT, new ItemStack(QMItems.HELIUM_CANISTER.get(), 3), false);
        digester.sideConfig().setEject(true);

        helper.runAfterDelay(MachineBlockEntity.EJECT_INTERVAL + 2, () -> {
            helper.assertValueEqual(countOf(helper, east, QMItems.RARE_EARTH_OXIDE.get()), 6, "oxide out of Out 1");
            helper.assertValueEqual(count(helper, east), 6, "only oxide out of Out 1");
            helper.assertValueEqual(countOf(helper, west, QMItems.HELIUM_CANISTER.get()), 3, "helium out of Out 2");
            helper.assertValueEqual(count(helper, west), 3, "only helium out of Out 2");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void out1AndOut2SurviveSavingAndTheMenu(GameTestHelper helper) {
        MineralDigesterBlockEntity digester = place(helper, QMBlocks.MINERAL_DIGESTER.get(), CENTER, Direction.NORTH);
        digester.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.TOP, SideMode.OUTPUT_1);
        digester.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.BOTTOM, SideMode.OUTPUT_2);
        digester.sideConfig().setEject(true);
        CompoundTag saved = digester.saveWithoutMetadata(helper.getLevel().registryAccess());
        MineralDigesterBlockEntity copy = place(helper, QMBlocks.MINERAL_DIGESTER.get(), new BlockPos(0, 1, 0), Direction.NORTH);
        copy.loadWithComponents(saved, helper.getLevel().registryAccess());
        helper.assertValueEqual(copy.sideConfig().pack(), digester.sideConfig().pack(), "after saving and loading");

        SideConfig client = SideConfig.unpack(digester.sideConfig().pack(), digester.sideConfig().abilities());
        helper.assertValueEqual(client.mode(SideConfig.Type.ITEMS, RelativeSide.TOP), SideMode.OUTPUT_1, "Out 1 in the client's copy");
        helper.assertValueEqual(client.mode(SideConfig.Type.ITEMS, RelativeSide.BOTTOM), SideMode.OUTPUT_2, "Out 2 in the client's copy");
        helper.assertValueEqual(client.modes(SideConfig.Type.ITEMS), digester.sideConfig().modes(SideConfig.Type.ITEMS), "the client's modes");
        helper.assertValueEqual(client.pack(), digester.sideConfig().pack(), "the client's copy round-trips");

        // A one-output machine loading a face saved as Out 1 gets the default.
        LaboratoryWorkbenchBlockEntity workbench = place(helper, QMBlocks.LABORATORY_WORKBENCH.get(), new BlockPos(2, 1, 0), Direction.NORTH);
        CompoundTag workbenchSave = workbench.saveWithoutMetadata(helper.getLevel().registryAccess());
        workbenchSave.getCompound("side_config").getCompound("items").putString("top", "output_1");
        workbench.loadWithComponents(workbenchSave, helper.getLevel().registryAccess());
        helper.assertValueEqual(workbench.sideConfig().mode(SideConfig.Type.ITEMS, RelativeSide.TOP), SideMode.BOTH, "Out 1 on one output");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void clearSetsEveryFaceOffAndEjectOff(GameTestHelper helper) {
        MineralDigesterBlockEntity digester = place(helper, QMBlocks.MINERAL_DIGESTER.get(), CENTER, Direction.NORTH);
        digester.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.LEFT, SideMode.OUTPUT_1);
        digester.sideConfig().setMode(SideConfig.Type.ITEMS, RelativeSide.TOP, SideMode.INPUT);
        digester.sideConfig().setEject(true);
        BlockPos pos = helper.absolutePos(CENTER);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            player.moveTo(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 2.5);
            int containerId = 9;
            MachineMenu menu = (MachineMenu) digester.createMenu(containerId, player.getInventory(), player);
            player.containerMenu = menu;
            // What the panel's Clear button does: clear the client's copy and send it.
            SideConfig request = menu.sideConfig();
            helper.assertTrue(request.clear(), "clearing changed nothing");
            helper.assertFalse(request.clear(), "clearing twice changed something");
            MenuActionPayload.dispatch(new SetSideConfigPayload(containerId, request.pack()), player);
        } finally {
            player.containerMenu = player.inventoryMenu;
            helper.getLevel().getServer().getPlayerList().remove(player);
        }
        SideConfig config = digester.sideConfig();
        for (RelativeSide face : RelativeSide.values()) {
            helper.assertValueEqual(config.mode(SideConfig.Type.ITEMS, face), SideMode.NONE, "items on " + face);
            helper.assertValueEqual(config.mode(SideConfig.Type.ENERGY, face), SideMode.NONE, "energy on " + face);
        }
        helper.assertFalse(config.eject(), "eject after clearing");
        for (Direction side : Direction.values()) {
            helper.assertTrue(items(helper, CENTER, side) == null && energy(helper, CENTER, side) == null, "something connects on " + side);
        }
        helper.succeed();
    }

    private static <M extends MachineBlockEntity> M place(GameTestHelper helper, Block block, BlockPos pos, Direction facing) {
        helper.setBlock(pos, Blocks.AIR);
        helper.setBlock(pos, block.defaultBlockState().setValue(MachineBlock.FACING, facing));
        return helper.getBlockEntity(pos);
    }

    private static IItemHandler items(GameTestHelper helper, BlockPos pos, Direction side) {
        return helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), side);
    }

    private static IEnergyStorage energy(GameTestHelper helper, BlockPos pos, Direction side) {
        return helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, helper.absolutePos(pos), side);
    }

    private static int countOf(GameTestHelper helper, BlockPos chestPos, Item item) {
        ChestBlockEntity chest = helper.getBlockEntity(chestPos);
        return chest.countItem(item);
    }

    private static int count(GameTestHelper helper, BlockPos chestPos) {
        ChestBlockEntity chest = helper.getBlockEntity(chestPos);
        int count = 0;
        for (int slot = 0; slot < chest.getContainerSize(); slot++) {
            count += chest.getItem(slot).getCount();
        }
        return count;
    }
}
