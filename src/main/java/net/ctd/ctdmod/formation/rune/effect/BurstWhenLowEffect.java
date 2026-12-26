package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.effect.FormationStrike;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

/**
 * When a hit leaves a friendly player with little health, fire bursts around them.
 *
 * @param threshold share of their health under which it happens
 * @param burning   how long the enemies burn, in seconds
 * @param blocks    how far from the player
 * @param cooldown  seconds before it can happen again to the same player
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public record BurstWhenLowEffect(float threshold, float damage, float burning, float blocks, int cooldown)
        implements RuneEffect {
    public static final MapCodec<BurstWhenLowEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0, 1).fieldOf("threshold").forGetter(BurstWhenLowEffect::threshold),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("damage").forGetter(BurstWhenLowEffect::damage),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("burning").forGetter(BurstWhenLowEffect::burning),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks").forGetter(BurstWhenLowEffect::blocks),
            ExtraCodecs.POSITIVE_INT.fieldOf("cooldown").forGetter(BurstWhenLowEffect::cooldown)
    ).apply(instance, BurstWhenLowEffect::new));

    @Override
    public MapCodec<BurstWhenLowEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("burst_when_low", RuneEffect.number(threshold * 100),
                RuneEffect.number(damage * strength), RuneEffect.number(burning), RuneEffect.number(blocks), cooldown);
    }

    @SubscribeEvent
    public static void onDamage(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer friend && friend.isAlive()) {
            FormationManager.strongestAt(friend.level(), friend.position(), formation -> powerFor(formation, friend))
                    .ifPresent(formation -> formation.runes().effects(BurstWhenLowEffect.class).findFirst()
                            .ifPresent(applied -> applied.effect().onHurt(formation, friend, event.getNewDamage(),
                                    applied.strength())));
        }
    }

    private static double powerFor(ActiveFormation formation, ServerPlayer friend) {
        double power = formation.runes().total(BurstWhenLowEffect.class, BurstWhenLowEffect::damage);
        return power > 0 && FormationFriends.isFriend(formation, friend) ? power * formation.efficiency() : 0;
    }

    private void onHurt(ActiveFormation formation, ServerPlayer friend, float lost, float strength) {
        float limit = friend.getMaxHealth() * threshold;
        if (friend.getHealth() >= limit || friend.getHealth() + lost < limit
                || !Cooldowns.start(friend, "burst_when_low", CTDMobEffects.ticks(cooldown))) {
            return;
        }
        CombinationLight.show(formation, friend, 24);
        friend.level().playSound(null, friend.blockPosition(), SoundEvents.FIRECHARGE_USE,
                SoundSource.PLAYERS, 1, 0.8f);
        for (LivingEntity enemy : FormationFriends.enemiesInAround(formation, friend, blocks)) {
            CombinationLight.trace(formation, friend, enemy);
            enemy.igniteForSeconds(burning);
            enemy.hurt(enemy.damageSources().source(FormationStrike.FIRE),
                    FormationStrike.runeDamageOf(formation, damage * strength));
        }
    }
}
