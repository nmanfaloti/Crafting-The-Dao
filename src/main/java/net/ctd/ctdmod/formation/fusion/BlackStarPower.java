package net.ctd.ctdmod.formation.fusion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

import java.util.List;

/**
 * A black star opens between the two centres. It pulls the enemies, what they shot and the items on the ground, then
 * bursts. Times are in seconds, distances in blocks.
 *
 * @param every     between two stars
 * @param pull      how long it pulls
 * @param damage    of the burst
 * @param perEnemy  more damage for each enemy it pulled
 * @param height    over the ground
 * @param burst     how far from it the burst hurts
 * @param pullSpeed in blocks per tick
 */
public record BlackStarPower(int every, int pull, float damage, float perEnemy, float height, float burst,
        float pullSpeed) implements FusionPower {
    public static final MapCodec<BlackStarPower> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("every").forGetter(BlackStarPower::every),
            ExtraCodecs.POSITIVE_INT.fieldOf("pull").forGetter(BlackStarPower::pull),
            Codec.FLOAT.fieldOf("damage").forGetter(BlackStarPower::damage),
            Codec.FLOAT.fieldOf("per_enemy").forGetter(BlackStarPower::perEnemy),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("height").forGetter(BlackStarPower::height),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("burst").forGetter(BlackStarPower::burst),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("pull_speed").forGetter(BlackStarPower::pullSpeed)
    ).apply(instance, BlackStarPower::new));

    @Override
    public MapCodec<BlackStarPower> codec() {
        return CODEC;
    }

    @Override
    public FusionTicker start(Fusion fusion) {
        return new BlackStar(fusion, this);
    }

    @Override
    public List<Component> describe() {
        return List.of(FusionPower.line("black_star", every, pull),
                FusionPower.line("black_star.burst", RuneEffect.number(damage), RuneEffect.number(perEnemy)),
                FusionPower.line("black_star.boss"));
    }
}
