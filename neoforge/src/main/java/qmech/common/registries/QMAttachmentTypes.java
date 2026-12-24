package qmech.common.registries;

import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import qmech.QuantumMechanics;

public final class QMAttachmentTypes {

    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
            QuantumMechanics.MODID);

    /** Kept through death, so the Laboratory Manual is given once. */
    public static final Supplier<AttachmentType<Boolean>> RECEIVED_MANUAL = ATTACHMENT_TYPES.register("received_manual",
            () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL).copyOnDeath().build());

    private QMAttachmentTypes() {
    }
}
