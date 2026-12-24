package qmech.datagen;

import com.google.common.hash.HashFunction;
import com.google.common.hash.Hashing;
import com.google.common.hash.HashingOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.concurrent.CompletableFuture;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import qmech.QuantumMechanics;
import qmech.gametest.QMGameTestTemplates;

public class QMGameTestStructureProvider implements DataProvider {

    private final PackOutput.PathProvider pathProvider;

    public QMGameTestStructureProvider(PackOutput output) {
        this.pathProvider = output.createPathProvider(PackOutput.Target.DATA_PACK, "structure");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        return CompletableFuture.runAsync(() -> {
            writeEmpty(output, QMGameTestTemplates.EMPTY_3X3X3, 3, 3, 3);
            writeEmpty(output, QMGameTestTemplates.EMPTY_7X7X7, 7, 7, 7);
            writeEmpty(output, QMGameTestTemplates.EMPTY_4X3X15, 4, 3, 15);
            writeEmpty(output, QMGameTestTemplates.EMPTY_3X3X34, 3, 3, 34);
            writeEmpty(output, QMGameTestTemplates.EMPTY_17X5X17, 17, 5, 17);
        }, Util.backgroundExecutor());
    }

    private void writeEmpty(CachedOutput output, String name, int sizeX, int sizeY, int sizeZ) {
        CompoundTag template = new CompoundTag();
        template.putInt("DataVersion", SharedConstants.getCurrentVersion().getDataVersion().getVersion());
        ListTag size = new ListTag();
        size.add(IntTag.valueOf(sizeX));
        size.add(IntTag.valueOf(sizeY));
        size.add(IntTag.valueOf(sizeZ));
        template.put("size", size);
        template.put("palette", new ListTag());
        template.put("blocks", new ListTag());
        template.put("entities", new ListTag());

        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            HashingOutputStream hashing = new HashingOutputStream(changeDetectionHash(), bytes);
            NbtIo.writeCompressed(template, hashing);
            output.writeIfNeeded(pathProvider.file(QuantumMechanics.rl(name), "nbt"), bytes.toByteArray(), hashing.hash());
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write GameTest structure " + name, e);
        }
    }

    /** SHA-1 only detects a changed file here, as in vanilla's {@code DataProvider}. */
    @SuppressWarnings("deprecation")
    private static HashFunction changeDetectionHash() {
        return Hashing.sha1();
    }

    @Override
    public String getName() {
        return "Quantum Mechanics GameTest structures";
    }
}
