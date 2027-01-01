package net.ctd.ctdmod.combat.feat;

import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.TalismanPayload;
import net.ctd.ctdmod.network.ThunderPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A talisman is thrown on an enemy ahead and sticks to them: the next blow of its author that hurts them calls lightning on it, that
 * strikes all those around as well. With no blow, it comes by itself in the end.
 *
 * @param range   how far it is thrown, in blocks
 * @param lasts   ticks it waits
 * @param radius  of the lightning, in blocks
 * @param posture how many times what the blow takes from a posture it takes, and {@code force} how many times its damage it does
 */
public record TalismanFeat(int at, float range, int lasts, float radius, float posture, float force) implements Feat {
    public static final String KEY = "talisman";
    static final MapCodec<TalismanFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(TalismanFeat::at),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("range").forGetter(TalismanFeat::range),
            ExtraCodecs.POSITIVE_INT.fieldOf("lasts").forGetter(TalismanFeat::lasts),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(TalismanFeat::radius),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("posture", 1f).forGetter(TalismanFeat::posture),
            ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("force", 1f).forGetter(TalismanFeat::force)).apply(in, TalismanFeat::new));
    private static final double SEEN = 64;
    /** How far aside of where they look someone can be meant, as a cosine. */
    private static final double AHEAD = 0.7;
    /** Ticks from the blow to the lightning: the game spares whoever was hurt in the same instant. */
    private static final int LATE = 3;

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        LivingEntity target = meant(fighter);
        if (target == null) {
            return;
        }
        LivingEntity body = fighter.body();
        StrikeAction thunder = blow.flying(posture, force);
        tell(body, target, lasts);
        int[] left = {lasts};
        int stuck = target.tickCount;
        Ongoing.start(body, () -> {
            if (!target.isAlive() || target.level() != body.level()) {
                tell(body, target, 0);
                return false;
            }
            if (left[0] > LATE && target.getLastHurtByMob() == body && target.getLastHurtByMobTimestamp() > stuck) {
                left[0] = LATE;
            }
            if (--left[0] > 0) {
                return true;
            }
            tell(body, target, 0);
            ThunderFeat.call(fighter, thunder, List.of(new ThunderPayload.Strike(Aim.floor(target, target.position().add(0, 0.5, 0)), radius, 0)));
            return false;
        });
    }

    @Nullable
    private LivingEntity meant(Fighter fighter) {
        LivingEntity aimed = Aim.target(fighter, range);
        if (aimed != null) {
            return aimed;
        }
        Vec3 ahead = fighter.ahead();
        return Blows.enemies(fighter, range).stream()
                .filter(one -> one.position().subtract(fighter.body().position()).multiply(1, 0, 1).normalize().dot(ahead) > AHEAD)
                .min(Comparator.comparingDouble(fighter.body()::distanceToSqr)).orElse(null);
    }

    private static void tell(LivingEntity body, LivingEntity target, int left) {
        CTDNetworking.sendNear((ServerLevel) body.level(), target.position(), SEEN, new TalismanPayload(body.getId(), target.getId(), left));
    }
}
