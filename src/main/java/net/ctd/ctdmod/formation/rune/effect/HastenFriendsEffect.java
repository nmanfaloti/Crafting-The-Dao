package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;

/**
 * The friends in the zone walk faster.
 *
 * @param share of their speed added to it
 */
public record HastenFriendsEffect(float share) implements RuneEffect {
    /** A little more than the time between two ticks of a rune. */
    private static final int DURATION = 25;

    public static final MapCodec<HastenFriendsEffect> CODEC = Codec.floatRange(0, 1).fieldOf("share")
            .xmap(HastenFriendsEffect::new, HastenFriendsEffect::share);

    @Override
    public MapCodec<HastenFriendsEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("hasten_friends", RuneEffect.number(share * strength * 100));
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        AABB zone = formation.formation().effect().zoneOf(formation);
        for (LivingEntity friend : level.getEntitiesOfClass(LivingEntity.class, zone,
                entity -> zone.contains(entity.position()) && FormationFriends.isFriend(formation, entity))) {
            CTDMobEffects.give(friend, CTDMobEffects.HASTENED, share * strength * formation.efficiency(), DURATION);
        }
    }
}
