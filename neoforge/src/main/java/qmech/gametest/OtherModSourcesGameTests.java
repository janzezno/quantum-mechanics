package qmech.gametest;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import qmech.QuantumMechanics;
import qmech.common.environment.Environments;
import qmech.common.environment.HeatSource;
import qmech.common.environment.NoiseSource;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataMaps;
import qmech.datagen.OtherModSources;
import qmech.physics.quantum.Environment;

/** Dev runs have Mekanism (with Generators) and AE2, so their blocks are real here. */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public final class OtherModSourcesGameTests {

    private static final BlockPos CENTER = new BlockPos(8, 2, 8);
    private static final double EPS = 1e-9;
    /** The mods in every dev run; without them the id checks would pass by checking nothing. */
    private static final Set<String> DEV_MODS = Set.of("mekanism", "mekanismgenerators", "ae2");
    private static final List<String> ON_OFF_PROPERTIES = List.of("lit", "active", "powered");

    private OtherModSourcesGameTests() {
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aMachineThatOffersEnergyIsWeakNoiseWhileItRuns(GameTestHelper helper) {
        Holder<Block> chamberHolder = holder(helper, ResourceLocation.fromNamespaceAndPath("mekanism", "enrichment_chamber"));
        helper.assertTrue(chamberHolder.getData(QMDataMaps.EM_NOISE_SOURCES) == null, "the chamber has a noise entry");
        Block chamber = chamberHolder.value();
        BlockPos pos = CENTER.south(2);
        // Read within this tick: the machine sets its own state from its work on its next tick.
        helper.setBlock(pos, withFlag(helper, chamber.defaultBlockState(), "active", true));
        helper.assertTrue(offersEnergy(helper, pos), "the chamber offers no FE");
        helper.assertValueEqual(sample(helper).noise(), Environments.ENERGY_HOLDER_NOISE / 4, "noise two blocks from a running chamber");
        helper.setBlock(pos, withFlag(helper, chamber.defaultBlockState(), "active", false));
        helper.assertValueEqual(sample(helper).noise(), 0.0, "noise two blocks from an idle chamber");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyBlocksWithAnEnergyProviderAreAskedForEnergy(GameTestHelper helper) {
        helper.assertTrue(Environments.mayOfferEnergy(QMBlocks.BASIC_GENERATOR.get()), "the Basic Generator is not asked");
        helper.assertTrue(Environments.mayOfferEnergy(block(helper, "mekanism", "enrichment_chamber")), "the Enrichment Chamber is not asked");
        helper.assertTrue(!Environments.mayOfferEnergy(Blocks.CHEST), "a chest is asked");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aSilentEntryKeepsTheGuessOffACable(GameTestHelper helper) {
        Block cable = block(helper, "mekanism", "basic_universal_cable");
        BlockPos pos = CENTER.south(1);
        helper.setBlock(pos, cable);
        helper.assertTrue(offersEnergy(helper, pos), "the cable offers no FE, so this proves nothing");
        helper.assertValueEqual(sample(helper).noise(), 0.0, "noise next to a Universal Cable");
        helper.succeed();
    }

    /** A Resistive Heater warms like lava one block away (40 K), by {@code 1/d²}, and only while it is active. */
    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void aResistiveHeaterWarmsOnlyWhileActive(GameTestHelper helper) {
        Block heater = block(helper, "mekanism", "resistive_heater");
        BlockPos pos = CENTER.south(2);
        helper.setBlock(pos, withFlag(helper, heater.defaultBlockState(), "active", true));
        assertClose(Environments.ROOM_TEMPERATURE + 40 / 4.0, sample(helper).temperature(), "temperature by an active heater (K)");
        helper.setBlock(pos, withFlag(helper, heater.defaultBlockState(), "active", false));
        assertClose(Environments.ROOM_TEMPERATURE, sample(helper).temperature(), "temperature by an idle heater (K)");
        helper.succeed();
    }

    /** AE2 says a device has grid power with {@code powered}. */
    @GameTest(template = QMGameTestTemplates.EMPTY_17X5X17)
    public static void anAe2DeviceIsNoiseOnlyWhilePowered(GameTestHelper helper) {
        Block ioPort = block(helper, "ae2", "io_port");
        BlockPos pos = CENTER.south(2);
        helper.setBlock(pos, withFlag(helper, ioPort.defaultBlockState(), "powered", true));
        helper.assertValueEqual(sample(helper).noise(), 1 / 4.0, "noise two blocks from a powered IO Port");
        helper.setBlock(pos, withFlag(helper, ioPort.defaultBlockState(), "powered", false));
        helper.assertValueEqual(sample(helper).noise(), 0.0, "noise two blocks from an unpowered IO Port");
        helper.succeed();
    }

    /** Oritech and Powah are not in dev runs; their ids were checked against their jars ({@link OtherModSources}). */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyEntryForALoadedModNamesARealBlock(GameTestHelper helper) {
        int checked = 0;
        for (OtherModSources.ModSources mod : OtherModSources.ALL) {
            if (!ModList.get().isLoaded(mod.modId())) {
                continue;
            }
            checked++;
            for (OtherModSources.Entry entry : mod.heat()) {
                HeatSource loaded = holder(helper, entry.block()).getData(QMDataMaps.HEAT_SOURCES);
                helper.assertTrue(new HeatSource(entry.amount()).equals(loaded), entry.block() + " loads as heat " + loaded);
            }
            for (OtherModSources.Entry entry : mod.noise()) {
                NoiseSource loaded = holder(helper, entry.block()).getData(QMDataMaps.EM_NOISE_SOURCES);
                helper.assertTrue(new NoiseSource(entry.amount()).equals(loaded), entry.block() + " loads as noise " + loaded);
            }
        }
        helper.assertTrue(checked >= DEV_MODS.size() && DEV_MODS.stream().allMatch(ModList.get()::isLoaded), "dev runs lack one of " + DEV_MODS);
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyOtherModHeatSourceSaysWhenItRuns(GameTestHelper helper) {
        for (OtherModSources.ModSources mod : OtherModSources.ALL) {
            if (!ModList.get().isLoaded(mod.modId())) {
                continue;
            }
            for (OtherModSources.Entry entry : mod.heat()) {
                Block block = holder(helper, entry.block()).value();
                helper.assertTrue(ON_OFF_PROPERTIES.stream().anyMatch(name -> block.getStateDefinition().getProperty(name) instanceof BooleanProperty),
                        entry.block() + " has none of " + ON_OFF_PROPERTIES);
            }
        }
        helper.succeed();
    }

    /** Read from the generated files, since in a dev run every condition is met. */
    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everyOtherModEntryLoadsOnlyWithItsMod(GameTestHelper helper) {
        int foreign = 0;
        for (String map : List.of("heat_sources", "em_noise_sources")) {
            JsonObject values = readDataMap(map).getAsJsonObject("values");
            for (Map.Entry<String, JsonElement> entry : values.entrySet()) {
                String namespace = ResourceLocation.parse(entry.getKey()).getNamespace();
                if (namespace.equals("minecraft") || namespace.equals(QuantumMechanics.MODID)) {
                    continue;
                }
                foreign++;
                JsonArray conditions = entry.getValue().getAsJsonObject().getAsJsonArray("neoforge:conditions");
                boolean onItsMod = conditions != null && conditions.asList().stream().map(JsonElement::getAsJsonObject).anyMatch(condition ->
                        condition.get("type").getAsString().equals("neoforge:mod_loaded") && condition.get("modid").getAsString().equals(namespace));
                helper.assertTrue(onItsMod, map + " entry " + entry.getKey() + " loads without " + namespace);
            }
        }
        long shipped = OtherModSources.ALL.stream().mapToLong(mod -> mod.heat().size() + mod.noise().size()).sum();
        helper.assertValueEqual((long) foreign, shipped, "other-mod entries in the generated files");
        helper.succeed();
    }

    private static JsonObject readDataMap(String name) {
        Path file = ModList.get().getModFileById(QuantumMechanics.MODID).getFile()
                .findResource("data", QuantumMechanics.MODID, "data_maps", "block", name + ".json");
        try {
            return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Holder<Block> holder(GameTestHelper helper, ResourceLocation id) {
        Optional<Holder.Reference<Block>> holder = BuiltInRegistries.BLOCK.getHolder(ResourceKey.create(Registries.BLOCK, id));
        helper.assertTrue(holder.isPresent(), "no block " + id);
        return holder.orElseThrow();
    }

    private static Block block(GameTestHelper helper, String namespace, String path) {
        return holder(helper, ResourceLocation.fromNamespaceAndPath(namespace, path)).value();
    }

    private static BlockState withFlag(GameTestHelper helper, BlockState state, String name, boolean value) {
        Property<?> property = state.getBlock().getStateDefinition().getProperty(name);
        helper.assertTrue(property instanceof BooleanProperty, state.getBlock() + " has no " + name + " property");
        return state.setValue((BooleanProperty) property, value);
    }

    private static boolean offersEnergy(GameTestHelper helper, BlockPos relativePos) {
        BlockPos pos = helper.absolutePos(relativePos);
        if (helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, pos, null) != null) {
            return true;
        }
        for (Direction side : Direction.values()) {
            if (helper.getLevel().getCapability(Capabilities.EnergyStorage.BLOCK, pos, side) != null) {
                return true;
            }
        }
        return false;
    }

    private static Environment sample(GameTestHelper helper) {
        return Environments.sample(helper.getLevel(), helper.absolutePos(CENTER));
    }

    private static void assertClose(double expected, double actual, String what) {
        if (!(Math.abs(actual - expected) <= EPS)) {
            throw new GameTestAssertException(what + ": expected " + expected + ", got " + actual);
        }
    }
}
