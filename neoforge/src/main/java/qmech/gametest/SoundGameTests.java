package qmech.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredHolder;
import qmech.QuantumMechanics;
import qmech.common.machine.MachineBlockEntity;
import qmech.common.qubit.QubitMachineBlockEntity;
import qmech.common.qubit.QubitState;
import qmech.common.registries.QMBlocks;
import qmech.common.registries.QMDataComponents;
import qmech.common.registries.QMItems;
import qmech.common.registries.QMSoundEvents;
import qmech.common.scanner.QuantumScannerItem;
import qmech.physics.quantum.MeasurementBasis;
import qmech.physics.quantum.RamseySensing;

/**
 * The Detection Screen's clicks and the scanner's verdicts are tested beside their machines. A machine's hum is a client
 * loop, so it is checked in game.
 */
@GameTestHolder(QuantumMechanics.MODID)
@PrefixGameTestTemplate(false)
public class SoundGameTests {

    private static final BlockPos CHAMBER = new BlockPos(0, 1, 1);
    private static final BlockPos VIEWER = new BlockPos(1, 1, 1);
    private static final BlockPos STATION = new BlockPos(2, 1, 1);

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void everySoundHasMonoAudioAndASubtitle(GameTestHelper helper) {
        JsonObject sounds = json("assets/qmech/sounds.json");
        JsonObject english = json("assets/qmech/lang/en_us.json");
        helper.assertValueEqual(sounds.size(), QMSoundEvents.ALL.size(), "sounds.json entries");
        for (DeferredHolder<SoundEvent, SoundEvent> event : QMSoundEvents.ALL) {
            String name = event.getId().getPath();
            JsonObject definition = sounds.getAsJsonObject(name);
            helper.assertTrue(definition != null, name + " has no sounds.json entry");
            String subtitle = definition.get("subtitle").getAsString();
            helper.assertTrue(english.has(subtitle), name + "'s subtitle " + subtitle + " has no English text");
            for (JsonElement sound : definition.getAsJsonArray("sounds")) {
                ResourceLocation file = ResourceLocation.parse(sound.getAsJsonObject().get("name").getAsString());
                byte[] ogg = bytes("assets/" + file.getNamespace() + "/sounds/" + file.getPath() + ".ogg");
                // Minecraft plays a stereo file at the listener, never at the block: positioned sounds must be mono.
                helper.assertValueEqual(vorbisChannels(ogg), 1, file + " channels");
            }
        }
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void measuringACellClicksOnceAndAGateMakesNoSound(GameTestHelper helper) {
        MachineBlockEntity chamber = place(helper, CHAMBER, QMBlocks.MEASUREMENT_CHAMBER.get());
        MachineBlockEntity viewer = place(helper, VIEWER, QMBlocks.BLOCH_VIEWER.get());
        MachineBlockEntity station = place(helper, STATION, QMBlocks.GATE_STATION.get());
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        Vec3 at = Vec3.atCenterOf(helper.absolutePos(VIEWER));
        player.moveTo(at.x, at.y, at.z + 1.5);
        SoundPackets.heard(player);

        int cells = 3;
        for (int i = 0; i < cells; i++) {
            for (MachineBlockEntity machine : List.of(chamber, viewer, station)) {
                pass(helper, machine);
            }
        }
        List<ClientboundSoundPacket> heard = SoundPackets.heard(player);
        SoundEvent measurement = QMSoundEvents.MEASUREMENT.get();
        helper.assertValueEqual(SoundPackets.count(helper, heard, measurement, Vec3.atCenterOf(helper.absolutePos(CHAMBER))), (long) cells, "chamber clicks");
        helper.assertValueEqual(SoundPackets.count(helper, heard, measurement, at), (long) cells, "Bloch Viewer clicks");
        helper.assertValueEqual(SoundPackets.count(heard, measurement), 2L * cells, "measurement sounds in all");
        helper.succeed();
    }

    @GameTest(template = QMGameTestTemplates.EMPTY_3X3X3)
    public static void onlyAFindSoundsLikeAFind(GameTestHelper helper) {
        for (RamseySensing.Verdict verdict : RamseySensing.Verdict.values()) {
            SoundEvent expected = verdict == RamseySensing.Verdict.DETECTED ? QMSoundEvents.SCANNER_FIND.get() : QMSoundEvents.SCANNER_NOTHING.get();
            helper.assertTrue(QuantumScannerItem.sound(verdict) == expected, verdict + " plays " + QuantumScannerItem.sound(verdict).getLocation());
        }
        helper.succeed();
    }

    private static MachineBlockEntity place(GameTestHelper helper, BlockPos pos, Block block) {
        helper.setBlock(pos, block);
        return helper.getBlockEntity(pos);
    }

    private static void pass(GameTestHelper helper, MachineBlockEntity machine) {
        ItemStack cell = QMItems.QUBIT_CELL.toStack();
        cell.set(QMDataComponents.QUBIT_STATE, QubitState.prepared(MeasurementBasis.X.eigenstate(0)));
        machine.energy().setEnergy(QubitMachineBlockEntity.CAPACITY);
        machine.inventory().setStackInSlot(QubitMachineBlockEntity.INPUT, cell);
        MachineBlockEntity.serverTick(helper.getLevel(), machine.getBlockPos(), machine.getBlockState(), machine);
        helper.assertTrue(!machine.inventory().extractItem(QubitMachineBlockEntity.OUTPUT, 1, false).isEmpty(), "the machine didn't pass the cell on");
    }

    /** The channel count in an Ogg Vorbis file's identification header: the byte 11 past its "\1vorbis" mark. */
    private static int vorbisChannels(byte[] ogg) {
        byte[] mark = "\u0001vorbis".getBytes(StandardCharsets.ISO_8859_1);
        for (int i = 0; i + mark.length + 5 < ogg.length; i++) {
            boolean found = true;
            for (int j = 0; j < mark.length && found; j++) {
                found = ogg[i + j] == mark[j];
            }
            if (found) {
                return ogg[i + mark.length + 4];
            }
        }
        return -1;
    }

    private static JsonObject json(String path) {
        return JsonParser.parseString(new String(bytes(path), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    private static byte[] bytes(String path) {
        Path file = ModList.get().getModFileById(QuantumMechanics.MODID).getFile().findResource(path);
        try {
            return Files.readAllBytes(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
