package net.ctd.ctdmod.formation.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.world.entity.player.Player;

/**
 * What a formation does, with its settings. To add one: write a record implementing this interface,
 * register its codec in {@link FormationEffectTypes}, and name it in a formation's JSON
 * ({@code "effect": { "type": "ctdmod:qi_gathering", ... }}).
 * <p>
 * The effect is applied by its own event handler, which finds the running formations with
 * {@link net.ctd.ctdmod.formation.FormationManager}.
 */
public interface FormationEffect {
    Codec<FormationEffect> CODEC = CTDRegistries.FORMATION_EFFECT_TYPES.byNameCodec()
            .dispatch(FormationEffect::codec, codec -> codec);

    /** The codec registered for this kind of effect. */
    MapCodec<? extends FormationEffect> codec();

    /**
     * Called when a player right-clicks the centre of a running formation, on both sides; only act on the server.
     * Returns whether the effect used the click, which then does not turn the formation off.
     */
    default boolean useCenter(ActiveFormation formation, Player player) {
        return false;
    }
}
