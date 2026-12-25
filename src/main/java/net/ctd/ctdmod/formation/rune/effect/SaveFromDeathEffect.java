package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * A friendly player who should die in the zone comes back to life, but not again before some time.
 *
 * @param health  share of their health they get back
 * @param minutes before the same player can be saved again, even by another formation
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public record SaveFromDeathEffect(float health, int minutes) implements RuneEffect {
    public static final MapCodec<SaveFromDeathEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0, 1).fieldOf("health").forGetter(SaveFromDeathEffect::health),
            ExtraCodecs.POSITIVE_INT.fieldOf("minutes").forGetter(SaveFromDeathEffect::minutes)
    ).apply(instance, SaveFromDeathEffect::new));

    @Override
    public MapCodec<SaveFromDeathEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("save_from_death", RuneEffect.number(health * 100), minutes);
    }

    /** After those who save someone in another way, like the Phoenix Nirvana. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer dying && !isTired(dying)
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            FormationManager.strongestAt(dying.level(), dying.position(), formation -> healthFrom(formation, dying))
                    .ifPresent(formation -> {
                        event.setCanceled(true);
                        save(formation, dying);
                    });
        }
    }

    private static double healthFrom(ActiveFormation formation, ServerPlayer dying) {
        double health = formation.runes().total(SaveFromDeathEffect.class, SaveFromDeathEffect::health);
        return health > 0 && FormationFriends.isFriend(formation, dying) ? health * formation.efficiency() : 0;
    }

    private static boolean isTired(ServerPlayer player) {
        return player.getExistingData(CTDAttachments.SAVED_FROM_DEATH).filter(until -> now(player) < until).isPresent();
    }

    /** The same clock in every dimension. */
    private static long now(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }

    private static void save(ActiveFormation formation, ServerPlayer saved) {
        saved.setHealth(Math.max(1, saved.getMaxHealth() * (float) healthFrom(formation, saved)));
        saved.clearFire();
        formation.runes().effects(SaveFromDeathEffect.class).findFirst().ifPresent(applied ->
                saved.setData(CTDAttachments.SAVED_FROM_DEATH, now(saved)
                        + (long) applied.effect().minutes() * SharedConstants.TICKS_PER_MINUTE));
        FormationRunner.tell(saved, Component.translatable("message.ctdmod.formation.saved_from_death"));
        CombinationLight.show(formation, saved, 40);
        saved.level().playSound(null, saved.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8f, 0.7f);
        formation.onUsed();
    }
}
