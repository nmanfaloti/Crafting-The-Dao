package net.ctd.ctdmod.combat.boon;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.minecraft.util.ExtraCodecs;

/** @param ticks how long they wait for a blow @param finale what gives it back @param lesser what leaves if none came, weaker */
public record ReplyProfile(int ticks, TechniqueProfile finale, Optional<TechniqueProfile> lesser) implements BoonProfile {
    static final MapCodec<ReplyProfile> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(ReplyProfile::ticks),
            Codec.lazyInitialized(() -> TechniqueProfile.CODEC).fieldOf("finale").forGetter(ReplyProfile::finale),
            Codec.lazyInitialized(() -> TechniqueProfile.CODEC).optionalFieldOf("lesser").forGetter(ReplyProfile::lesser)).apply(in, ReplyProfile::new));

    @Override
    public String kind() {
        return Reply.KEY;
    }

    @Override
    public Boon begin() {
        return new Reply(this);
    }

    @Override
    public boolean needsBlow() {
        return true;
    }
}
