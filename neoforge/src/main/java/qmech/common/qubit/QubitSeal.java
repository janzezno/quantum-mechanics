package qmech.common.qubit;

import io.netty.buffer.ByteBuf;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;
import java.util.UUID;
import java.util.function.Supplier;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.jetbrains.annotations.Nullable;
import qmech.physics.quantum.BlochVector;

/**
 * Qubit Cell states cross the network sealed: AES-GCM under a key made fresh at each server start, with a random nonce,
 * so a client can neither read a state nor tell two apart. It sends the bytes back unchanged, which keeps a cell's real
 * state through the creative inventory; bytes that don't open (an earlier run, or altered) become the plain
 * placeholder. A client in the server's own process shares the key.
 */
public final class QubitSeal {

    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    /** Three coordinates, the measured flag, the clock, then a pair flag, the pair's id, the half and its custody. */
    private static final int PLAIN_BYTES = 3 * Double.BYTES + 1 + Long.BYTES + 1 + 2 * Long.BYTES + 1 + Integer.BYTES;
    private static final int SEALED_BYTES = NONCE_BYTES + PLAIN_BYTES + TAG_BITS / 8;
    private static final SecureRandom RANDOM = new SecureRandom();

    @Nullable
    private static volatile SecretKey serverKey;

    public static final StreamCodec<ByteBuf, QubitState> STREAM_CODEC = streamCodec(() -> serverKey);

    private QubitSeal() {
    }

    /** A key supplier that gives null stands for a client of a remote server. */
    public static StreamCodec<ByteBuf, QubitState> streamCodec(Supplier<SecretKey> key) {
        StreamCodec<ByteBuf, byte[]> bytes = ByteBufCodecs.byteArray(SEALED_BYTES);
        return StreamCodec.of((buffer, state) -> bytes.encode(buffer, seal(state, key.get())), buffer -> open(bytes.decode(buffer), key.get()));
    }

    /** For tests: the state as a client of a remote server receives it. */
    public static QubitState clientView(QubitState state) {
        return open(seal(state, serverKey), null);
    }

    static byte[] seal(QubitState state, @Nullable SecretKey key) {
        if (state.seal() != null) {
            return state.seal().bytes();
        }
        if (key == null) {
            return new byte[0];
        }
        ByteBuffer plain = ByteBuffer.allocate(PLAIN_BYTES);
        plain.putDouble(state.vector().x()).putDouble(state.vector().y()).putDouble(state.vector().z());
        plain.put((byte) (state.measured() ? 1 : 0)).putLong(state.time());
        QubitState.PairHalf pair = state.pair();
        if (pair != null) {
            plain.put((byte) 1).putLong(pair.id().getMostSignificantBits()).putLong(pair.id().getLeastSignificantBits()).put((byte) pair.half())
                    .putInt(pair.custody());
        }
        byte[] sealed = new byte[SEALED_BYTES];
        byte[] nonce = new byte[NONCE_BYTES];
        RANDOM.nextBytes(nonce);
        System.arraycopy(nonce, 0, sealed, 0, NONCE_BYTES);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, nonce));
            cipher.doFinal(plain.array(), 0, PLAIN_BYTES, sealed, NONCE_BYTES);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("AES-GCM is part of every Java runtime", exception);
        }
        return sealed;
    }

    static QubitState open(byte[] bytes, @Nullable SecretKey key) {
        if (key == null) {
            return bytes.length == 0 ? QubitState.HIDDEN : QubitState.sealed(new Seal(bytes));
        }
        if (bytes.length != SEALED_BYTES) {
            return QubitState.HIDDEN;
        }
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(TAG_BITS, bytes, 0, NONCE_BYTES));
            ByteBuffer plain = ByteBuffer.wrap(cipher.doFinal(bytes, NONCE_BYTES, bytes.length - NONCE_BYTES));
            BlochVector vector = new BlochVector(plain.getDouble(), plain.getDouble(), plain.getDouble());
            boolean measured = plain.get() != 0;
            long time = plain.getLong();
            QubitState.PairHalf pair = plain.get() != 0 ? new QubitState.PairHalf(new UUID(plain.getLong(), plain.getLong()), plain.get(), plain.getInt()) : null;
            return new QubitState(vector, measured, time, pair, null);
        } catch (GeneralSecurityException | IllegalArgumentException exception) {
            // Sealed by an earlier run, or altered.
            return QubitState.HIDDEN;
        }
    }

    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        try {
            KeyGenerator generator = KeyGenerator.getInstance("AES");
            generator.init(128, RANDOM);
            serverKey = generator.generateKey();
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("AES is part of every Java runtime", exception);
        }
    }

    public static void onServerStopped(ServerStoppedEvent event) {
        serverKey = null;
    }

    public record Seal(byte[] bytes) {

        @Override
        public boolean equals(Object other) {
            return other instanceof Seal seal && Arrays.equals(bytes, seal.bytes);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(bytes);
        }

        @Override
        public String toString() {
            return "Seal[" + bytes.length + " bytes]";
        }
    }
}
