package net.ctd.ctdmod.combat.feat;

import java.util.HashSet;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.ThrownWeaponPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;

/**
 * The weapon leaves the hand, turning, goes straight ahead and comes back to it. It touches whoever is on its way, once each way.
 * It is not in the hands meanwhile, but only to the eye: the item never leaves the inventory.
 *
 * @param out      ticks to go, and {@code back} to come back
 * @param distance how far it goes, in blocks, if no wall is there
 * @param wide     how far from its middle it still touches, in blocks
 * @param up       how high its middle goes, in blocks above the feet
 * @param cut      what it does to each of those it touches
 */
public record ThrowFeat(int at, int out, int back, float distance, float wide, float up, StrikeProfile cut) implements Feat {
    public static final String KEY = "throw";
    public static final MapCodec<ThrowFeat> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(ThrowFeat::at),
            ExtraCodecs.POSITIVE_INT.fieldOf("out").forGetter(ThrowFeat::out),
            ExtraCodecs.POSITIVE_INT.fieldOf("back").forGetter(ThrowFeat::back),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("distance").forGetter(ThrowFeat::distance),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("wide").forGetter(ThrowFeat::wide),
            Codec.FLOAT.fieldOf("up").forGetter(ThrowFeat::up),
            // a codec that holds itself: a blow has feats, and this feat has a blow
            Codec.lazyInitialized(() -> StrikeProfile.CODEC).fieldOf("cut").forGetter(ThrowFeat::cut)).apply(in, ThrowFeat::new));
    /** How far it is seen from, in blocks. */
    private static final double SEEN = 64;

    @Override
    public String kind() {
        return KEY;
    }

    /** Where it is on its way, 0 in the hand to 1 as far as it goes: it slows down there, and comes back faster and faster. */
    public static float along(float ticks, int out, int back) {
        return Mth.sin(Mth.HALF_PI * Mth.clamp(ticks <= out ? ticks / out : 1 - (ticks - out) / back, 0, 1));
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        LivingEntity body = fighter.body();
        Vec3 heading = fighter.ahead();
        Vec3 start = body.position().add(0, up, 0);
        Vec3 wall = body.level().clip(new ClipContext(start, start.add(heading.scale(distance)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, body)).getLocation();
        Vec3 end = start.add(heading.scale(Math.max(0.1, start.distanceTo(wall))));
        CTDNetworking.sendNear((ServerLevel) body.level(), start, SEEN, new ThrownWeaponPayload(body.getId(), start, end, out, back));
        Set<LivingEntity> struck = new HashSet<>();
        int[] age = {0};
        Ongoing.start(body, () -> {
            age[0]++;
            if (age[0] == out + 1) {
                struck.clear();
            }
            Vec3 from = age[0] <= out ? start : body.position().add(0, up, 0);
            for (LivingEntity target : Blows.near(fighter, from.lerp(end, along(age[0], out, back)), wide)) {
                if (struck.add(target)) {
                    Blows.cut(fighter, StrikeAction.sudden(cut, Signal.GOLD), target);
                }
            }
            return age[0] < out + back;
        });
    }
}
