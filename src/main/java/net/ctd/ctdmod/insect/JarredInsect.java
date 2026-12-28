package net.ctd.ctdmod.insect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.herb.HerbStage;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/**
 * An insect in its jar. One meal gives one dose of venom, once digested; what it ate also makes it grow.
 *
 * @param meals all it ate, see {@link InsectSettings}
 * @param ready time of the world when its venom is ready, or {@link #HUNGRY}
 */
public record JarredInsect(InsectKind kind, int meals, long ready) {
    private static final long HUNGRY = -1;

    public static final Codec<JarredInsect> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            InsectKind.CODEC.fieldOf("kind").forGetter(JarredInsect::kind),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("meals", 0).forGetter(JarredInsect::meals),
            Codec.LONG.optionalFieldOf("ready", HUNGRY).forGetter(JarredInsect::ready)
    ).apply(instance, JarredInsect::new));

    public static final StreamCodec<ByteBuf, JarredInsect> STREAM_CODEC = StreamCodec.composite(
            InsectKind.STREAM_CODEC, JarredInsect::kind,
            ByteBufCodecs.VAR_INT, JarredInsect::meals,
            ByteBufCodecs.VAR_LONG, JarredInsect::ready,
            JarredInsect::new);

    /** One just caught. */
    public static JarredInsect caught(InsectKind kind, HerbStage stage) {
        return new JarredInsect(kind, stage == HerbStage.ANCESTRAL ? InsectSettings.ANCESTRAL_MEALS : stage == HerbStage.MATURE ? InsectSettings.MATURE_MEALS : 0, HUNGRY);
    }

    /** Never a sprout. */
    public HerbStage stage() {
        return meals >= InsectSettings.ANCESTRAL_MEALS ? HerbStage.ANCESTRAL : meals >= InsectSettings.MATURE_MEALS ? HerbStage.MATURE : HerbStage.YOUNG;
    }

    public boolean isHungry() {
        return ready == HUNGRY;
    }

    public boolean isReady(long now) {
        return !isHungry() && now >= ready;
    }

    public JarredInsect fed(int meal, long now) {
        return new JarredInsect(kind, Math.min(InsectSettings.ANCESTRAL_MEALS, meals + meal), now + InsectSettings.DIGESTION);
    }

    public JarredInsect milked() {
        return new JarredInsect(kind, meals, HUNGRY);
    }

    public Venom venom() {
        return new Venom(kind, stage());
    }
}
