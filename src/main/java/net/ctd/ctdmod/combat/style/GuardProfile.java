package net.ctd.ctdmod.combat.style;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;

/**
 * How a style defends.
 *
 * @param arc    what the guard covers ahead, in degrees
 * @param damage share of the damage that goes through
 * @param window ticks after the guard is raised during which it deflects
 */
public record GuardProfile(float arc, float damage, int window) {
    public static final Codec<GuardProfile> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.floatRange(0, 360).fieldOf("arc").forGetter(GuardProfile::arc),
            Codec.floatRange(0, 1).fieldOf("damage").forGetter(GuardProfile::damage),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("window").forGetter(GuardProfile::window)).apply(in, GuardProfile::new));
}
