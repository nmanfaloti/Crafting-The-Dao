package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.MonsterAttention;
import net.ctd.ctdmod.formation.effect.GravityFieldEffect;
import net.ctd.ctdmod.network.MistPayload;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The enemies of a formation do not see farther than this. The strength of the rune makes it shorter.
 *
 * @param blocks how far they see
 */
public record ShortSightEffect(float blocks) implements RuneEffect {
    /** A little more than the time between two ticks of a rune. */
    private static final int DURATION = 25;
    public static final MapCodec<ShortSightEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("blocks")
            .xmap(ShortSightEffect::new, ShortSightEffect::blocks);

    @Override
    public MapCodec<ShortSightEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("short_sight", RuneEffect.number(blocks / strength));
    }

    @Override
    public void tick(ActiveFormation formation, ServerLevel level, float strength) {
        float sight = blocks / (strength * formation.efficiency());
        for (LivingEntity enemy : formation.formation().effect().targetsOf(formation)) {
            if (enemy instanceof ServerPlayer player) {
                PacketDistributor.sendToPlayer(player, new MistPayload(formation.shape().core(), sight, DURATION));
            } else if (enemy instanceof Mob monster && !GravityFieldEffect.isBoss(monster)) {
                monster.getData(CTDAttachments.SIGHT_LIMITS)
                        .set(formation.shape().core(), sight, level.getGameTime() + DURATION);
                MonsterAttention.loseSightBeyond(monster, sight);
            }
        }
    }
}
