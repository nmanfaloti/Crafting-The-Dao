package net.ctd.ctdmod.formation.effect;

import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/**
 * What a formation does, with its settings. To add one: write a record implementing this interface,
 * register its codec in {@link FormationEffectTypes}, and name it in a formation's JSON
 * ({@code "effect": { "type": "ctdmod:qi_gathering", ... }}).
 * <p>
 * The effect is applied by its own event handler, which finds the running formations with
 * {@link net.ctd.ctdmod.formation.FormationManager}, or by a {@link FormationTicker} if it acts all the time.
 */
public interface FormationEffect {
    Codec<FormationEffect> CODEC = CTDRegistries.FORMATION_EFFECT_TYPES.byNameCodec()
            .dispatch(FormationEffect::codec, codec -> codec);

    /** The codec registered for this kind of effect. */
    MapCodec<? extends FormationEffect> codec();

    /** Called on the server when a formation starts or is loaded: what it then does at each tick. */
    default FormationTicker start(ActiveFormation formation) {
        return FormationTicker.NONE;
    }

    /**
     * Called when a player right-clicks the centre of a running formation, on both sides; only act on the server.
     * Returns whether the effect used the click, which then does not turn the formation off.
     */
    default boolean useCenter(ActiveFormation formation, Player player) {
        return false;
    }

    /**
     * Whether a running formation has all this effect needs. Shown by its circle: a Teleportation without a link stays
     * closed. Also called on the client.
     */
    default boolean isReady(ActiveFormation formation) {
        return true;
    }

    /** The box where it acts, when it is not the zone of the formation. */
    default AABB zoneOf(ActiveFormation formation) {
        return formation.shape().bounds();
    }

    /** Those the runes about enemies and visitors act on, on the server: the enemies of its zone. */
    default List<LivingEntity> targetsOf(ActiveFormation formation) {
        AABB zone = zoneOf(formation);
        return formation.level().getEntitiesOfClass(LivingEntity.class, zone,
                entity -> zone.contains(entity.position()) && FormationFriends.isEnemy(formation, entity));
    }

    /** Adds what a player looking at the centre of a running formation should know. Called on the client. */
    default void addInsight(ActiveFormation formation, InsightTooltip tooltip) {
    }

    /**
     * What it does at a level, one line for each fact, for the guide of the formations. The lines that are the same at
     * each level are only shown once.
     */
    default List<Component> describe(FormationLevel level) {
        return List.of();
    }

    /** A translated line of {@link #describe}. */
    static Component line(String name, Object... args) {
        return Component.translatable("formation_effect.ctdmod." + name, args);
    }

    /** A share as a percentage, for a line. */
    static String percent(float share) {
        return RuneEffect.number(share * 100);
    }

    /** The seconds in some ticks, for a line. */
    static String seconds(int ticks) {
        return RuneEffect.number((float) ticks / SharedConstants.TICKS_PER_SECOND);
    }
}
