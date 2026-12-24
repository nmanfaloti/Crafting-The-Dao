package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.FormationStun;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/** When someone is saved, the enemies near them cannot move for a moment. */
public record StunAroundEffect(float seconds, float range) implements RebirthEffect {
    public static final MapCodec<StunAroundEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(StunAroundEffect::seconds),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(StunAroundEffect::range)
    ).apply(instance, StunAroundEffect::new));

    @Override
    public MapCodec<StunAroundEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("stun_around", RuneEffect.number(seconds * strength), RuneEffect.number(range));
    }

    @Override
    public void onRebirth(ActiveFormation formation, LivingEntity saved, float power) {
        FormationFriends.enemiesAround(formation, saved, range).forEach(enemy ->
                FormationStun.hold(enemy, seconds * power));
    }
}
