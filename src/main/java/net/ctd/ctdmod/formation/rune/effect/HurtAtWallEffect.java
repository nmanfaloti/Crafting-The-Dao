package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;

/**
 * Hurts the prisoners who touch a wall of their prison.
 *
 * @param damage  given each time
 * @param seconds between two times for the same prisoner
 */
public record HurtAtWallEffect(float damage, int seconds) implements RuneEffect {
    private static final int TICKS_PER_SECOND = 20;
    public static final MapCodec<HurtAtWallEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(HurtAtWallEffect::damage),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(HurtAtWallEffect::seconds)
    ).apply(instance, HurtAtWallEffect::new));

    @Override
    public MapCodec<HurtAtWallEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hurt_at_wall", RuneEffect.number(damage * strength), seconds);
    }

    /** Called at each tick for a prisoner who touches a wall. */
    public void onTouch(ActiveFormation formation, LivingEntity prisoner, float strength) {
        if (Cooldowns.start(formation, prisoner, "wall", seconds * TICKS_PER_SECOND)) {
            prisoner.hurt(prisoner.damageSources().source(FormationStrike.PRESSURE),
                    FormationStrike.runeDamageOf(formation, damage * strength));
        }
    }
}
