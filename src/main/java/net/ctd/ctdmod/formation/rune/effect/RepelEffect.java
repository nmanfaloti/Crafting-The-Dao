package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Pushes the enemies the formation hits away from its centre.
 *
 * @param blocks how far they go on flat ground
 */
public record RepelEffect(float blocks) implements StrikeEffect {
    /** Speed that makes an entity standing on the ground go one block further, in blocks per tick. */
    private static final double SPEED_PER_BLOCK = 0.2;

    public static final MapCodec<RepelEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks")
            .xmap(RepelEffect::new, RepelEffect::blocks);

    @Override
    public MapCodec<RepelEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("repel", RuneEffect.number(blocks * strength));
    }

    @Override
    public void onStrike(ActiveFormation formation, LivingEntity target, float dealt, float power) {
        Vec3 inward = formation.shape().core().getCenter().subtract(target.position());
        target.knockback(blocks * power * SPEED_PER_BLOCK, inward.x, inward.z);
        target.hurtMarked = true; // Sends its new speed, also to the player who is pushed
    }
}
