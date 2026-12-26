package net.ctd.ctdmod.formation.fusion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.effect.FormationEffect;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;

import java.util.List;

/**
 * An enemy who dies in prison rises again as a warrior of blood, for a while.
 *
 * @param warriors    how many there can be at once
 * @param seconds     how long one fights
 * @param healthShare share of the health of the enemy it has
 * @param damage      of its hits
 */
public record BloodArmyPower(int warriors, int seconds, float healthShare, float damage) implements FusionPower {
    public static final MapCodec<BloodArmyPower> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("warriors").forGetter(BloodArmyPower::warriors),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(BloodArmyPower::seconds),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("health_share").forGetter(BloodArmyPower::healthShare),
            Codec.FLOAT.fieldOf("damage").forGetter(BloodArmyPower::damage)
    ).apply(instance, BloodArmyPower::new));
    public static final int ACT_RISE = 2;

    @Override
    public MapCodec<BloodArmyPower> codec() {
        return CODEC;
    }

    @Override
    public FusionTicker start(Fusion fusion) {
        return new BloodArmy(fusion, this);
    }

    @Override
    public List<Component> describe() {
        return List.of(FusionPower.line("blood_army", seconds),
                FusionPower.line("blood_army.warrior", FormationEffect.percent(healthShare),
                        RuneEffect.number(damage)),
                FusionPower.line("blood_army.most", warriors));
    }
}
