package net.ctd.ctdmod.formation.fusion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

import java.util.List;

/**
 * A wall of swords turns around the zones while an enemy is inside, and lets none out. A giant sword that is knocked
 * down opens it on its side. Distances are in blocks.
 *
 * @param damage  to who goes through it
 * @param height  one can fly over it
 * @param opening from the middle of a hole to its ends
 * @param passage the same where the zones meet, for all to go from one to the other
 */
public record SwordStormPower(float damage, float height, float opening, float passage) implements FusionPower {
    public static final MapCodec<SwordStormPower> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.FLOAT.fieldOf("damage").forGetter(SwordStormPower::damage),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("height").forGetter(SwordStormPower::height),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("opening").forGetter(SwordStormPower::opening),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("passage").forGetter(SwordStormPower::passage)
    ).apply(instance, SwordStormPower::new));

    @Override
    public MapCodec<SwordStormPower> codec() {
        return CODEC;
    }

    @Override
    public FusionTicker start(Fusion fusion) {
        return new SwordStorm(fusion, this);
    }

    @Override
    public List<Component> describe() {
        return List.of(FusionPower.line("sword_storm"),
                FusionPower.line("sword_storm.damage", RuneEffect.number(damage)),
                FusionPower.line("sword_storm.opening"),
                FusionPower.line("sword_storm.boss"));
    }
}
