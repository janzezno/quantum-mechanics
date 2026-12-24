package qmech.gametest;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.QMConfig;
import qmech.common.QMLang;
import qmech.common.energy.BasicGeneratorBlockEntity;
import qmech.common.environment.Environments;
import qmech.common.environment.RadiationSource;
import qmech.common.machine.MachineBlock;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataMaps;
import qmech.physics.quantum.Decoherence;
import qmech.physics.quantum.Environment;

/** Every reading is taken at the centre of a 17×5×17 space, so no other test's blocks are within reach. */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class EnvironmentGameTests {

    private static final BlockPos CENTER = new BlockPos(8, 2, 8);
    private static final double EPS = 1e-9;

    private EnvironmentGameTests() {
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aQuietPlainsBlockIsAtRoomTemperature(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(CENTER);
        helper.assertTrue(level.getBiome(center).is(Biomes.PLAINS), "the test area is " + level.getBiome(center).getRegisteredName() + ", not plains");
        helper.assertValueEqual(sample(helper), new Environment(Environments.ROOM_TEMPERATURE, 0, 0), "environment");
        Decoherence decoherence = Environments.decoherence(level, center);
        assertClose(helper, Environments.ROOM_T1, decoherence.t1(), EPS, "T₁ (s)");
        assertClose(helper, 2 * Environments.ROOM_T1, decoherence.t2(), EPS, "T₂ (s)");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void lavaTwoBlocksAwayWarmsByAQuarterOfItsChange(GameTestHelper helper) {
        BlockPos lava = CENTER.north(2);
        helper.setBlock(lava.below(), Blocks.STONE);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(lava.relative(side), Blocks.STONE);
        }
        // The first reading keeps the section's scan; placing the lava has to drop it.
        assertClose(helper, Environments.ROOM_TEMPERATURE, sample(helper).temperature(), EPS, "temperature before (K)");
        helper.setBlock(lava, Blocks.LAVA);
        Environment warm = sample(helper);
        assertClose(helper, Environments.ROOM_TEMPERATURE + 40 / 4.0, warm.temperature(), EPS, "temperature with lava (K)");
        // Well above hf/k, T₁ goes as 1/T.
        double t1 = Environments.decoherence(warm).t1();
        assertClose(helper, Environments.ROOM_T1 * Environments.ROOM_TEMPERATURE / warm.temperature(), t1, 0.01, "T₁ with lava (s)");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void blueIceCoolsAndLengthensT1(GameTestHelper helper) {
        helper.setBlock(CENTER.below(), Blocks.BLUE_ICE);
        Environment cold = sample(helper);
        assertClose(helper, Environments.ROOM_TEMPERATURE - 25, cold.temperature(), EPS, "temperature over blue ice (K)");
        helper.assertTrue(Environments.decoherence(cold).t1() > Environments.ROOM_T1, "T₁ is longer in the cold");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aCampfireWarmsOnlyWhileLit(GameTestHelper helper) {
        BlockPos campfire = CENTER.east();
        helper.setBlock(campfire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false));
        assertClose(helper, Environments.ROOM_TEMPERATURE, sample(helper).temperature(), EPS, "temperature by an unlit campfire (K)");
        helper.setBlock(campfire, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
        assertClose(helper, Environments.ROOM_TEMPERATURE + 20, sample(helper).temperature(), EPS, "temperature by a lit campfire (K)");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aRunningGeneratorShortensOnlyT2ByOneOverDSquared(GameTestHelper helper) {
        BlockPos generatorPos = CENTER.south(2);
        helper.setBlock(generatorPos, QMBlocks.BASIC_GENERATOR.get());
        BasicGeneratorBlockEntity generator = helper.getBlockEntity(generatorPos);
        helper.assertValueEqual(sample(helper).noise(), 0.0, "noise by an idle generator");
        generator.inventory().insertItem(BasicGeneratorBlockEntity.FUEL_SLOT, new ItemStack(Items.COAL), false);
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(generatorPos, MachineBlock.ACTIVE, true);
            Environment environment = sample(helper);
            helper.assertValueEqual(environment.noise(), 1 / 4.0, "noise two blocks from a running generator");
            Decoherence decoherence = Environments.decoherence(environment);
            assertClose(helper, Environments.ROOM_T1, decoherence.t1(), EPS, "T₁ (s)");
            assertClose(helper, 1 / (1 / (2 * Environments.ROOM_T1) + 0.25 * Environments.NOISE_DEPHASING), decoherence.t2(), EPS, "T₂ (s)");
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void machineNoiseReachesEightBlocksAndStopsWithTheMachine(GameTestHelper helper) {
        // 8 blocks away (d² = 64) is in reach, 6 + 6 diagonally (d² = 72) is not.
        BlockPos inReach = CENTER.south(8);
        BlockPos outOfReach = CENTER.south(6).east(6);
        helper.setBlock(inReach, QMBlocks.LABORATORY_WORKBENCH.get().defaultBlockState().setValue(MachineBlock.ACTIVE, true));
        helper.setBlock(outOfReach, QMBlocks.LABORATORY_WORKBENCH.get().defaultBlockState().setValue(MachineBlock.ACTIVE, true));
        helper.assertValueEqual(sample(helper).noise(), 1 / 64.0, "noise from two running workbenches");
        helper.succeedWhen(() -> {
            helper.assertBlockProperty(inReach, MachineBlock.ACTIVE, false);
            helper.assertValueEqual(sample(helper).noise(), 0.0, "noise once the workbenches stop");
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = Environments.SCAN_LIFETIME_TICKS + 20)
    public static void aChangeWithoutNeighbourUpdatesIsSeenWithinTheScanLifetime(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        assertClose(helper, Environments.ROOM_TEMPERATURE, sample(helper).temperature(), EPS, "temperature before (K)");
        // Flag 2 alone tells the clients and not the neighbours, so no event drops the scan.
        level.setBlock(helper.absolutePos(CENTER.west()), Blocks.MAGMA_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
        assertClose(helper, Environments.ROOM_TEMPERATURE, sample(helper).temperature(), EPS, "temperature from the kept scan (K)");
        helper.succeedWhen(() -> assertClose(helper, Environments.ROOM_TEMPERATURE + 15, sample(helper).temperature(), EPS,
                "temperature by magma once the scan is redone (K)"));
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17, timeoutTicks = Environments.LIGHTNING_TICKS + 20)
    public static void lightningMakesABurstOfNoise(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt == null) {
            throw new GameTestAssertException("no lightning bolt");
        }
        bolt.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(CENTER.north(5))));
        bolt.setVisualOnly(true);
        level.addFreshEntity(bolt);
        long struck = level.getGameTime();
        helper.assertValueEqual(sample(helper).noise(), Environments.LIGHTNING_NOISE / 25, "noise five blocks from a strike");
        helper.succeedWhen(() -> {
            helper.assertTrue(level.getGameTime() - struck >= Environments.LIGHTNING_TICKS, "the burst is still on");
            helper.assertValueEqual(sample(helper).noise(), 0.0, "noise after the burst");
        });
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void radiationFromARegisteredSourceShortensT1(GameTestHelper helper) {
        BlockPos center = helper.absolutePos(CENTER);
        RadiationSource source = (level, pos) -> pos.equals(center) ? 2 : 0;
        RadiationSource broken = (level, pos) -> pos.equals(center) ? Double.NaN : 0;
        Environments.registerRadiationSource(source);
        Environments.registerRadiationSource(broken);
        try {
            Environment environment = sample(helper);
            helper.assertValueEqual(environment.radiation(), 2.0, "dose rate (Sv/h), the broken source ignored");
            // Room temperature relaxes at 1/600 s⁻¹ and each Sv/h adds as much again.
            Decoherence decoherence = Environments.decoherence(environment);
            assertClose(helper, Environments.ROOM_T1 / 3, decoherence.t1(), EPS, "T₁ (s)");
        } finally {
            Environments.unregisterRadiationSource(source);
            Environments.unregisterRadiationSource(broken);
        }
        helper.assertValueEqual(sample(helper).radiation(), 0.0, "dose rate once the source is gone");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyMachineIsANoiseSource(GameTestHelper helper) {
        QMBlocks.BLOCKS.getEntries().stream().filter(block -> block.get() instanceof MachineBlock).forEach(block ->
                helper.assertTrue(block.getDelegate().getData(QMDataMaps.EM_NOISE_SOURCES) != null, block.getId() + " makes no noise"));
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void theCommandReportsTheEnvironmentAndCoherenceTimes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos center = helper.absolutePos(CENTER);
        List<Component> messages = new ArrayList<>();
        CommandSource capture = new CommandSource() {
            @Override
            public void sendSystemMessage(Component component) {
                messages.add(component);
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
        CommandSourceStack source = level.getServer().createCommandSourceStack().withSource(capture).withLevel(level)
                .withPosition(Vec3.atBottomCenterOf(center)).withPermission(2);
        double previous = QMConfig.SERVER.coherenceTimeMultiplier.get();
        try {
            QMConfig.SERVER.coherenceTimeMultiplier.set(0.5);
            level.getServer().getCommands().performPrefixedCommand(source, "qmech environment");
        } finally {
            QMConfig.SERVER.coherenceTimeMultiplier.set(previous);
        }
        helper.assertValueEqual(messages.size(), 2, "lines");
        String where = center.getX() + ", " + center.getY() + ", " + center.getZ();
        assertTranslation(helper, messages.get(0), QMLang.COMMAND_ENVIRONMENT, where, "288 K", "0", "0");
        assertTranslation(helper, messages.get(1), QMLang.COMMAND_ENVIRONMENT_QUBIT, "5 min", "10 min", "0.000417");
        helper.succeed();
    }

    private static Environment sample(GameTestHelper helper) {
        return Environments.sample(helper.getLevel(), helper.absolutePos(CENTER));
    }

    private static void assertClose(GameTestHelper helper, double expected, double actual, double tolerance, String what) {
        if (!(Math.abs(actual - expected) <= tolerance)) {
            throw new GameTestAssertException(what + ": expected " + expected + ", got " + actual);
        }
    }

    private static void assertTranslation(GameTestHelper helper, Component line, QMLang key, Object... args) {
        if (!(line.getContents() instanceof TranslatableContents contents) || !contents.getKey().equals(key.key())) {
            throw new GameTestAssertException("expected " + key + ", got " + line);
        }
        helper.assertValueEqual(List.of(contents.getArgs()), List.of(args), key + " arguments");
    }
}
