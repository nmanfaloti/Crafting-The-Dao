package net.ctd.ctdmod.combat.boon;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;

/** @param ticks how long nobody sees them */
public record SmokedProfile(int ticks) implements BoonProfile {
    static final MapCodec<SmokedProfile> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(SmokedProfile::ticks)).apply(in, SmokedProfile::new));

    @Override
    public String kind() {
        return Smoked.KEY;
    }

    @Override
    public Boon begin() {
        return new Smoked(ticks);
    }
}
