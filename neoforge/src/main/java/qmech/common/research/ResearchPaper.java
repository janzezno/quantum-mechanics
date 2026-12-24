package qmech.common.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/** @param author the writer's name, empty for papers no player wrote (from the creative tab) */
public record ResearchPaper(ResourceLocation research, Optional<String> author) {

    public static final Codec<ResearchPaper> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("research").forGetter(ResearchPaper::research),
            Codec.STRING.optionalFieldOf("author").forGetter(ResearchPaper::author)
    ).apply(instance, ResearchPaper::new));

    public static final StreamCodec<ByteBuf, ResearchPaper> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, ResearchPaper::research,
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs::optional), ResearchPaper::author,
            ResearchPaper::new);
}
