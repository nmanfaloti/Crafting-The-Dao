package net.ctd.ctdmod.alchemy;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.core.definition.CTDRegistries;

/**
 * What a cauldron suffers when a refining explodes, named in {@link CauldronTier} JSON as
 * {@code "on_explosion": "ctdmod:wear"}. New reactions are registered in {@link ExplosionReactions}
 * (or by an addon) in the {@link CTDRegistries#EXPLOSION_REACTIONS} registry.
 */
@FunctionalInterface
public interface ExplosionReaction {
    Codec<ExplosionReaction> CODEC = CTDRegistries.EXPLOSION_REACTIONS.byNameCodec();

    /** Server side, right after the explosion. */
    void react(AlchemyCauldronEntity cauldron);
}
