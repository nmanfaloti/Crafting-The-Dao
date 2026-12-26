package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.effect.RuneInvisibility;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ExtraCodecs;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * A friendly player of the zone can avoid a blow, and then vanishes for a moment. Overlapping zones do not add up.
 *
 * @param chance  of avoiding each blow
 * @param seconds the player stays invisible
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public record DodgeEffect(float chance, float seconds) implements RuneEffect {
    public static final MapCodec<DodgeEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.floatRange(0, 1).fieldOf("chance").forGetter(DodgeEffect::chance),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds").forGetter(DodgeEffect::seconds)
    ).apply(instance, DodgeEffect::new));

    @Override
    public MapCodec<DodgeEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("dodge", RuneEffect.number(chance * strength * 100), RuneEffect.number(seconds));
    }

    /** A blow is given by someone. One that comes too soon after another would do nothing: it does not count. */
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer friend) || event.getSource().getEntity() == null
                || event.getSource().getEntity() == friend || friend.invulnerableTime > friend.invulnerableDuration / 2
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        FormationManager.strongestAt(friend.level(), friend.position(), formation -> chanceIn(formation, friend))
                .filter(formation -> friend.getRandom().nextFloat() < chanceIn(formation, friend))
                .ifPresent(formation -> {
                    event.setCanceled(true);
                    CombinationLight.show(formation, friend, 12);
                    friend.level().playSound(null, friend.blockPosition(), SoundEvents.PLAYER_ATTACK_NODAMAGE,
                            SoundSource.PLAYERS, 1, 1.4f);
                    formation.runes().effects(DodgeEffect.class).findFirst().ifPresent(applied ->
                            RuneInvisibility.hide(friend, CTDMobEffects.ticks(applied.effect().seconds())));
                });
    }

    private static double chanceIn(ActiveFormation formation, ServerPlayer friend) {
        double chance = formation.runes().total(DodgeEffect.class, DodgeEffect::chance);
        return chance > 0 && FormationFriends.isFriend(formation, friend) ? chance * formation.efficiency() : 0;
    }
}
