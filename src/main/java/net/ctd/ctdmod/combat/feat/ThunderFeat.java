package net.ctd.ctdmod.combat.feat;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.ThunderPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Lightning falls around who strikes, at places told from where they stand and look as it is called. Someone is touched once, by the first bolt that
 * reaches them. A wall stops it from being called behind it.
 *
 * @param posture how many times what the blow takes from a posture a bolt takes, and {@code force} how many times its damage it does
 */
public record ThunderFeat(int at, List<Bolt> bolts, float posture, float force) implements Feat {
    public static final String KEY = "thunder";
    /** How far over the ground it still touches, in blocks. */
    private static final double HIGH = 3;
    private static final double SEEN = 64;
    private static final Codec<Float> SOME = Codec.floatRange(0, Float.MAX_VALUE);

    /** @param after ticks after it is called @param aside to the right, and {@code ahead}, in blocks */
    public record Bolt(int after, float aside, float ahead, float radius) {
        static final Codec<Bolt> CODEC = RecordCodecBuilder.create(in -> in.group(
                ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("after", 0).forGetter(Bolt::after),
                Codec.FLOAT.optionalFieldOf("aside", 0f).forGetter(Bolt::aside),
                Codec.FLOAT.optionalFieldOf("ahead", 0f).forGetter(Bolt::ahead),
                ExtraCodecs.POSITIVE_FLOAT.fieldOf("radius").forGetter(Bolt::radius)).apply(in, Bolt::new));
    }

    static final MapCodec<ThunderFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(ThunderFeat::at),
            ExtraCodecs.nonEmptyList(Bolt.CODEC.listOf()).fieldOf("bolts").forGetter(ThunderFeat::bolts),
            SOME.optionalFieldOf("posture", 1f).forGetter(ThunderFeat::posture),
            SOME.optionalFieldOf("force", 1f).forGetter(ThunderFeat::force)).apply(in, ThunderFeat::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        Vec3 ahead = fighter.ahead().multiply(1, 0, 1).normalize();
        Vec3 aside = ahead.cross(new Vec3(0, 1, 0));
        List<ThunderPayload.Strike> strikes = new ArrayList<>();
        for (Bolt bolt : bolts) {
            Vec3 place = fighter.body().position().add(ahead.scale(bolt.ahead)).add(aside.scale(bolt.aside));
            if (isOpen(fighter.body(), place)) {
                strikes.add(new ThunderPayload.Strike(Aim.floor(fighter.body(), place.add(0, 1, 0)), bolt.radius, bolt.after));
            }
        }
        call(fighter, blow.flying(posture, force), strikes);
    }

    private static boolean isOpen(LivingEntity body, Vec3 place) {
        return body.level().clip(new ClipContext(body.getEyePosition(), place.add(0, 1, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)).getType() == HitResult.Type.MISS;
    }

    /** Lightning that falls at places, for whoever is told to have called it. */
    static void call(Fighter fighter, StrikeAction blow, List<ThunderPayload.Strike> strikes) {
        if (strikes.isEmpty()) {
            return;
        }
        LivingEntity body = fighter.body();
        CTDNetworking.sendNear((ServerLevel) body.level(), strikes.getFirst().at(), SEEN, new ThunderPayload(body.getId(), strikes));
        Set<LivingEntity> touched = new HashSet<>();
        int[] age = {0};
        int last = strikes.stream().mapToInt(ThunderPayload.Strike::after).max().orElse(0);
        strike(fighter, blow, strikes, 0, touched);
        if (last > 0) {
            Ongoing.start(body, () -> {
                strike(fighter, blow, strikes, ++age[0], touched);
                return age[0] < last;
            });
        }
    }

    private static void strike(Fighter fighter, StrikeAction blow, List<ThunderPayload.Strike> strikes, int now, Set<LivingEntity> touched) {
        for (ThunderPayload.Strike strike : strikes) {
            if (strike.after() == now) {
                Blows.around(fighter, strike.at(), strike.radius(), HIGH).stream().filter(touched::add).forEach(target -> Blows.shoot(fighter, blow, target));
            }
        }
    }
}
