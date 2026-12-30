package net.ctd.ctdmod.herb;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/** How far a spirit herb has grown. */
public enum HerbStage {
    SPROUT(0, 0),
    YOUNG(100, 0),
    MATURE(500, 2),
    ANCESTRAL(1000, 4);

    public static final Codec<HerbStage> CODEC = Codec.stringResolver(HerbStage::path,
            path -> Arrays.stream(values()).filter(stage -> stage.path().equals(path)).findFirst().orElse(null));
    public static final StreamCodec<ByteBuf, HerbStage> STREAM_CODEC =
            ByteBufCodecs.idMapper(i -> values()[Math.floorMod(i, values().length)], HerbStage::ordinal);

    private final int years;
    private final int aura;

    HerbStage(int years, int aura) {
        this.years = years;
        this.aura = aura;
    }

    /** Age it starts at. */
    public int years() {
        return years;
    }

    /** Strength of the aura of a picked herb, as the level of an {@link net.ctd.ctdmod.items.ItemGrade}, or 0 for none. */
    public int aura() {
        return aura;
    }

    public static HerbStage of(int years) {
        return years >= ANCESTRAL.years ? ANCESTRAL : years >= MATURE.years ? MATURE : years >= YOUNG.years ? YOUNG : SPROUT;
    }

    private String path() {
        return name().toLowerCase(Locale.ROOT);
    }

    public Component displayName() {
        return Component.translatable("herb.ctdmod.stage." + path());
    }
}
