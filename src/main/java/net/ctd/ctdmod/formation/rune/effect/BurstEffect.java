package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.ctd.ctdmod.formation.rune.RuneValues;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * Hurts the enemies around a player the formation saves.
 *
 * @param blocks how far from the player
 */
public record BurstEffect(float damage, float blocks) implements RebirthEffect {
    public static final MapCodec<BurstEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(BurstEffect::damage),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks").forGetter(BurstEffect::blocks)
    ).apply(instance, BurstEffect::new));

    @Override
    public MapCodec<BurstEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("burst", RuneEffect.number(damage * strength), RuneEffect.number(blocks));
    }

    @Override
    public void onRebirth(ActiveFormation formation, ServerPlayer player, float power) {
        for (LivingEntity enemy : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(blocks), entity -> entity.closerThan(player, blocks)
                        && FormationFriends.isEnemy(formation, entity))) {
            enemy.hurt(enemy.damageSources().source(FormationStrike.FIRE),
                    formation.protectedValue(RuneValues.LINKED_DAMAGE, 1) * damage * power);
        }
    }
}
