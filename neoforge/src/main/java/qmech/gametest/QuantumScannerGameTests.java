package qmech.gametest;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.SplittableRandom;
import java.util.function.LongFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.connection.ConnectionType;
import qmech.QuantumMechanics;
import qmech.common.environment.Environments;
import qmech.common.network.MenuActionPayload;
import qmech.common.network.MenuButtonPayload;
import qmech.common.qubit.QubitCellItem;
import qmech.common.qubit.QubitState;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMRegistries;
import qmech.common.registries.QMScannerTargets;
import qmech.common.registries.QMSoundEvents;
import qmech.common.scanner.ProbeMagazine;
import qmech.common.scanner.QuantumScannerItem;
import qmech.common.scanner.QuantumScannerMenu;
import qmech.common.scanner.ScanReading;
import qmech.common.scanner.ScannerSettings;
import qmech.common.scanner.ScannerTarget;
import qmech.common.scanner.ScannerTargets;
import qmech.physics.quantum.BlochVector;
import qmech.physics.quantum.RamseySensing;

/**
 * The scanner reads 20 blocks round, past its own test space, and nothing is cleared between batches. So a test that
 * plants a vein tunes to sponge, which nothing else in the suite places, and removes it before it finishes.
 */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class QuantumScannerGameTests {

    private static final Vec3 EYE = new Vec3(1.5, 1.5, 0.5);
    private static final BlockPos FEET = new BlockPos(1, 1, 0);
    private static final BlockPos EDGE_BLOCK = new BlockPos(1, 1, 20);
    /** 19.2 blocks from {@link #HOMING_START} and off the diagonal, so the x and z probes read different turns. */
    private static final List<BlockPos> CORNER_VEIN = List.of(new BlockPos(15, 2, 12), new BlockPos(14, 2, 12), new BlockPos(15, 2, 11),
            new BlockPos(15, 1, 12), new BlockPos(15, 3, 12));
    private static final Vec3 HOMING_START = new Vec3(0.5, 2.5, 0.5);
    private static final List<BlockPos> NEAR_VEIN = List.of(new BlockPos(1, 2, 3), new BlockPos(0, 2, 3), new BlockPos(2, 2, 3),
            new BlockPos(1, 1, 3), new BlockPos(1, 2, 4));
    private static final ScannerTarget SPONGE = new ScannerTarget(HolderSet.direct(Blocks.SPONGE.builtInRegistryHolder()),
            Items.SPONGE.builtInRegistryHolder(), 1);
    private static final double[] STRONG_FIELD = {0, 0, 1};
    private static final int SCANS = 20;
    private static final BlochVector PLUS = new BlochVector(1, 0, 0);
    private static final BlochVector MINUS = new BlochVector(-1, 0, 0);
    private static final BlochVector ZERO = new BlochVector(0, 0, 1);

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aBlocksFieldPointsAtItAndFallsAsTheInverseSquareUpTo20Blocks(GameTestHelper helper) {
        List<BlockPos> planted = new ArrayList<>();
        try {
            Vec3 eye = helper.absoluteVec(EYE);
            assertField(helper, QuantumScannerItem.field(helper.getLevel(), eye, SPONGE), 0, 0, 0, "no sponge");
            plant(helper, planted, List.of(new BlockPos(1, 1, 3)), Blocks.SPONGE);
            assertField(helper, QuantumScannerItem.field(helper.getLevel(), eye, SPONGE), 0, 0, 1, "a block 3 blocks south, within the near range");
            ScannerTarget doubled = new ScannerTarget(SPONGE.blocks(), SPONGE.icon(), 2);
            assertField(helper, QuantumScannerItem.field(helper.getLevel(), eye, doubled), 0, 0, 2, "strength 2");
            clear(helper, planted);

            // (4/10)² at 10 blocks and (4/20)² at 20 add up.
            plant(helper, planted, List.of(new BlockPos(1, 1, 10), new BlockPos(1, 1, 20)), Blocks.SPONGE);
            assertField(helper, QuantumScannerItem.field(helper.getLevel(), eye, SPONGE), 0, 0, 0.16 + 0.04, "two blocks south");
            clear(helper, planted);

            // A block up, east and 4 south: √18 blocks off, so (4²/18) along (1, 1, 4)/√18.
            plant(helper, planted, List.of(new BlockPos(2, 2, 4)), Blocks.SPONGE);
            double size = 16 / 18.0 / Math.sqrt(18);
            assertField(helper, QuantumScannerItem.field(helper.getLevel(), eye, SPONGE), size, size, 4 * size, "a block off the axis");
            clear(helper, planted);

            // The field ends at 20 blocks: a block 19.5 blocks away counts, one 20.5 away gives nothing.
            plant(helper, planted, List.of(EDGE_BLOCK), Blocks.SPONGE);
            assertField(helper, QuantumScannerItem.field(helper.getLevel(), helper.absoluteVec(new Vec3(1.5, 1.5, 1)), SPONGE), 0, 0,
                    16 / (19.5 * 19.5), "19.5 blocks");
            assertField(helper, QuantumScannerItem.field(helper.getLevel(), helper.absoluteVec(new Vec3(1.5, 1.5, 0)), SPONGE), 0, 0, 0, "20.5 blocks");
        } finally {
            clear(helper, planted);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aScanReadsOnlyLoadedChunksAndLoadsNone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 far = new Vec3(1_000_000.5, 64.5, 1_000_000.5);
        int chunk = SectionPos.blockToSectionCoord(1_000_000);
        helper.assertTrue(!level.hasChunk(chunk, chunk), "the far chunk was loaded before the scan");
        assertField(helper, QuantumScannerItem.field(level, far, SPONGE), 0, 0, 0, "far away");
        helper.assertTrue(!level.hasChunk(chunk, chunk), "the scan loaded a chunk");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void onlyTheTunedTargetCounts(GameTestHelper helper) {
        ScannerTarget niobium = target(helper, QMScannerTargets.NIOBIUM);
        ScannerTarget monazite = target(helper, QMScannerTargets.MONAZITE);
        Vec3 eye = helper.absoluteVec(EYE);
        assertNoStrayOre(helper, eye);
        List<BlockPos> planted = new ArrayList<>();
        try {
            plant(helper, planted, List.of(new BlockPos(1, 1, 3)), QMBlocks.MONAZITE_ORE.get());
            assertField(helper, QuantumScannerItem.field(helper.getLevel(), eye, niobium), 0, 0, 0, "monazite turned a scanner tuned to niobium");
            assertField(helper, QuantumScannerItem.field(helper.getLevel(), eye, monazite), 0, 0, 1, "monazite");
            clear(helper, planted);
            plant(helper, planted, List.of(new BlockPos(1, 1, 3)), QMBlocks.DEEPSLATE_NIOBIUM_ORE.get());
            assertField(helper, QuantumScannerItem.field(helper.getLevel(), eye, niobium), 0, 0, 1, "deepslate niobium through the ore tag");
        } finally {
            clear(helper, planted);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void freshCellsFindASingleBlockAtTheEdgeOfTheRangeAndNothingPastIt(GameTestHelper helper) {
        List<BlockPos> planted = new ArrayList<>();
        double[] edge;
        double[] past;
        try {
            plant(helper, planted, List.of(EDGE_BLOCK), Blocks.SPONGE);
            edge = QuantumScannerItem.field(helper.getLevel(), helper.absoluteVec(EYE), SPONGE);
            past = QuantumScannerItem.field(helper.getLevel(), helper.absoluteVec(EYE.add(0, 0, -1)), SPONGE);
        } finally {
            clear(helper, planted);
        }
        long now = helper.getLevel().getGameTime();
        // One block 20 blocks away: fresh cells find it all but once in 50,000 scans (RamseySensingTest).
        Survey found = survey(helper, edge, i -> QubitState.prepared(PLUS, now));
        helper.assertValueEqual(found.count(RamseySensing.Verdict.DETECTED), SCANS, "a block at 20 blocks: " + found);
        RamseySensing.Reading total = found.total();
        double bearing = Math.toDegrees(Math.atan2(total.sine(0), total.sine(2)));
        helper.assertTrue(Math.abs(bearing) < 15, "the scans point " + bearing + "° from south: " + found);
        assertField(helper, past, 0, 0, 0, "21 blocks");
        Survey nothing = survey(helper, past, i -> QubitState.prepared(PLUS, now));
        helper.assertTrue(nothing.count(RamseySensing.Verdict.NOTHING) >= SCANS - 1, "a block at 21 blocks: " + nothing);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void freshCellsSayNothingIsWithinRangeWhenNothingIs(GameTestHelper helper) {
        assertField(helper, QuantumScannerItem.field(helper.getLevel(), helper.absoluteVec(EYE), SPONGE), 0, 0, 0, "no sponge");
        long now = helper.getLevel().getGameTime();
        Survey survey = survey(helper, new double[3], i -> QubitState.prepared(PLUS, now));
        // One scan in about 265 over bare rock claims a find.
        helper.assertTrue(survey.count(RamseySensing.Verdict.NOTHING) >= SCANS - 1, "no ore: " + survey);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void theNeedlePointsAtATargetSteeplyAboveAsWellAsAtALevelOne(GameTestHelper helper) {
        // A block 11 blocks up, 3 south and 1 east of the eye: 72° above the horizon, 18° east of south.
        BlockPos above = new BlockPos(2, 12, 3);
        List<BlockPos> planted = new ArrayList<>();
        double[] field;
        try {
            plant(helper, planted, List.of(above), Blocks.SPONGE);
            field = QuantumScannerItem.field(helper.getLevel(), helper.absoluteVec(EYE), SPONGE);
        } finally {
            clear(helper, planted);
        }
        Vec3 offset = Vec3.atCenterOf(above).subtract(EYE);
        double bearing = Math.toDegrees(Math.atan2(-offset.x, offset.z));
        long now = helper.getLevel().getGameTime();
        int wide = 0;
        for (int scan = 0; scan < SCANS; scan++) {
            List<QubitState> cells = new ArrayList<>();
            for (int i = 0; i < QuantumScannerItem.SHOTS; i++) {
                cells.add(QubitState.prepared(PLUS, now));
            }
            ItemStack scanner = scanner(QMScannerTargets.NIOBIUM, new ProbeMagazine(cells, 0));
            ScanReading reading = QuantumScannerItem.spend(helper.getLevel(), helper.absoluteVec(EYE), scanner, QMScannerTargets.NIOBIUM, field,
                    new SplittableRandom(scan)).reading();
            helper.assertValueEqual(reading.verdict(helper.getLevel().registryAccess()), RamseySensing.Verdict.DETECTED, "scan " + scan);
            helper.assertTrue(reading.hasBearing(), "no bearing in scan " + scan);
            // Each scan alone: with the horizontal probes taking only their share of a steep field, about one in four
            // pointed more than 60° off.
            if (Math.abs(Mth.wrapDegrees(reading.bearing() - bearing)) > 60) {
                wide++;
            }
        }
        helper.assertTrue(wide <= 1, wide + " of " + SCANS + " scans pointed more than 60° off a target steeply above");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void walkingAlongTheNeedleAndScanningAgainEndsAtTheVein(GameTestHelper helper) {
        List<BlockPos> planted = new ArrayList<>();
        Vec3 vein = helper.absoluteVec(Vec3.atCenterOf(CORNER_VEIN.getFirst()));
        Vec3 eye = helper.absoluteVec(HOMING_START);
        AABB space = new AABB(helper.absoluteVec(new Vec3(0.5, 2.5, 0.5)), helper.absoluteVec(new Vec3(16.5, 2.5, 16.5)));
        List<String> walk = new ArrayList<>();
        try {
            plant(helper, planted, CORNER_VEIN, Blocks.SPONGE);
            long now = helper.getLevel().getGameTime();
            int scans = 0;
            while (horizontalDistance(eye, vein) > 3) {
                helper.assertTrue(scans < 8, "no vein after 8 scans: " + walk);
                List<QubitState> cells = new ArrayList<>();
                for (int i = 0; i < QuantumScannerItem.SHOTS; i++) {
                    cells.add(QubitState.prepared(PLUS, now));
                }
                ItemStack scanner = scanner(QMScannerTargets.NIOBIUM, new ProbeMagazine(cells, 0));
                double[] field = QuantumScannerItem.field(helper.getLevel(), eye, SPONGE);
                ScanReading reading = QuantumScannerItem.spend(helper.getLevel(), eye, scanner, QMScannerTargets.NIOBIUM, field,
                        new SplittableRandom(100 + scans)).reading();
                walk.add(String.format(Locale.ROOT, "%.1f blocks: %s at %.0f°", eye.distanceTo(vein), reading.verdict(1), reading.bearing()));
                helper.assertValueEqual(reading.verdict(1), RamseySensing.Verdict.DETECTED, "scan " + scans + " of " + walk);
                double yaw = Math.toRadians(reading.bearing());
                Vec3 step = eye.add(-6 * Math.sin(yaw), 0, 6 * Math.cos(yaw));
                eye = new Vec3(Math.clamp(step.x, space.minX, space.maxX), eye.y, Math.clamp(step.z, space.minZ, space.maxZ));
                scans++;
            }
            // The guide's "three to five scans" from the edge of the range.
            helper.assertTrue(scans >= 3 && scans <= 5, "the walk took " + scans + " scans: " + walk);
        } finally {
            clear(helper, planted);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void staleCellsSayTheyHaveLostCoherence(GameTestHelper helper) {
        // Two T₂ of the spot where the cells are read: coherence e⁻² ≈ 0.14.
        double t2 = Environments.decoherence(helper.getLevel(), helper.absolutePos(FEET)).t2();
        long stamp = helper.getLevel().getGameTime() - Math.round(2 * t2 * QubitState.TICKS_PER_SECOND);
        Survey survey = survey(helper, new double[3], i -> QubitState.prepared(PLUS, stamp));
        helper.assertTrue(survey.count(RamseySensing.Verdict.LOW_COHERENCE) >= 16, "stale cells: " + survey);
        // A "nothing" needs every contrast probe up, which stale cells rarely manage (RamseySensingTest).
        helper.assertTrue(survey.count(RamseySensing.Verdict.DETECTED) <= 1 && survey.count(RamseySensing.Verdict.NOTHING) <= 2, "stale cells: " + survey);
        helper.assertTrue(Math.abs(survey.total().coherence() - Math.exp(-2)) < 0.2, "measured coherence " + survey.total().coherence());
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void minusCellsAreAProbeFaultAndZeroCellsFindNothing(GameTestHelper helper) {
        long now = helper.getLevel().getGameTime();
        Survey minus = survey(helper, STRONG_FIELD, i -> QubitState.prepared(MINUS, now));
        helper.assertTrue(minus.count(RamseySensing.Verdict.PROBE_FAULT) >= SCANS - 1, "|−⟩ by a vein: " + minus);
        Survey zero = survey(helper, STRONG_FIELD, i -> QubitState.prepared(ZERO, now));
        helper.assertTrue(zero.count(RamseySensing.Verdict.DETECTED) <= 1, "|0⟩ by a vein: " + zero);
        helper.assertTrue(zero.count(RamseySensing.Verdict.LOW_COHERENCE) + zero.count(RamseySensing.Verdict.PROBE_FAULT) >= SCANS - 2, "|0⟩ by a vein: " + zero);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void readingsSpeakPlainlyAndSetTheNeedle(GameTestHelper helper) {
        HolderLookup.Provider registries = helper.getLevel().registryAccess();
        // Every strength probe up, the 4 east probes up and the other axes even: a target due east, level.
        ScanReading east = reading(18, 3, 4, 2, 2);
        helper.assertValueEqual(east.describe(registries).getString(), "Niobium Ore within 20 blocks, level with you", "east");
        helper.assertTrue(Math.abs(east.bearing() + 90) < 1e-9, "east bearing " + east.bearing());
        helper.assertValueEqual(east.detail().getString(), "Signal 1.00, coherence 90 %, 36 cells, needle within ±35°", "detail");
        helper.assertTrue(Math.abs(reading(18, 3, 2, 2, 4).bearing()) < 1e-9, "south");
        helper.assertTrue(Math.abs(reading(18, 3, 0, 2, 2).bearing() - 90) < 1e-9, "west");
        helper.assertTrue(Math.abs(Math.abs(reading(18, 3, 2, 2, 0).bearing()) - 180) < 1e-9, "north");
        ScanReading below = reading(18, 3, 2, 0, 2);
        helper.assertValueEqual(below.describe(registries).getString(), "Niobium Ore within 20 blocks, below you", "below");
        helper.assertValueEqual(reading(16, 3, 2, 4, 2).describe(registries).getString(), "Niobium Ore within 20 blocks, above you", "above");

        helper.assertTrue(east.hasBearing(), "east has a bearing");
        float facingSouth = east.needle(0, 0);
        helper.assertTrue(Math.abs(facingSouth - 0.75F) < 1e-6, "facing south, east is a quarter turn left: " + facingSouth);
        for (long tick = 1; tick < 200; tick += 7) {
            helper.assertValueEqual(east.needle(0, tick), facingSouth, "the needle moved at tick " + tick);
        }
        helper.assertTrue(Math.abs(east.needle(-90, 0)) < 1e-6 || Math.abs(east.needle(-90, 0) - 1) < 1e-6, "facing east, it points ahead: "
                + east.needle(-90, 0));
        ScanReading steep = reading(18, 3, 4, 0, 2);
        helper.assertValueEqual(steep.describe(registries).getString(), "Niobium Ore within 20 blocks, below you", "steep");
        helper.assertTrue(steep.hasBearing() && Math.abs(steep.bearing() + 90) < 1e-9 && steep.needle(0, 0) == steep.needle(0, 50),
                "a steep target to the east: " + steep.bearing() + "° within " + steep.bearingError());
        for (ScanReading none : List.of(below, reading(18, 3, 2, 2, 2))) {
            helper.assertTrue(!none.hasBearing(), "a bearing for " + none);
            float least = 1;
            float most = 0;
            for (long tick = 0; tick < 200; tick++) {
                float share = Mth.positiveModulo(none.needle(0, tick) - none.needle(0, 0) + 0.5F, 1);
                least = Math.min(least, share);
                most = Math.max(most, share);
            }
            helper.assertTrue(most - least > 0.5F, "the needle swung only " + (most - least) + " of a turn for " + none);
        }

        ScanReading untouched = reading(9, 6, 2, 2, 2);
        helper.assertValueEqual(untouched.describe(registries).getString(), "No Niobium Ore within 20 blocks", "nothing");
        helper.assertValueEqual(untouched.verdict(1), RamseySensing.Verdict.NOTHING, "strength 1");
        helper.assertValueEqual(untouched.verdict(0.05), RamseySensing.Verdict.TOO_FAINT, "strength 0.05");
        helper.assertValueEqual(reading(9, 5, 2, 2, 2).describe(registries).getString(), "Can't tell: the cells have lost coherence (50 % left)",
                "one of 6 down");
        helper.assertValueEqual(reading(10, 4, 2, 2, 2).describe(registries).getString(), "Can't tell: the cells have lost coherence (0 % left)",
                "lost coherence");
        helper.assertValueEqual(reading(9, 0, 2, 2, 2).describe(registries).getString(), "Can't read: the cells aren't in |+⟩", "fault");
        helper.assertValueEqual(reading(2, 3, 2, 2, 2).describe(registries).getString(), "Can't read: the cells aren't in |+⟩", "strength below zero");
        helper.assertValueEqual(new ScanReading(QMScannerTargets.NIOBIUM, 1000, -3, 500, 12, 12, 12),
                new ScanReading(QMScannerTargets.NIOBIUM, 252, 0, 42, 12, 12, 12), "clamped");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyScanSpends36CellsAndReads20Blocks(GameTestHelper helper) {
        helper.assertValueEqual(QuantumScannerItem.SHOTS, 36, "cells per scan");
        helper.assertValueEqual(QuantumScannerItem.RANGE, 20, "range");
        helper.assertValueEqual(QuantumScannerItem.SENSOR.fieldRange(), 20.0, "field range");
        helper.assertValueEqual(ProbeMagazine.CAPACITY, 252, "magazine");
        helper.assertValueEqual(ProbeMagazine.CAPACITY % QuantumScannerItem.SHOTS, 0, "a magazine holds whole scans");
        ScannerSettings old = ScannerSettings.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString("{\"target\": \"qmech:niobium\", \"shots\": 96}"))
                .getOrThrow();
        helper.assertValueEqual(old, ScannerSettings.DEFAULT.withTarget(QMScannerTargets.NIOBIUM), "old settings");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void targetsResolveInIdOrderAndFallBackToNiobium(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<ResourceKey<ScannerTarget>> targets = ScannerTargets.all(level.registryAccess()).stream().map(target -> target.key()).toList();
        helper.assertValueEqual(targets, targets.stream().sorted(Comparator.comparing(ResourceKey::location)).toList(), "id order");
        helper.assertValueEqual(ScannerTargets.resolve(level.registryAccess(), ScannerSettings.DEFAULT).key(), QMScannerTargets.NIOBIUM, "default");
        ScannerSettings diamond = ScannerSettings.DEFAULT.withTarget(QMScannerTargets.DIAMOND);
        helper.assertValueEqual(ScannerTargets.resolve(level.registryAccess(), diamond).key(), QMScannerTargets.DIAMOND, "chosen");
        ScannerSettings last = ScannerSettings.DEFAULT.withTarget(targets.getLast());
        helper.assertValueEqual(ScannerTargets.step(level.registryAccess(), last, true).key(), targets.getFirst(), "wraps round");
        ResourceKey<ScannerTarget> removed = ResourceKey.create(QMRegistries.SCANNER_TARGET, QuantumMechanics.rl("removed"));
        helper.assertValueEqual(ScannerTargets.resolve(level.registryAccess(), ScannerSettings.DEFAULT.withTarget(removed)).key(),
                QMScannerTargets.NIOBIUM, "a removed target");
        helper.assertValueEqual(ScannerTargets.resolve(level.registryAccess(), ScannerSettings.DEFAULT.withTarget(QMScannerTargets.key("iridium"))).key(),
                QMScannerTargets.NIOBIUM, "an empty target");
        helper.assertValueEqual(ScannerTargets.name(level.registryAccess(), QMScannerTargets.NIOBIUM).getString(), "Niobium Ore", "name");
        helper.succeed();
    }

    /** Mekanism is in every dev run, so its osmium shows; no mod in the dev run has iridium, so that target hides. */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyOreIsATargetAndEmptyTagsAreHidden(GameTestHelper helper) {
        HolderLookup.Provider registries = helper.getLevel().registryAccess();
        List<ResourceKey<ScannerTarget>> targets = ScannerTargets.all(registries).stream().map(target -> target.key()).toList();
        for (String material : QMScannerTargets.VANILLA_ORES) {
            helper.assertTrue(targets.contains(QMScannerTargets.key(material)), "vanilla " + material + " is a target");
        }
        helper.assertTrue(targets.containsAll(List.of(QMScannerTargets.NIOBIUM, QMScannerTargets.MONAZITE)), "the mod's own ores are targets");
        helper.assertTrue(targets.contains(QMScannerTargets.key("osmium")), "Mekanism's osmium is a target in a pack with Mekanism");
        helper.assertTrue(BuiltInRegistries.BLOCK.getTag(QMScannerTargets.oreTag("iridium")).map(tag -> tag.size() == 0).orElse(true),
                "no mod in the dev run has iridium ore");
        helper.assertFalse(targets.contains(QMScannerTargets.key("iridium")), "an empty tag is hidden");
        helper.assertValueEqual(ScannerTargets.name(registries, QMScannerTargets.key("netherite_scrap")).getString(), "Ancient Debris", "netherite scrap");
        helper.assertValueEqual(ScannerTargets.name(registries, QMScannerTargets.key("iron")).getString(), "Iron Ore", "iron");
        ScannerTarget hidden = new ScannerTarget(HolderSet.direct(), Optional.empty(), 1);
        helper.assertTrue(hidden.isEmpty(), "a pack's \"blocks\": [] empties a target");
        helper.assertValueEqual(hidden.iconStack().getItem(), Items.BARRIER, "the icon of a target with no blocks");
        helper.succeed();
    }

    /** Without the empty tag files vanilla logs "Not all defined tags ... are present" on a server that lacks those mods. */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyTargetsTagIsShippedEvenWhenEmpty(GameTestHelper helper) {
        List<String> missing = new ArrayList<>();
        helper.getLevel().registryAccess().registryOrThrow(QMRegistries.SCANNER_TARGET).holders().forEach(holder -> holder.value().blocks().unwrapKey()
                .map(tag -> ResourceLocation.fromNamespaceAndPath(tag.location().getNamespace(), "tags/block/" + tag.location().getPath() + ".json"))
                .filter(file -> helper.getLevel().getServer().getResourceManager().getResource(file).isEmpty())
                .ifPresent(file -> missing.add(holder.key().location() + " (" + file + ")")));
        helper.assertTrue(missing.isEmpty(), "targets whose tag no data pack defines: " + missing);
        helper.assertTrue(helper.getLevel().getServer().getResourceManager().getResource(
                ResourceLocation.fromNamespaceAndPath("c", "tags/block/ores/iridium.json")).isPresent(), "the walk looked at the iridium tag");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void aScannerTunedToDiamondFeelsDiamondOre(GameTestHelper helper) {
        ScannerTarget diamond = target(helper, QMScannerTargets.DIAMOND);
        Vec3 eye = helper.absoluteVec(new Vec3(0.5, 1.5, 1.5));
        double[] before = QuantumScannerItem.field(helper.getLevel(), eye, diamond);
        BlockPos ore = new BlockPos(2, 1, 1);
        try {
            helper.setBlock(ore, Blocks.DEEPSLATE_DIAMOND_ORE);
            double[] after = QuantumScannerItem.field(helper.getLevel(), eye, diamond);
            double strength = QuantumScannerItem.SENSOR.field(1, 2);
            assertField(helper, new double[] {after[0] - before[0], after[1] - before[1], after[2] - before[2]},
                    strength, 0, 0, "deepslate diamond ore 2 blocks east");
        } finally {
            helper.setBlock(ore, Blocks.AIR);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aScanSpendsExactlyItsBatchOrNothing(GameTestHelper helper) {
        ServerPlayer player = standing(helper);
        assertNoStrayOre(helper, player.getEyePosition());
        List<BlockPos> planted = new ArrayList<>();
        try {
            plant(helper, planted, NEAR_VEIN, QMBlocks.NIOBIUM_ORE.get());
            long now = helper.getLevel().getGameTime();
            List<QubitState> cells = new ArrayList<>();
            for (int i = 0; i < 54; i++) {
                cells.add(QubitState.prepared(i < 36 ? PLUS : MINUS, now));
            }
            ItemStack scanner = scanner(QMScannerTargets.NIOBIUM, new ProbeMagazine(cells, 3));

            QuantumScannerItem.Scan first = QuantumScannerItem.scan(player, scanner, new SplittableRandom(1));
            ProbeMagazine after = scanner.get(QMDataComponents.PROBE_MAGAZINE);
            // The oldest 36, the |+⟩ ones, went first: the newest, |−⟩, would have read as a fault.
            helper.assertValueEqual(after.prepared(), cells.subList(36, 54), "cells left");
            helper.assertValueEqual(after.spent(), 39, "spent cells");
            helper.assertTrue(first.reading() != null && first.reading().equals(scanner.get(QMDataComponents.SCAN_READING)), "reading kept");
            helper.assertValueEqual(first.reading().shots(), 36, "shots");
            helper.assertValueEqual(first.reading().verdict(helper.getLevel().registryAccess()), RamseySensing.Verdict.DETECTED, "verdict");
            // One scan's bearing is rough with 4 probes per axis (RamseySensingTest).
            helper.assertTrue(Math.abs(first.reading().bearing()) < 60, "the vein lies south: " + first.reading().bearing());

            QuantumScannerItem.Scan second = QuantumScannerItem.scan(player, scanner, new SplittableRandom(2));
            helper.assertTrue(second.reading() == null, "a scan with 18 of 36 cells ran");
            helper.assertValueEqual(scanner.get(QMDataComponents.PROBE_MAGAZINE), after, "a refused scan spent cells");
            helper.assertValueEqual(scanner.get(QMDataComponents.SCAN_READING), first.reading(), "a refused scan changed the reading");
        } finally {
            clear(helper, planted);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void usingTheScannerScansAroundThePlayer(GameTestHelper helper) {
        ServerPlayer player = standing(helper);
        assertNoStrayOre(helper, player.getEyePosition());
        List<BlockPos> planted = new ArrayList<>();
        try {
            plant(helper, planted, NEAR_VEIN, QMBlocks.NIOBIUM_ORE.get());
            player.setYRot(180);
            long now = helper.getLevel().getGameTime();
            List<QubitState> cells = new ArrayList<>();
            for (int i = 0; i < QuantumScannerItem.SHOTS; i++) {
                cells.add(QubitState.prepared(PLUS, now));
            }
            ItemStack scanner = scanner(QMScannerTargets.NIOBIUM, new ProbeMagazine(cells, 0));
            player.setItemInHand(InteractionHand.MAIN_HAND, scanner);
            // The scan draws from the level's random; seeded here so the test reads the same shots every run.
            helper.getLevel().getRandom().setSeed(7);
            SoundPackets.heard(player);
            QMItems.QUANTUM_SCANNER.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
            ItemStack held = player.getMainHandItem();
            ScanReading reading = held.get(QMDataComponents.SCAN_READING);
            helper.assertTrue(reading != null && reading.verdict(helper.getLevel().registryAccess()) == RamseySensing.Verdict.DETECTED, "reading " + reading);
            List<ClientboundSoundPacket> heard = SoundPackets.heard(player);
            helper.assertValueEqual(SoundPackets.count(helper, heard, QMSoundEvents.SCANNER_FIND.get(), player.position()), 1L, "find sounds at the holder");
            helper.assertValueEqual(SoundPackets.count(heard, QMSoundEvents.SCANNER_NOTHING.get()), 0L, "nothing-found sounds");
            helper.assertTrue(Math.abs(reading.bearing()) < 60, "the needle's bearing " + reading.bearing() + "°, not south");
            helper.assertValueEqual(held.get(QMDataComponents.PROBE_MAGAZINE), new ProbeMagazine(List.of(), QuantumScannerItem.SHOTS), "magazine after a scan");
            helper.assertTrue(player.getCooldowns().isOnCooldown(QMItems.QUANTUM_SCANNER.get()), "no cooldown");
        } finally {
            clear(helper, planted);
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X34)
    public static void aScanWithNoTargetInRangeSoundsLikeNothingFound(GameTestHelper helper) {
        ServerPlayer player = standing(helper);
        assertNoStrayOre(helper, player.getEyePosition());
        long now = helper.getLevel().getGameTime();
        List<QubitState> cells = new ArrayList<>();
        for (int i = 0; i < QuantumScannerItem.SHOTS; i++) {
            cells.add(QubitState.prepared(PLUS, now));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, scanner(QMScannerTargets.NIOBIUM, new ProbeMagazine(cells, 0)));
        helper.getLevel().getRandom().setSeed(7);
        SoundPackets.heard(player);
        QMItems.QUANTUM_SCANNER.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        ScanReading reading = player.getMainHandItem().get(QMDataComponents.SCAN_READING);
        helper.assertTrue(reading != null && reading.verdict(helper.getLevel().registryAccess()) == RamseySensing.Verdict.NOTHING, "reading " + reading);
        List<ClientboundSoundPacket> heard = SoundPackets.heard(player);
        helper.assertValueEqual(SoundPackets.count(helper, heard, QMSoundEvents.SCANNER_NOTHING.get(), player.position()), 1L, "nothing-found sounds at the holder");
        helper.assertValueEqual(SoundPackets.count(heard, QMSoundEvents.SCANNER_FIND.get()), 0L, "find sounds");

        QMItems.QUANTUM_SCANNER.get().use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(SoundPackets.heard(player).size(), 0, "sounds from a refused scan");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void loadingSwapsSpentCellsIntoTheInventoryAndStopsWhenFull(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        long now = helper.getLevel().getGameTime();
        List<QubitState> carried = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            carried.add(QubitState.prepared(i % 2 == 0 ? PLUS : ZERO, now - i));
            player.getInventory().setItem(10 + i, cell(carried.get(i)));
        }
        player.getInventory().setItem(30, new ItemStack(Items.STONE));
        ItemStack scanner = scanner(QMScannerTargets.NIOBIUM, new ProbeMagazine(List.of(), 10));
        helper.assertValueEqual(QuantumScannerItem.load(player, scanner), 12, "cells loaded");
        helper.assertValueEqual(scanner.get(QMDataComponents.PROBE_MAGAZINE), new ProbeMagazine(carried, 0), "magazine");
        for (int i = 0; i < 12; i++) {
            ItemStack left = player.getInventory().getItem(10 + i);
            boolean shell = i < 10;
            helper.assertTrue(shell ? isEmptyCell(left) : left.isEmpty(), "slot " + (10 + i) + " holds " + left);
        }
        helper.assertTrue(player.getInventory().getItem(30).is(Items.STONE), "loading took stone");

        List<QubitState> many = new ArrayList<>(carried);
        while (many.size() < ProbeMagazine.CAPACITY - 4) {
            many.add(QubitState.prepared(PLUS, now));
        }
        ItemStack full = scanner(QMScannerTargets.NIOBIUM, new ProbeMagazine(many, 0));
        for (int i = 0; i < 10; i++) {
            player.getInventory().setItem(i, cell(QubitState.prepared(PLUS, now)));
        }
        helper.assertValueEqual(QuantumScannerItem.load(player, full), 4, "cells loaded into 4 free places");
        helper.assertValueEqual(full.get(QMDataComponents.PROBE_MAGAZINE).total(), ProbeMagazine.CAPACITY, "magazine places");
        helper.assertTrue(player.getInventory().getItem(4).has(QMDataComponents.QUBIT_STATE) && player.getInventory().getItem(3).isEmpty(),
                "the first four cells went in, the rest stayed");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void unloadingReturnsPreparedCellsThenEmptyOnes(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        long now = helper.getLevel().getGameTime();
        List<QubitState> prepared = List.of(QubitState.prepared(PLUS, now), QubitState.prepared(ZERO, now - 5), QubitState.prepared(MINUS, now - 9));
        ItemStack scanner = scanner(QMScannerTargets.NIOBIUM, new ProbeMagazine(prepared, 2));
        // The mock player is creative, where vanilla's Inventory.add would claim to take every item and lose the rest.
        helper.assertTrue(player.hasInfiniteMaterials(), "the mock player is no longer creative; test survival too");
        for (int slot = 2; slot < player.getInventory().items.size(); slot++) {
            player.getInventory().setItem(slot, new ItemStack(Items.STONE));
        }
        helper.assertValueEqual(QuantumScannerItem.unload(player, scanner), 2, "cells out with two free slots");
        helper.assertValueEqual(scanner.get(QMDataComponents.PROBE_MAGAZINE), new ProbeMagazine(prepared.subList(2, 3), 2), "magazine left");
        helper.assertValueEqual(player.getInventory().getItem(0).get(QMDataComponents.QUBIT_STATE), prepared.get(0), "first cell out");
        helper.assertValueEqual(player.getInventory().getItem(1).get(QMDataComponents.QUBIT_STATE), prepared.get(1), "second cell out");

        player.getInventory().clearContent();
        helper.assertValueEqual(QuantumScannerItem.unload(player, scanner), 3, "cells out with room");
        helper.assertValueEqual(scanner.get(QMDataComponents.PROBE_MAGAZINE), ProbeMagazine.EMPTY, "emptied magazine");
        helper.assertValueEqual(player.getInventory().getItem(0).get(QMDataComponents.QUBIT_STATE), prepared.get(2), "third cell out");
        helper.assertTrue(isEmptyCell(player.getInventory().getItem(1)) && player.getInventory().getItem(1).getCount() == 2, "two empty cells out, stacked");

        player.getInventory().clearContent();
        player.getInventory().setItem(3, QMItems.QUBIT_CELL.toStack(10));
        scanner.set(QMDataComponents.PROBE_MAGAZINE, new ProbeMagazine(List.of(), 30));
        helper.assertValueEqual(QuantumScannerItem.unload(player, scanner), 30, "shells out");
        helper.assertValueEqual(player.getInventory().getItem(3).getCount(), QubitCellItem.EMPTY_STACK, "the stack topped up");
        helper.assertValueEqual(player.getInventory().getItem(0).getCount(), QubitCellItem.EMPTY_STACK, "a free slot filled");
        helper.assertValueEqual(player.getInventory().getItem(1).getCount(), 8, "the rest");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void menuButtonsStepTheTargetAndLoad(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        player.getInventory().clearContent();
        ItemStack scanner = QMItems.QUANTUM_SCANNER.toStack();
        player.setItemInHand(InteractionHand.OFF_HAND, scanner);
        player.getInventory().setItem(5, cell(QubitState.prepared(PLUS, helper.getLevel().getGameTime())));
        QuantumScannerMenu menu = new QuantumScannerMenu(7, player.getInventory(), InteractionHand.OFF_HAND);
        player.containerMenu = menu;

        List<ResourceKey<ScannerTarget>> targets = ScannerTargets.all(helper.getLevel().registryAccess()).stream().map(target -> target.key()).toList();
        int niobium = targets.indexOf(QMScannerTargets.NIOBIUM);
        ResourceKey<ScannerTarget> before = targets.get(niobium - 1);
        press(player, QuantumScannerMenu.BUTTON_TARGET_UP);
        helper.assertValueEqual(settings(player).target(), Optional.of(targets.get(niobium + 1)), "target after +");
        press(player, QuantumScannerMenu.BUTTON_TARGET_DOWN);
        press(player, QuantumScannerMenu.BUTTON_TARGET_DOWN);
        helper.assertValueEqual(settings(player).target(), Optional.of(before), "target after − twice");
        press(player, QuantumScannerMenu.BUTTON_LOAD);
        helper.assertValueEqual(player.getOffhandItem().get(QMDataComponents.PROBE_MAGAZINE).prepared().size(), 1, "loaded by the button");
        // The screen sees all this through the menu's data only: while the menu is open the server sends no slot
        // changes, so the scanner in the client's hand stays as it was until the menu closes.
        QuantumScannerMenu client = clientCopy(helper, player, menu);
        helper.assertValueEqual(client.target(helper.getLevel().registryAccess()).key(), before, "synced target");
        helper.assertValueEqual(client.prepared(), 1, "synced prepared cells");
        helper.assertValueEqual(client.spent(), 0, "synced spent cells");
        helper.assertTrue(client.reading(helper.getLevel().registryAccess()) == null, "a reading before any scan");
        ScanReading reading = new ScanReading(QMScannerTargets.NIOBIUM, 36, 17, 2, 4, 1, 3);
        player.getOffhandItem().set(QMDataComponents.SCAN_READING, reading);
        helper.assertValueEqual(clientCopy(helper, player, menu).reading(helper.getLevel().registryAccess()), reading, "synced reading");

        press(player, QuantumScannerMenu.BUTTON_UNLOAD);
        helper.assertTrue(player.getOffhandItem().get(QMDataComponents.PROBE_MAGAZINE).total() == 0, "unloaded by the button");
        helper.assertValueEqual(clientCopy(helper, player, menu).prepared(), 0, "synced after unloading");

        MenuActionPayload.dispatch(new MenuButtonPayload(8, QuantumScannerMenu.BUTTON_TARGET_UP), player);
        helper.assertValueEqual(settings(player).target(), Optional.of(before), "a press for another menu");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        helper.assertTrue(!menu.stillValid(player), "the menu outlives the scanner");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void theScannerSavesExactlyAndSendsItsCellsSealed(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        long now = level.getGameTime();
        List<QubitState> cells = List.of(QubitState.prepared(PLUS, now), QubitState.prepared(new BlochVector(0.3, -0.4, 0.2), 123_456_789L));
        ItemStack scanner = scanner(QMScannerTargets.NIOBIUM, new ProbeMagazine(cells, 7));
        scanner.set(QMDataComponents.SCAN_READING, new ScanReading(QMScannerTargets.NIOBIUM, 36, 17, 2, 4, 1, 3));
        ItemStack loaded = ItemStack.parseOptional(level.registryAccess(), (CompoundTag) scanner.save(level.registryAccess()));
        helper.assertTrue(ItemStack.isSameItemSameComponents(loaded, scanner), "saved scanner " + loaded.getComponents());

        byte[] first = packet(level, scanner);
        byte[] second = packet(level, scanner);
        helper.assertTrue(!Arrays.equals(first, second), "two packets of one magazine were the same");
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess(), ConnectionType.NEOFORGE);
        try {
            buffer.writeBytes(first);
            ItemStack decoded = ItemStack.STREAM_CODEC.decode(buffer);
            helper.assertValueEqual(decoded.get(QMDataComponents.PROBE_MAGAZINE), scanner.get(QMDataComponents.PROBE_MAGAZINE), "opened by the server");
            helper.assertValueEqual(decoded.get(QMDataComponents.SCAN_READING), scanner.get(QMDataComponents.SCAN_READING), "reading sent");
        } finally {
            buffer.release();
        }
        helper.succeed();
    }

    private record Survey(Map<RamseySensing.Verdict, Integer> verdicts, RamseySensing.Reading total) {

        int count(RamseySensing.Verdict verdict) {
            return verdicts.getOrDefault(verdict, 0);
        }

        @Override
        public String toString() {
            return verdicts + ", axis sines " + total.sine(0) + ", " + total.sine(1) + ", " + total.sine(2) + ", coherence " + total.coherence();
        }
    }

    private static Survey survey(GameTestHelper helper, double[] field, LongFunction<QubitState> cells) {
        int shots = QuantumScannerItem.SHOTS;
        Map<RamseySensing.Verdict, Integer> verdicts = new EnumMap<>(RamseySensing.Verdict.class);
        int[] plus = new int[RamseySensing.GROUPS];
        for (int scan = 0; scan < SCANS; scan++) {
            List<QubitState> magazine = new ArrayList<>();
            for (int i = 0; i < shots; i++) {
                magazine.add(cells.apply(i));
            }
            ItemStack scanner = scanner(QMScannerTargets.NIOBIUM, new ProbeMagazine(magazine, 0));
            ScanReading reading = QuantumScannerItem.spend(helper.getLevel(), helper.absoluteVec(EYE), scanner, QMScannerTargets.NIOBIUM, field,
                    new SplittableRandom(scan)).reading();
            verdicts.merge(reading.verdict(helper.getLevel().registryAccess()), 1, Integer::sum);
            plus[RamseySensing.STRENGTH_GROUP] += reading.strengthPlus();
            plus[RamseySensing.CONTRAST_GROUP] += reading.contrastPlus();
            plus[0] += reading.axisPlusX();
            plus[1] += reading.axisPlusY();
            plus[2] += reading.axisPlusZ();
        }
        // Whole batches of 36 deal into the same groups as one batch of 720.
        return new Survey(verdicts, new RamseySensing.Reading(shots * SCANS, plus[RamseySensing.STRENGTH_GROUP], plus[RamseySensing.CONTRAST_GROUP], plus[0],
                plus[1], plus[2]));
    }

    private static ScanReading reading(int strengthPlus, int contrastPlus, int axisPlusX, int axisPlusY, int axisPlusZ) {
        return new ScanReading(QMScannerTargets.NIOBIUM, QuantumScannerItem.SHOTS, strengthPlus, contrastPlus, axisPlusX, axisPlusY, axisPlusZ);
    }

    private static double horizontalDistance(Vec3 from, Vec3 to) {
        return Math.hypot(to.x - from.x, to.z - from.z);
    }

    private static ItemStack scanner(ResourceKey<ScannerTarget> target, ProbeMagazine magazine) {
        ItemStack scanner = QMItems.QUANTUM_SCANNER.toStack();
        scanner.set(QMDataComponents.SCANNER_SETTINGS, ScannerSettings.DEFAULT.withTarget(target));
        scanner.set(QMDataComponents.PROBE_MAGAZINE, magazine);
        return scanner;
    }

    private static ServerPlayer standing(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(FEET));
        player.moveTo(at.x, at.y, at.z, 0, 0);
        return player;
    }

    private static ScannerTarget target(GameTestHelper helper, ResourceKey<ScannerTarget> target) {
        return helper.getLevel().registryAccess().registryOrThrow(QMRegistries.SCANNER_TARGET).getOrThrow(target);
    }

    private static void assertNoStrayOre(GameTestHelper helper, Vec3 eye) {
        double[] field = QuantumScannerItem.field(helper.getLevel(), eye, target(helper, QMScannerTargets.NIOBIUM));
        helper.assertTrue(field[0] == 0 && field[1] == 0 && field[2] == 0, "niobium within 20 blocks before the test placed any: "
                + Arrays.toString(field) + ". A test that places niobium removes it when it finishes.");
    }

    private static void assertField(GameTestHelper helper, double[] field, double x, double y, double z, String what) {
        helper.assertTrue(Math.abs(field[0] - x) < 1e-9 && Math.abs(field[1] - y) < 1e-9 && Math.abs(field[2] - z) < 1e-9,
                what + ": field " + Arrays.toString(field) + ", expected [" + x + ", " + y + ", " + z + "]");
    }

    private static void plant(GameTestHelper helper, List<BlockPos> planted, List<BlockPos> blocks, Block block) {
        for (BlockPos pos : blocks) {
            helper.setBlock(pos, block);
            planted.add(pos);
        }
    }

    private static void clear(GameTestHelper helper, List<BlockPos> planted) {
        for (BlockPos pos : planted) {
            helper.setBlock(pos, Blocks.AIR);
        }
        planted.clear();
    }

    /** The menu as a client builds it from the open-screen packet, with the server menu's data copied over. */
    private static QuantumScannerMenu clientCopy(GameTestHelper helper, ServerPlayer player, QuantumScannerMenu server) {
        RegistryFriendlyByteBuf extra = new RegistryFriendlyByteBuf(Unpooled.buffer(), helper.getLevel().registryAccess(), ConnectionType.NEOFORGE);
        try {
            extra.writeEnum(server.hand());
            QuantumScannerMenu client = new QuantumScannerMenu(server.containerId, player.getInventory(), extra);
            for (int i = 0; i < QuantumScannerMenu.DATA_COUNT; i++) {
                client.setData(i, (short) server.data().get(i));
            }
            return client;
        } finally {
            extra.release();
        }
    }

    private static ScannerSettings settings(ServerPlayer player) {
        return player.getOffhandItem().getOrDefault(QMDataComponents.SCANNER_SETTINGS, ScannerSettings.DEFAULT);
    }

    private static void press(ServerPlayer player, int button) {
        MenuActionPayload.dispatch(new MenuButtonPayload(player.containerMenu.containerId, button), player);
    }

    private static ItemStack cell(QubitState state) {
        ItemStack cell = QMItems.QUBIT_CELL.toStack();
        cell.set(QMDataComponents.QUBIT_STATE, state);
        return cell;
    }

    private static boolean isEmptyCell(ItemStack stack) {
        return stack.is(QMItems.QUBIT_CELL.get()) && !stack.has(QMDataComponents.QUBIT_STATE);
    }

    private static byte[] packet(ServerLevel level, ItemStack stack) {
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess(), ConnectionType.NEOFORGE);
        try {
            ItemStack.STREAM_CODEC.encode(buffer, stack);
            byte[] bytes = new byte[buffer.readableBytes()];
            buffer.readBytes(bytes);
            return bytes;
        } finally {
            buffer.release();
        }
    }
}
