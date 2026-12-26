package net.ctd.ctdmod.formation.fusion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

import java.util.List;

/**
 * The puppets become one giant while an enemy player or a boss is there. Times are in seconds, distances in blocks.
 *
 * @param size       height of the giant
 * @param damage     when it strikes the ground
 * @param reach      around the place it strikes
 * @param rayDamage  of the ray of its eye, for those too far from its arms
 * @param rayEvery   between two rays
 * @param rayRange   how far its eye sees
 * @param calm       how long without such an enemy before the puppets separate
 */
public record ColossusPower(float size, float damage, float reach, float rayDamage, int rayEvery, float rayRange,
        int calm) implements FusionPower {
    public static final MapCodec<ColossusPower> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("size").forGetter(ColossusPower::size),
            Codec.FLOAT.fieldOf("damage").forGetter(ColossusPower::damage),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("reach").forGetter(ColossusPower::reach),
            Codec.FLOAT.fieldOf("ray_damage").forGetter(ColossusPower::rayDamage),
            ExtraCodecs.POSITIVE_INT.fieldOf("ray_every").forGetter(ColossusPower::rayEvery),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("ray_range").forGetter(ColossusPower::rayRange),
            ExtraCodecs.POSITIVE_INT.fieldOf("calm").forGetter(ColossusPower::calm)
    ).apply(instance, ColossusPower::new));
    // What it shows
    public static final int ACT_SHOCK = 2;
    /** From where the next ray starts. */
    public static final int ACT_AIM = 3;
    public static final int ACT_RAY = 4;

    @Override
    public MapCodec<ColossusPower> codec() {
        return CODEC;
    }

    @Override
    public FusionTicker start(Fusion fusion) {
        return new Colossus(fusion, this);
    }

    @Override
    public List<Component> describe() {
        return List.of(FusionPower.line("colossus", RuneEffect.number(size)),
                FusionPower.line("colossus.strike", RuneEffect.number(damage), RuneEffect.number(reach)),
                FusionPower.line("colossus.ray", rayEvery, RuneEffect.number(rayDamage)),
                FusionPower.line("colossus.end"));
    }
}
