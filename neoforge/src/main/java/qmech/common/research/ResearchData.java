package qmech.common.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * A recorded experiment result and who recorded it. It counts only toward the recorder's research (a Research Station
 * takes it only from its owner); teams share research through Research Papers instead.
 *
 * @param recorderName the recorder's name when they recorded it, for the tooltip
 */
public record ResearchData(ExperimentResult result, UUID recorder, String recorderName) {

    public static final Codec<ResearchData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ExperimentResult.CODEC.fieldOf("result").forGetter(ResearchData::result),
            UUIDUtil.CODEC.fieldOf("recorder").forGetter(ResearchData::recorder),
            Codec.STRING.fieldOf("recorder_name").forGetter(ResearchData::recorderName)
    ).apply(instance, ResearchData::new));

    // A result is a handful of numbers; going through NBT keeps one codec for both disk and network.
    public static final StreamCodec<ByteBuf, ResearchData> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);
}
