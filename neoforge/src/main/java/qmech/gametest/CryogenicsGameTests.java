package qmech.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.energy.BasicGeneratorBlockEntity;
import qmech.common.environment.CryocoolerBlockEntity;
import qmech.common.environment.Cryogenics;
import qmech.common.environment.Environments;
import qmech.common.machine.MachineBlock;
import qmech.common.qubit.QubitState;
import qmech.common.qubit.QubitStorageBlockEntity;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.physics.quantum.BlochVector;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.Environment;

/** Each setup stands in a 17×5×17 space, so no other test's machines or heat reach it. */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class CryogenicsGameTests {

    private static final BlockPos CENTER = new BlockPos(8, 2, 8);
    private static final BlochVector PLUS = new BlochVector(1, 0, 0);
    private static final long TWENTY_MINUTES = 24_000;
    private static final double ROOM = Environments.ROOM_TEMPERATURE;
    /** Ticks between a storage's samples, plus one for the cooler to start: how far a reading may lag. */
    private static final int LAG = QubitStorageBlockEntity.SAMPLE_INTERVAL + 2;

    private CryogenicsGameTests() {
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 300)
    public static void aCryocoolerCoolsTheStorageAtItsColdHeadAlongTheCryostatCurve(GameTestHelper helper) {
        QubitStorageBlockEntity storage = storage(helper, CENTER);
        CryocoolerBlockEntity cooler = cooler(helper, CENTER.east(), Direction.WEST);
        int ticks = 200;
        helper.runAfterDelay(ticks, () -> {
            double temperature = storage.interior().temperature();
            // Started at room temperature; 10 s at τ = 30 s leave 284 K · e^(−1/3) above 4 K, give or take a sample.
            double coldest = Cryogenics.CRYOSTAT.temperatureAfter(ROOM, ROOM, 1, ticks / 20.0);
            double warmest = Cryogenics.CRYOSTAT.temperatureAfter(ROOM, ROOM, 1, (ticks - LAG) / 20.0);
            helper.assertTrue(temperature >= coldest - 1e-9 && temperature <= warmest + 1e-9,
                    "inside after 10 s: expected " + coldest + "–" + warmest + " K, got " + temperature);
            helper.assertTrue(helper.getBlockState(CENTER.east()).getValue(MachineBlock.ACTIVE), "the cooler isn't active");
            helper.assertValueEqual(cooler.menuData().get(CryocoolerBlockEntity.DATA_STATUS), CryocoolerBlockEntity.STATUS_COOLING, "status");
            helper.assertValueEqual(cooler.menuData().get(CryocoolerBlockEntity.DATA_TEMPERATURE), (int) Math.round(temperature * 1000),
                    "the storage's temperature on the cooler (mK)");
            int spent = CryocoolerBlockEntity.CAPACITY - cooler.energy().getEnergyStored();
            helper.assertTrue(Math.abs(spent - ticks * CryocoolerBlockEntity.ENERGY_PER_TICK) <= CryocoolerBlockEntity.ENERGY_PER_TICK,
                    "FE spent in 200 ticks of cooling: " + spent);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 300)
    public static void twoCoolersCoolTwiceAsFastToTheSameBase(GameTestHelper helper) {
        QubitStorageBlockEntity storage = storage(helper, CENTER);
        cooler(helper, CENTER.east(), Direction.WEST);
        cooler(helper, CENTER.west(), Direction.EAST);
        int ticks = 200;
        helper.runAfterDelay(ticks, () -> {
            double temperature = storage.interior().temperature();
            // Two cold heads: τ = 15 s, so 10 s leave 284 K · e^(−2/3) above 4 K.
            double coldest = Cryogenics.CRYOSTAT.temperatureAfter(ROOM, ROOM, 2, ticks / 20.0);
            double warmest = Cryogenics.CRYOSTAT.temperatureAfter(ROOM, ROOM, 2, (ticks - LAG) / 20.0);
            helper.assertTrue(temperature >= coldest - 1e-9 && temperature <= warmest + 1e-9,
                    "inside after 10 s with two coolers: expected " + coldest + "–" + warmest + " K, got " + temperature);
            // Both are noise sources one block away.
            helper.assertValueEqual(Environments.sample(helper.getLevel(), storage.getBlockPos()).noise(), 2.0, "noise from two coolers");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 500)
    public static void theStorageWarmsBackWhenItsCoolerStops(GameTestHelper helper) {
        QubitStorageBlockEntity storage = storage(helper, CENTER);
        CryocoolerBlockEntity cooler = cooler(helper, CENTER.east(), Direction.WEST);
        cooler.energy().setEnergy(100 * CryocoolerBlockEntity.ENERGY_PER_TICK);
        helper.runAfterDelay(200, () -> {
            helper.assertValueEqual(cooler.menuData().get(CryocoolerBlockEntity.DATA_STATUS), CryocoolerBlockEntity.STATUS_STOPPED, "status");
            helper.assertTrue(!helper.getBlockState(CENTER.east()).getValue(MachineBlock.ACTIVE), "the cooler is still active");
            double cooled = storage.interior().temperature();
            helper.assertTrue(cooled > 4 && cooled < ROOM - 20, "cooling didn't get anywhere: " + cooled + " K");
            helper.runAfterDelay(20, () -> {
                double warmer = storage.interior().temperature();
                helper.assertTrue(warmer > cooled && warmer < ROOM, "unpowered, the inside should warm: " + cooled + " → " + warmer + " K");
                helper.getLevel().destroyBlock(helper.absolutePos(CENTER.east()), true);
                helper.runAfterDelay(200, () -> {
                    double later = storage.interior().temperature();
                    double coldest = Cryogenics.CRYOSTAT.temperatureAfter(warmer, ROOM, 0, (200 - LAG) / 20.0);
                    double warmest = Cryogenics.CRYOSTAT.temperatureAfter(warmer, ROOM, 0, (200 + LAG) / 20.0);
                    helper.assertTrue(later >= coldest - 1e-9 && later <= warmest + 1e-9,
                            "warming for 10 s: expected " + coldest + "–" + warmest + " K, got " + later);
                    helper.succeed();
                });
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aCoolerCoolsOnlyTheStorageAtItsColdHead(GameTestHelper helper) {
        // The cooler's back touches one storage while its cold head faces another.
        QubitStorageBlockEntity behind = storage(helper, CENTER);
        QubitStorageBlockEntity ahead = storage(helper, CENTER.east(2));
        cooler(helper, CENTER.east(), Direction.EAST);
        BlockPos idlePos = CENTER.south(4);
        CryocoolerBlockEntity idle = cooler(helper, idlePos, Direction.EAST);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(ahead.interior().temperature() < ROOM - 20, "the storage at the cold head: " + ahead.interior().temperature() + " K");
            helper.assertValueEqual(behind.interior().temperature(), ROOM, "the storage behind the cooler");
            helper.assertValueEqual(idle.menuData().get(CryocoolerBlockEntity.DATA_STATUS), CryocoolerBlockEntity.STATUS_NO_LOAD, "idle status");
            helper.assertValueEqual(idle.menuData().get(CryocoolerBlockEntity.DATA_TEMPERATURE), -1, "temperature without a storage");
            helper.assertValueEqual(idle.energy().getEnergyStored(), CryocoolerBlockEntity.CAPACITY, "the idle cooler's energy");
            helper.assertTrue(!helper.getBlockState(idlePos).getValue(MachineBlock.ACTIVE), "the idle cooler turned active");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aCoolerPlacedAgainstAStorageTurnsItsColdHeadOntoIt(GameTestHelper helper) {
        storage(helper, CENTER);
        ServerLevel level = helper.getLevel();
        BlockPos storagePos = helper.absolutePos(CENTER);
        for (Direction face : Direction.Plane.HORIZONTAL) {
            BlockState placed = placeAgainst(level, storagePos, face);
            helper.assertValueEqual(placed.getValue(MachineBlock.FACING), face.getOpposite(), "facing when placed on the " + face + " face");
        }
        helper.assertValueEqual(placeAgainst(level, storagePos, Direction.UP).getValue(MachineBlock.FACING), Direction.SOUTH, "facing on top");
        helper.setBlock(CENTER.north(3), Blocks.STONE);
        helper.assertValueEqual(placeAgainst(level, helper.absolutePos(CENTER.north(3)), Direction.EAST).getValue(MachineBlock.FACING),
                Direction.SOUTH, "facing against stone");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void coolingAloneLengthensT1ButItsNoiseKeepsT2Short(GameTestHelper helper) {
        QubitStorageBlockEntity storage = storage(helper, CENTER);
        cooler(helper, CENTER.east(), Direction.WEST);
        helper.runAfterDelay(5, () -> {
            loadCold(helper, storage, new ItemStack[0]);
            helper.runAfterDelay(LAG, () -> {
                Environment ambient = Environments.sample(helper.getLevel(), storage.getBlockPos());
                helper.assertValueEqual(ambient.noise(), 1.0, "the running cooler's noise one block away");
                Decoherence inside = storage.interiorDecoherence();
                // 4 K: T₁ ≈ 12 h. The cooler's noise alone allows T₂ ≤ 1/(1/1200 s) = 20 min.
                helper.assertTrue(inside.t1() > 40_000, "T₁ at 4 K: " + inside.t1() + " s");
                helper.assertTrue(inside.t2() < 1_200, "T₂ next to an unshielded cooler: " + inside.t2() + " s");
                helper.assertValueEqual(storage.menuData().get(QubitStorageBlockEntity.DATA_TEMPERATURE), 4_000, "inside (mK)");
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aShieldLetsInAHundredthOfTheNoise(GameTestHelper helper) {
        QubitStorageBlockEntity storage = storage(helper, CENTER);
        helper.setBlock(CENTER.above(), QMBlocks.DECOHERENCE_SHIELD.get());
        // A burning generator one block away: one unit of noise outside.
        helper.setBlock(CENTER.west(), QMBlocks.BASIC_GENERATOR.get());
        BasicGeneratorBlockEntity generator = helper.getBlockEntity(CENTER.west());
        generator.inventory().setStackInSlot(BasicGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL));
        helper.runAfterDelay(LAG + 1, () -> {
            Environment ambient = Environments.sample(helper.getLevel(), storage.getBlockPos());
            helper.assertValueEqual(ambient.noise(), 1.0, "noise outside");
            Environment inside = storage.interior();
            helper.assertTrue(Math.abs(inside.noise() - 0.01) < 1e-12, "noise inside the shield: " + inside.noise());
            helper.assertValueEqual(inside.temperature(), ROOM, "a shield doesn't cool");
            // Warm and quiet again: T₂ back near 2T₁ = 20 min.
            helper.assertTrue(storage.interiorDecoherence().t2() > 1_150, "T₂ inside the shield: " + storage.interiorDecoherence().t2() + " s");
            helper.setBlock(CENTER.below(), QMBlocks.DECOHERENCE_SHIELD.get());
            helper.runAfterDelay(LAG, () -> {
                helper.assertTrue(Math.abs(storage.interior().noise() - 0.01) < 1e-12, "noise inside two shields: " + storage.interior().noise());
                helper.setBlock(CENTER.below(), Blocks.AIR);
                helper.setBlock(CENTER.above(), Blocks.AIR);
                helper.runAfterDelay(LAG, () -> {
                    helper.assertValueEqual(storage.interior().noise(), 1.0, "noise inside once the shields are gone");
                    helper.succeed();
                });
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 300)
    public static void anUncooledInteriorFollowsItsSurroundingsWithALag(GameTestHelper helper) {
        QubitStorageBlockEntity storage = storage(helper, CENTER);
        BlockPos lava = CENTER.north(2);
        helper.setBlock(lava.below(), Blocks.STONE);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(lava.relative(side), Blocks.STONE);
        }
        helper.runAfterDelay(LAG, () -> {
            helper.setBlock(lava, Blocks.LAVA);
            double hot = Environments.sample(helper.getLevel(), storage.getBlockPos()).temperature();
            helper.assertTrue(hot > ROOM + 5, "lava didn't warm the surroundings: " + hot + " K");
            helper.runAfterDelay(100, () -> {
                double inside = storage.interior().temperature();
                double coolest = Cryogenics.CRYOSTAT.temperatureAfter(ROOM, hot, 0, (100 - LAG) / 20.0);
                double warmest = Cryogenics.CRYOSTAT.temperatureAfter(ROOM, hot, 0, (100 + LAG) / 20.0);
                helper.assertTrue(inside >= coolest - 1e-9 && inside <= warmest + 1e-9,
                        "inside 5 s after the lava: expected " + coolest + "–" + warmest + " K, got " + inside);
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void theInteriorTemperatureIsSavedAndUnloadedTimeLeavesItAlone(GameTestHelper helper) {
        QubitStorageBlockEntity storage = storage(helper, CENTER);
        CompoundTag saved = storage.saveWithoutMetadata(helper.getLevel().registryAccess());
        saved.putDouble("interior_temperature", 12.5);
        storage.loadWithComponents(saved, helper.getLevel().registryAccess());
        // Loaded with no cooler: from here on it warms, but the time before loading doesn't count.
        helper.assertValueEqual(storage.interior().temperature(), 12.5, "inside right after loading");
        CompoundTag again = storage.saveWithoutMetadata(helper.getLevel().registryAccess());
        helper.assertValueEqual(again.getDouble("interior_temperature"), 12.5, "saved temperature");
        helper.runAfterDelay(40, () -> {
            double inside = storage.interior().temperature();
            helper.assertTrue(inside > 12.5 && inside < 100, "after loading it warms from where it was: " + inside + " K");
            helper.succeed();
        });
    }

    /**
     * |+⟩ cells kept 20 minutes at 4 K behind a shield keep nearly all their coherence; beside an unshielded cooler they
     * keep about e⁻¹ of it, as warm ones do.
     */
    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void theSameCellLastsInCryogenicStorage(GameTestHelper helper) {
        // Two setups 7 and 8 blocks apart along x and z, so neither cooler's noise reaches the other storage.
        BlockPos shieldedPos = new BlockPos(5, 2, 4);
        BlockPos barePos = new BlockPos(11, 2, 12);
        QubitStorageBlockEntity shielded = storage(helper, shieldedPos);
        cooler(helper, shieldedPos.west(), Direction.EAST);
        helper.setBlock(shieldedPos.above(), QMBlocks.DECOHERENCE_SHIELD.get());
        QubitStorageBlockEntity bare = storage(helper, barePos);
        cooler(helper, barePos.east(), Direction.WEST);
        helper.runAfterDelay(5, () -> {
            long stamp = helper.getLevel().getGameTime() - TWENTY_MINUTES;
            ItemStack[] cells = {cell(QubitState.prepared(PLUS, stamp))};
            loadCold(helper, shielded, cells);
            loadCold(helper, bare, cells);
            helper.runAfterDelay(LAG, () -> {
                long out = helper.getLevel().getGameTime();
                double seconds = (out - stamp) / QubitState.TICKS_PER_SECOND;
                BlochVector kept = shielded.itemCapability(null).extractItem(0, 1, false).get(QMDataComponents.QUBIT_STATE).vector();
                BlochVector lost = bare.itemCapability(null).extractItem(0, 1, false).get(QMDataComponents.QUBIT_STATE).vector();
                Environment ambient = new Environment(ROOM, 1, 0);
                BlochVector expectedKept = Environments.decoherence(Cryogenics.interior(ambient, 4, true)).evolve(PLUS, seconds);
                BlochVector expectedLost = Environments.decoherence(Cryogenics.interior(ambient, 4, false)).evolve(PLUS, seconds);
                assertClose(helper, expectedKept.x(), kept.x(), 1e-12, "x kept cold and shielded");
                assertClose(helper, expectedLost.x(), lost.x(), 1e-12, "x kept cold beside an unshielded cooler");
                double warm = Environments.decoherence(new Environment(ROOM, 0, 0)).evolve(PLUS, seconds).x();
                helper.assertTrue(kept.x() > 0.95, "cold and shielded, the cell should keep its phase: x = " + kept.x());
                helper.assertTrue(lost.x() < 0.4 && Math.abs(lost.x() - warm) < 0.02,
                        "beside an unshielded cooler it should lose as much as a warm cell (" + warm + "): x = " + lost.x());
                helper.succeed();
            });
        });
    }

    private static QubitStorageBlockEntity storage(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, QMBlocks.QUBIT_STORAGE.get());
        return helper.getBlockEntity(pos);
    }

    private static CryocoolerBlockEntity cooler(GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.setBlock(pos, QMBlocks.CRYOCOOLER.get().defaultBlockState().setValue(MachineBlock.FACING, facing));
        CryocoolerBlockEntity cooler = helper.getBlockEntity(pos);
        cooler.energy().setEnergy(CryocoolerBlockEntity.CAPACITY);
        return cooler;
    }

    private static void loadCold(GameTestHelper helper, QubitStorageBlockEntity storage, ItemStack[] cells) {
        // A storage outside the world takes cells without stamping them.
        QubitStorageBlockEntity detached = new QubitStorageBlockEntity(storage.getBlockPos(), storage.getBlockState());
        for (int slot = 0; slot < cells.length; slot++) {
            detached.inventory().setStackInSlot(slot, cells[slot].copy());
        }
        CompoundTag saved = detached.saveWithoutMetadata(helper.getLevel().registryAccess());
        saved.putDouble("interior_temperature", Cryogenics.BASE_TEMPERATURE);
        storage.loadWithComponents(saved, helper.getLevel().registryAccess());
    }

    private static BlockState placeAgainst(ServerLevel level, BlockPos target, Direction face) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(target).relative(face, 0.5), face, target, false);
        BlockPlaceContext context = new BlockPlaceContext(level, null, InteractionHand.MAIN_HAND, QMItems.CRYOCOOLER.toStack(), hit);
        return QMBlocks.CRYOCOOLER.get().getStateForPlacement(context);
    }

    private static ItemStack cell(QubitState state) {
        ItemStack cell = QMItems.QUBIT_CELL.toStack();
        cell.set(QMDataComponents.QUBIT_STATE, state);
        return cell;
    }

    private static void assertClose(GameTestHelper helper, double expected, double actual, double tolerance, String what) {
        helper.assertTrue(Math.abs(expected - actual) <= tolerance, what + ": expected " + expected + ", got " + actual);
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 300)
    public static void aCoolerShortOfPowerCoolsOnlyTheTicksItRuns(GameTestHelper helper) {
        QubitStorageBlockEntity storage = storage(helper, CENTER);
        CryocoolerBlockEntity cooler = cooler(helper, CENTER.east(), Direction.WEST);
        cooler.energy().setEnergy(0);
        helper.onEachTick(() -> cooler.energy().receiveEnergy(1, false));
        helper.runAfterDelay(200, () -> {
            double temperature = storage.interior().temperature();
            // 200 FE runs it 10 ticks; 12 allows a tick at each end, and no warming in between.
            double coldest = Cryogenics.CRYOSTAT.temperatureAfter(ROOM, ROOM, 1, 12 / 20.0);
            helper.assertTrue(temperature >= coldest, "200 ticks at 1 FE/t cooled the storage to " + temperature + " K, below " + coldest + " K");
            helper.succeed();
        });
    }
}
