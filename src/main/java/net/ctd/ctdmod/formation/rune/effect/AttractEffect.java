package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.effect.FormationPush;
import net.ctd.ctdmod.formation.effect.GravityFieldEffect;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/** Draws the enemies of the zone to its centre. */
public record AttractEffect(float blocks, int seconds) implements RuneEffect {
    private static final int TICKS_PER_SECOND = 20;

    public static final MapCodec<AttractEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks").forGetter(AttractEffect::blocks),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(AttractEffect::seconds)
    ).apply(instance, AttractEffect::new));

    @Override
    public MapCodec<AttractEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("attract", RuneEffect.number(blocks * strength), seconds);
    }

    /** All formations do it at the same moments, and an enemy only goes to one of them. */
    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        if (level.getGameTime() / TICKS_PER_SECOND % seconds != 0) {
            return;
        }
        for (LivingEntity enemy : FormationFriends.enemiesIn(formation)) {
            if (FormationManager.isStrongestAt(formation, enemy.position(), other -> powerOn(other, enemy))) {
                FormationPush.towards(enemy, formation.shape().core().getCenter(), blocks * strength
                        * formation.efficiency() * GravityFieldEffect.weaknessOf(enemy));
            }
        }
    }

    private static double powerOn(ActiveFormation formation, LivingEntity enemy) {
        double power = formation.runes().effects(AttractEffect.class)
                .mapToDouble(applied -> applied.effect().blocks() * applied.strength()).sum();
        return power > 0 && FormationFriends.isEnemy(formation, enemy) ? power * formation.efficiency() : 0;
    }
}
