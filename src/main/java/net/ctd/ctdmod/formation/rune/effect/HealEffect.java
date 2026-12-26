package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationHealing;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.meditation.MeditationGainEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;

/**
 * Heals the players of the zone. Overlapping zones do not add up: the strongest one counts.
 *
 * @param health     points given each time
 * @param seconds    between two times
 * @param meditating whether it is only for players meditating, at each of their Qi gains
 * @param friends    whether it is only for the friends of the formation
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public record HealEffect(float health, int seconds, boolean meditating, boolean friends) implements RuneEffect {
    private static final int TICKS_PER_SECOND = 20;

    public static final MapCodec<HealEffect> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("health").forGetter(HealEffect::health),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(HealEffect::seconds),
            Codec.BOOL.optionalFieldOf("meditating", false).forGetter(HealEffect::meditating),
            Codec.BOOL.optionalFieldOf("friends", false).forGetter(HealEffect::friends)
    ).apply(instance, HealEffect::new));

    @Override
    public MapCodec<HealEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line(meditating ? "heal_meditating" : friends ? "heal_friends" : "heal",
                RuneEffect.number(health * strength), seconds);
    }

    /** All formations heal at the same moments, so that a player is healed by only one of them. */
    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        if (meditating || level.getGameTime() / TICKS_PER_SECOND % seconds != 0) {
            return;
        }
        for (Player player : level.players()) {
            if (formation.shape().contains(player.position()) && player.isAlive()
                    && (!friends || FormationFriends.isFriend(formation, player))
                    && FormationManager.isStrongestAt(formation, player.position(), one -> perSecond(one, false))) {
                FormationHealing.heal(player, health * strength * formation.efficiency());
            }
        }
    }

    @SubscribeEvent
    public static void onMeditationQiGain(MeditationGainEvent event) {
        Player player = event.getPlayer();
        FormationManager.strongestAt(player.level(), player.position(), formation -> perSecond(formation, true))
                .ifPresent(formation -> FormationHealing.heal(player, perSecond(formation, true)
                        * CultivationSettings.MEDITATION_INTERVAL_TICKS / TICKS_PER_SECOND));
    }

    private static float perSecond(ActiveFormation formation, boolean meditating) {
        return formation.efficiency() * (float) formation.runes().effects(HealEffect.class)
                .filter(applied -> applied.effect().meditating() == meditating)
                .mapToDouble(applied -> applied.effect().health() * applied.strength() / applied.effect().seconds())
                .sum();
    }
}
