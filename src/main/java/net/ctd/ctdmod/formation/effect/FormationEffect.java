package net.ctd.ctdmod.formation.effect;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.CenterAction;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.Zone;
import net.ctd.ctdmod.formation.rune.effect.RuneEffect;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.minecraft.SharedConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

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
     * Called when a player right-clicks the centre of a running formation, on both sides; only act on the server. Also
     * called while the formation is off if the player holds a Void Stone: it then has no shape and no runes.
     * Returns whether the effect used the click, which then does not open the screen of the formation.
     */
    default boolean useCenter(ActiveFormation formation, Player player) {
        return false;
    }

    /**
     * Whether the screen of a running formation opens while sneaking with an empty hand, because the effect uses the
     * other clicks. Taking back the crystals is then only done from the screen. Also called on the client.
     */
    default boolean opensScreenWhileSneaking(ActiveFormation formation) {
        return false;
    }

    /** What the owner can ask a running formation now, from its screen. Also called on the client. */
    default Optional<CenterAction> centerAction(ActiveFormation formation) {
        return Optional.empty();
    }

    /** Does the {@link #centerAction}, which there is, for the owner. */
    default void act(ActiveFormation formation, ServerPlayer owner) {
    }

    /** What the owner can choose for a running formation, as it is now. Also called on the client. */
    default Optional<CenterAction> setting(ActiveFormation formation) {
        return Optional.empty();
    }

    /** Takes the next choice of the {@link #setting}, which there is. */
    default void changeSetting(ActiveFormation formation) {
    }

    /** The order the owner gave to what guards a running formation. Also called on the client. */
    default Optional<CenterAction> order(ActiveFormation formation) {
        return Optional.empty();
    }

    /**
     * Gives the order after the {@link #order}, which there is. The owner may be anywhere: the order can depend on it.
     * Returns why it is not the one they expect, if so.
     */
    default Optional<Component> changeOrder(ActiveFormation formation, ServerPlayer owner) {
        return Optional.empty();
    }

    /**
     * Whether a running formation has all this effect needs. Shown by its circle: a Teleportation without a link stays
     * closed. Also called on the client.
     */
    default boolean isReady(ActiveFormation formation) {
        return true;
    }

    /** Where it acts, when it is not the zone of the formation. */
    default Zone zoneOf(ActiveFormation formation) {
        return formation.shape();
    }

    /** Whether a skill cannot make someone cross the edge of the zone, one way or the other. On the server. */
    default boolean bars(ActiveFormation formation, LivingEntity entity) {
        return false;
    }

    /** Those the runes about enemies and visitors act on, on the server: the enemies of its zone. */
    default List<LivingEntity> targetsOf(ActiveFormation formation) {
        return FormationFriends.livingIn(formation, zoneOf(formation),
                entity -> FormationFriends.isEnemy(formation, entity));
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
