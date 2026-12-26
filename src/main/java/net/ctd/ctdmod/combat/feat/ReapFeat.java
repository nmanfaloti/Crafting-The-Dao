package net.ctd.ctdmod.combat.feat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.Tags;

/**
 * Finishes those that the same blow has just hurt and left almost dead. Bosses are spared.
 *
 * @param around how far from the feet, in blocks
 * @param under  the health they must have left at most, as a share of all of it
 */
public record ReapFeat(int at, float around, float under) implements Feat {
    public static final String KEY = "reap";
    public static final MapCodec<ReapFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(ReapFeat::at),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("around").forGetter(ReapFeat::around),
            Codec.floatRange(0, 1).fieldOf("under").forGetter(ReapFeat::under)).apply(in, ReapFeat::new));
    /** Times all their health: no armour is worth that much. */
    private static final float ENOUGH = 100;

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        LivingEntity body = fighter.body();
        for (LivingEntity target : Blows.near(fighter, body.position(), around)) {
            if (target.hurtTime > 0 && target.getLastHurtByMob() == body && target.getHealth() <= target.getMaxHealth() * under && !target.getType().is(Tags.EntityTypes.BOSSES)) {
                DamageSource source = body instanceof Player player ? body.damageSources().playerAttack(player) : body.damageSources().mobAttack(body);
                target.invulnerableTime = 0;
                target.hurt(source, target.getMaxHealth() * ENOUGH);
            }
        }
    }
}
