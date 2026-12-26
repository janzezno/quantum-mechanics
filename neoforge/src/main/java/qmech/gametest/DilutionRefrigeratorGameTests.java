package qmech.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.environment.CryocoolerBlockEntity;
import qmech.common.environment.Cryogenics;
import qmech.common.environment.DilutionRefrigeratorBlockEntity;
import qmech.common.environment.Environments;
import qmech.common.machine.MachineBlock;
import qmech.common.qubit.QubitState;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.physics.quantum.BlochVector;
import qmech.physics.quantum.Environment;
import qmech.physics.thermal.ThermalPhotons;

/** Each refrigerator stands in a 17×5×17 space, so no other test's machines or heat reach it. */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class DilutionRefrigeratorGameTests {

    private static final BlockPos CORE = new BlockPos(8, 2, 8);
    private static final double ROOM = Environments.ROOM_TEMPERATURE;
    private static final BlochVector PLUS = new BlochVector(1, 0, 0);
    private static final long TWENTY_MINUTES = 24_000;
    /** Ticks between samples, plus one for the controller to start: how far a reading may lag. */
    private static final int LAG = DilutionRefrigeratorBlockEntity.SAMPLE_INTERVAL + 2;
    /** After a load the first sample only stamps the clock, so a reading may lag by one more interval. */
    private static final int LOADED_LAG = LAG + DilutionRefrigeratorBlockEntity.SAMPLE_INTERVAL;

    private DilutionRefrigeratorGameTests() {
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 300)
    public static void aFormedPoweredRefrigeratorPrecoolsAlongTheCryocoolerCurve(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = build(helper, CORE, Direction.NORTH);
        int ticks = 200;
        helper.runAfterDelay(ticks, () -> {
            double temperature = fridge.interior().temperature();
            double coldest = Cryogenics.DILUTION.temperatureAfter(ROOM, ROOM, true, ticks / 20.0);
            double warmest = Cryogenics.DILUTION.temperatureAfter(ROOM, ROOM, true, (ticks - LAG) / 20.0);
            helper.assertTrue(temperature >= coldest - 1e-9 && temperature <= warmest + 1e-9,
                    "inside after 10 s: expected " + coldest + "–" + warmest + " K, got " + temperature);
            helper.assertValueEqual(fridge.status(), DilutionRefrigeratorBlockEntity.STATUS_PRECOOLING, "status");
            helper.assertTrue(helper.getBlockState(controller(CORE, Direction.NORTH)).getValue(MachineBlock.ACTIVE), "the controller isn't active");
            int spent = DilutionRefrigeratorBlockEntity.CAPACITY - fridge.energy().getEnergyStored();
            helper.assertTrue(Math.abs(spent - ticks * DilutionRefrigeratorBlockEntity.ENERGY_PER_TICK) <= 2 * DilutionRefrigeratorBlockEntity.ENERGY_PER_TICK,
                    "FE spent in 200 ticks: " + spent);
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 200)
    public static void belowTheCondensingPointItDilutesTowardItsBase(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = build(helper, CORE, Direction.EAST);
        helper.runAfterDelay(LAG, () -> {
            setTemperature(helper, fridge, 4);
            int ticks = 100;
            helper.runAfterDelay(ticks, () -> {
                double temperature = fridge.interior().temperature();
                double coldest = Cryogenics.DILUTION.temperatureAfter(4, ROOM, true, ticks / 20.0);
                double warmest = Cryogenics.DILUTION.temperatureAfter(4, ROOM, true, (ticks - LOADED_LAG) / 20.0);
                helper.assertTrue(temperature >= coldest - 1e-9 && temperature <= warmest + 1e-9,
                        "inside after 5 s from 4 K: expected " + coldest + "–" + warmest + " K, got " + temperature);
                helper.assertValueEqual(fridge.status(), DilutionRefrigeratorBlockEntity.STATUS_DILUTING, "status");
                helper.assertValueEqual(fridge.menuData().get(DilutionRefrigeratorBlockEntity.DATA_TEMPERATURE), (int) Math.round(temperature * 1000),
                        "temperature on the panel (mK)");
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void itFormsWithTheControllerOnAnySide(GameTestHelper helper) {
        Direction[] fronts = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        BlockPos[] cores = {new BlockPos(3, 2, 3), new BlockPos(13, 2, 3), new BlockPos(3, 2, 13), new BlockPos(13, 2, 13)};
        DilutionRefrigeratorBlockEntity[] fridges = new DilutionRefrigeratorBlockEntity[fronts.length];
        for (int i = 0; i < fronts.length; i++) {
            fridges[i] = build(helper, cores[i], fronts[i]);
        }
        helper.runAfterDelay(LAG, () -> {
            for (int i = 0; i < fronts.length; i++) {
                helper.assertTrue(fridges[i].isFormed() && fridges[i].isRunning(), "facing " + fronts[i] + ": " + fridges[i].mismatch());
            }
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 200)
    public static void aBrokenCasingStopsItAndTheInsideWarmsUntilItIsRepaired(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = build(helper, CORE, Direction.NORTH);
        BlockPos casing = CORE.above().east();
        helper.runAfterDelay(LAG, () -> {
            setTemperature(helper, fridge, Cryogenics.DILUTION_BASE_TEMPERATURE);
            helper.getLevel().destroyBlock(helper.absolutePos(casing), false);
            helper.runAfterDelay(LOADED_LAG, () -> {
                helper.assertValueEqual(fridge.status(), DilutionRefrigeratorBlockEntity.STATUS_UNFORMED, "status with a casing gone");
                helper.assertValueEqual(fridge.menuData().get(DilutionRefrigeratorBlockEntity.DATA_MISSING_BLOCK),
                        BuiltInRegistries.BLOCK.getId(QMBlocks.CRYOSTAT_CASING.get()) + 1, "missing block on the panel");
                BlockPos missing = helper.absolutePos(casing);
                helper.assertValueEqual(fridge.menuData().get(DilutionRefrigeratorBlockEntity.DATA_MISSING_X), missing.getX(), "missing x");
                helper.assertValueEqual(fridge.menuData().get(DilutionRefrigeratorBlockEntity.DATA_MISSING_Y), missing.getY(), "missing y");
                helper.assertValueEqual(fridge.menuData().get(DilutionRefrigeratorBlockEntity.DATA_MISSING_Z), missing.getZ(), "missing z");
                double warmed = fridge.interior().temperature();
                helper.assertTrue(warmed > 1, "about a second after the break the inside is past 1 K: " + warmed + " K");
                helper.setBlock(casing, QMBlocks.CRYOSTAT_CASING.get());
                helper.runAfterDelay(2 * LAG, () -> {
                    helper.assertValueEqual(fridge.status(), DilutionRefrigeratorBlockEntity.STATUS_DILUTING, "status once repaired");
                    helper.assertValueEqual(fridge.menuData().get(DilutionRefrigeratorBlockEntity.DATA_MISSING_BLOCK), 0, "missing block once repaired");
                    double repaired = fridge.interior().temperature();
                    helper.runAfterDelay(2 * DilutionRefrigeratorBlockEntity.SAMPLE_INTERVAL, () -> {
                        double cooling = fridge.interior().temperature();
                        helper.assertTrue(cooling < repaired, "once repaired it cools again: " + repaired + " K, then " + cooling + " K");
                        helper.succeed();
                    });
                });
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 200)
    public static void theCasingsShieldTheInsideOnlyWhileFormed(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = build(helper, CORE, Direction.NORTH);
        // A running Cryocooler on a storage three blocks from the controller is the noise outside.
        BlockPos storage = controller(CORE, Direction.NORTH).west(3);
        helper.setBlock(storage, QMBlocks.QUBIT_STORAGE.get());
        helper.setBlock(storage.north(), QMBlocks.CRYOCOOLER.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
        CryocoolerBlockEntity cooler = helper.getBlockEntity(storage.north());
        cooler.energy().setEnergy(CryocoolerBlockEntity.CAPACITY);
        helper.runAfterDelay(LOADED_LAG, () -> {
            double outside = Environments.sample(helper.getLevel(), fridge.getBlockPos()).noise();
            helper.assertTrue(outside > 0, "the cooler makes noise at the controller");
            helper.assertTrue(Math.abs(fridge.interior().noise() - outside * Cryogenics.SHIELD_TRANSMISSION) < 1e-12,
                    "formed, the inside gets a hundredth of " + outside + ": " + fridge.interior().noise());
            helper.getLevel().destroyBlock(helper.absolutePos(CORE.above()), false);
            helper.runAfterDelay(LOADED_LAG, () -> {
                double unshielded = Environments.sample(helper.getLevel(), fridge.getBlockPos()).noise();
                helper.assertTrue(Math.abs(fridge.interior().noise() - unshielded) < 1e-12,
                        "broken, the inside gets all of " + unshielded + ": " + fridge.interior().noise());
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void theCoreHasToStayEmpty(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = build(helper, CORE, Direction.SOUTH);
        helper.setBlock(CORE, Blocks.TORCH);
        helper.runAfterDelay(LAG, () -> {
            helper.assertValueEqual(fridge.status(), DilutionRefrigeratorBlockEntity.STATUS_UNFORMED, "status");
            helper.assertValueEqual(fridge.menuData().get(DilutionRefrigeratorBlockEntity.DATA_MISSING_BLOCK),
                    BuiltInRegistries.BLOCK.getId(Blocks.AIR) + 1, "the panel asks for an empty core");
            helper.assertTrue(fridge.energy().getEnergyStored() == DilutionRefrigeratorBlockEntity.CAPACITY, "an unformed refrigerator draws no FE");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void twoRefrigeratorsSharingAWallStayOffUntilOneIsTakenDown(GameTestHelper helper) {
        BlockPos rightCore = CORE.east(2);
        DilutionRefrigeratorBlockEntity left = build(helper, CORE, Direction.NORTH);
        DilutionRefrigeratorBlockEntity right = build(helper, rightCore, Direction.SOUTH);
        helper.runAfterDelay(LAG, () -> {
            for (DilutionRefrigeratorBlockEntity fridge : new DilutionRefrigeratorBlockEntity[] {left, right}) {
                DilutionRefrigeratorBlockEntity other = fridge == left ? right : left;
                helper.assertValueEqual(fridge.status(), DilutionRefrigeratorBlockEntity.STATUS_UNFORMED, "status");
                helper.assertTrue(fridge.energy().getEnergyStored() == DilutionRefrigeratorBlockEntity.CAPACITY, "a shared cryostat draws no FE");
                helper.assertValueEqual(fridge.menuData().get(DilutionRefrigeratorBlockEntity.DATA_SHARED), 1, "the panel says it is shared");
                helper.assertValueEqual(fridge.menuData().get(DilutionRefrigeratorBlockEntity.DATA_SHARED_X), other.getBlockPos().getX(), "other x");
                helper.assertValueEqual(fridge.menuData().get(DilutionRefrigeratorBlockEntity.DATA_SHARED_Y), other.getBlockPos().getY(), "other y");
                helper.assertValueEqual(fridge.menuData().get(DilutionRefrigeratorBlockEntity.DATA_SHARED_Z), other.getBlockPos().getZ(), "other z");
                helper.assertValueEqual(fridge.menuData().get(DilutionRefrigeratorBlockEntity.DATA_MISSING_X), helper.absolutePos(CORE).getX() + 1,
                        "the shared block is in the wall between them");
            }
            helper.setBlock(rightCore.east(), Blocks.AIR);
            helper.runAfterDelay(LAG, () -> {
                helper.assertValueEqual(left.status(), DilutionRefrigeratorBlockEntity.STATUS_PRECOOLING, "the complete one runs");
                helper.assertValueEqual(right.menuData().get(DilutionRefrigeratorBlockEntity.DATA_SHARED), 0, "the broken one only misses a casing");
                helper.assertValueEqual(right.menuData().get(DilutionRefrigeratorBlockEntity.DATA_MISSING_X), helper.absolutePos(rightCore).getX() + 1,
                        "its missing casing");
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void withoutPowerItStopsAndTheInsideWarms(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = build(helper, CORE, Direction.WEST);
        fridge.energy().setEnergy(0);
        helper.runAfterDelay(LAG, () -> {
            setTemperature(helper, fridge, Cryogenics.DILUTION_BASE_TEMPERATURE);
            helper.runAfterDelay(LOADED_LAG, () -> {
                helper.assertValueEqual(fridge.status(), DilutionRefrigeratorBlockEntity.STATUS_STOPPED, "status");
                helper.assertTrue(fridge.isFormed() && !fridge.isRunning(), "formed but not running");
                double warmed = fridge.interior().temperature();
                helper.assertTrue(warmed > 1, "unpowered, the inside is past 1 K about a second later: " + warmed + " K");
                helper.succeed();
            });
        });
    }

    /** A |+⟩ cell kept 20 minutes at the base, shielded by the casings, keeps practically all its phase. */
    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void cellsInsideSettleAtTheColdShieldedInterior(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity fridge = build(helper, CORE, Direction.NORTH);
        helper.runAfterDelay(LAG, () -> {
            long stamp = helper.getLevel().getGameTime() - TWENTY_MINUTES;
            ItemStack cell = QMItems.QUBIT_CELL.toStack();
            cell.set(QMDataComponents.QUBIT_STATE, QubitState.prepared(PLUS, stamp));
            // A refrigerator outside the world takes the cell without stamping it.
            DilutionRefrigeratorBlockEntity detached = new DilutionRefrigeratorBlockEntity(fridge.getBlockPos(), fridge.getBlockState());
            detached.inventory().setStackInSlot(0, cell);
            CompoundTag saved = detached.saveWithoutMetadata(helper.getLevel().registryAccess());
            saved.putDouble("interior_temperature", Cryogenics.DILUTION_BASE_TEMPERATURE);
            fridge.loadWithComponents(saved, helper.getLevel().registryAccess());
            fridge.energy().setEnergy(DilutionRefrigeratorBlockEntity.CAPACITY);
            helper.runAfterDelay(LAG, () -> {
                double seconds = (helper.getLevel().getGameTime() - stamp) / QubitState.TICKS_PER_SECOND;
                Environment interior = fridge.interior();
                helper.assertValueEqual(interior.temperature(), Cryogenics.DILUTION_BASE_TEMPERATURE, "running at its base, it stays there");
                BlochVector kept = fridge.itemCapability(null).extractItem(0, 1, false).get(QMDataComponents.QUBIT_STATE).vector();
                Environment ambient = Environments.sample(helper.getLevel(), fridge.getBlockPos());
                BlochVector expected = Environments.decoherence(Cryogenics.interior(ambient, Cryogenics.DILUTION_BASE_TEMPERATURE, true)).evolve(PLUS, seconds);
                helper.assertTrue(Math.abs(expected.x() - kept.x()) <= 1e-12, "x after 20 min inside: expected " + expected.x() + ", got " + kept.x());
                helper.assertTrue(kept.x() > 0.99, "the cell keeps its phase: x = " + kept.x());
                helper.assertTrue(fridge.interiorDecoherence().t2() > 86_400, "in a quiet spot T₂ is more than a day: " + fridge.interiorDecoherence().t2() + " s");
                helper.succeed();
            });
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aCryocoolerAgainstTheControllerHasNothingToCool(GameTestHelper helper) {
        build(helper, CORE, Direction.NORTH);
        BlockPos coolerPos = controller(CORE, Direction.NORTH).north();
        helper.setBlock(coolerPos, QMBlocks.CRYOCOOLER.get().defaultBlockState().setValue(MachineBlock.FACING, Direction.SOUTH));
        CryocoolerBlockEntity cooler = helper.getBlockEntity(coolerPos);
        cooler.energy().setEnergy(CryocoolerBlockEntity.CAPACITY);
        helper.runAfterDelay(LAG, () -> {
            helper.assertValueEqual(cooler.menuData().get(CryocoolerBlockEntity.DATA_STATUS), CryocoolerBlockEntity.STATUS_NO_LOAD, "cooler status");
            helper.succeed();
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theGuidesCooldownNumbers(GameTestHelper helper) {
        double toCondense = Cryogenics.DILUTION.secondsToCondense(ROOM);
        double toEntangle = Cryogenics.DILUTION.secondsToReach(ROOM, 0.13);
        double toTwenty = Cryogenics.DILUTION.secondsToReach(ROOM, 0.02);
        helper.assertTrue(toEntangle > 5.5 * 60 && toEntangle < 6.5 * 60, "below 130 mK in about 6 minutes: " + toEntangle + " s");
        helper.assertTrue(toTwenty > 7 * 60 && toTwenty < 7.5 * 60, "to 20 mK in just over 7 minutes: " + toTwenty + " s");
        helper.assertTrue(toCondense > 3 * 60 && toCondense < toEntangle, "precooling comes first: " + toCondense + " s");
        double afterASecond = Cryogenics.DILUTION.temperatureAfter(Cryogenics.DILUTION_BASE_TEMPERATURE, ROOM, false, 1);
        helper.assertTrue(afterASecond > 1, "past 1 K within a second of stopping: " + afterASecond + " K");
        double atFourKelvin = ThermalPhotons.occupation(Environments.QUBIT_FREQUENCY, 4);
        double atHundredMillikelvin = ThermalPhotons.occupation(Environments.QUBIT_FREQUENCY, 0.1);
        helper.assertTrue(Math.round(atFourKelvin) == 16 && Math.abs(atHundredMillikelvin - 0.1) < 0.005,
                "photons at 4 K and 100 mK: " + atFourKelvin + ", " + atHundredMillikelvin);
        helper.succeed();
    }

    private static BlockPos controller(BlockPos core, Direction front) {
        return core.relative(front);
    }

    static DilutionRefrigeratorBlockEntity build(GameTestHelper helper, BlockPos core, Direction front) {
        BlockPos controller = controller(core, front);
        for (BlockPos pos : BlockPos.betweenClosed(core.offset(-1, -1, -1), core.offset(1, 1, 1))) {
            Block block = pos.equals(core) ? Blocks.AIR : pos.equals(controller.below()) ? QMBlocks.MIXING_CHAMBER.get() : QMBlocks.CRYOSTAT_CASING.get();
            if (!pos.equals(controller)) {
                helper.setBlock(pos, block);
            }
        }
        helper.setBlock(controller, QMBlocks.DILUTION_REFRIGERATOR.get().defaultBlockState().setValue(MachineBlock.FACING, front));
        DilutionRefrigeratorBlockEntity fridge = helper.getBlockEntity(controller);
        fridge.energy().setEnergy(DilutionRefrigeratorBlockEntity.CAPACITY);
        return fridge;
    }

    private static void setTemperature(GameTestHelper helper, DilutionRefrigeratorBlockEntity fridge, double temperature) {
        CompoundTag saved = fridge.saveWithoutMetadata(helper.getLevel().registryAccess());
        saved.putDouble("interior_temperature", temperature);
        fridge.loadWithComponents(saved, helper.getLevel().registryAccess());
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = 300)
    public static void halfPowerCoolsAsMuchWhicheverTickItArrives(GameTestHelper helper) {
        DilutionRefrigeratorBlockEntity a = build(helper, new BlockPos(4, 2, 8), Direction.NORTH);
        DilutionRefrigeratorBlockEntity b = build(helper, new BlockPos(12, 2, 8), Direction.NORTH);
        a.energy().setEnergy(0);
        b.energy().setEnergy(50);
        helper.onEachTick(() -> {
            a.energy().receiveEnergy(50, false);
            b.energy().receiveEnergy(50, false);
        });
        helper.runAfterDelay(200, () -> {
            double first = a.interior().temperature();
            double second = b.interior().temperature();
            helper.assertTrue(Math.abs(first - second) < 6, "200 ticks at 50 FE/t, half a tick apart: " + first + " K and " + second + " K");
            helper.succeed();
        });
    }
}
