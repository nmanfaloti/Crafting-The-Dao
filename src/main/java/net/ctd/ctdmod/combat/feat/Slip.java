package net.ctd.ctdmod.combat.feat;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.phys.Vec3;

/**
 * Who strikes slides past the right side of whoever is ahead, and ends behind them.
 *
 * @param at    when they leave, and {@code ticks} how long it takes
 * @param far   how far they go, in blocks
 * @param aside how far to the right they pass, in blocks
 */
public record Slip(int at, int ticks, float far, float aside) implements Feat {
    static final String KEY = "slip";
    static final MapCodec<Slip> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(Slip::at),
            ExtraCodecs.POSITIVE_INT.fieldOf("ticks").forGetter(Slip::ticks),
            ExtraCodecs.POSITIVE_FLOAT.fieldOf("far").forGetter(Slip::far),
            Codec.FLOAT.optionalFieldOf("aside", 0f).forGetter(Slip::aside)).apply(in, Slip::new));

    @Override
    public String kind() {
        return KEY;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
    }

    @Override
    public void moves(Fighter fighter, int age) {
        int gone = age - at;
        if (gone < 0 || gone > ticks) {
            return;
        }
        // nothing carries them any more after the last tick
        Vec3 speed = gone == ticks ? Vec3.ZERO : fighter.ahead().scale(far / ticks).add(right(fighter).scale(aside(gone)));
        fighter.fly(speed.add(0, Math.min(0, fighter.body().getDeltaMovement().y), 0));
    }

    private static Vec3 right(Fighter fighter) {
        Vec3 ahead = fighter.ahead();
        return new Vec3(-ahead.z, 0, ahead.x);
    }

    /** Out during the first half, back during the second one. */
    private double aside(int gone) {
        int half = ticks / 2;
        return half == 0 ? 0 : gone < half ? aside / half : gone >= ticks - half ? -aside / half : 0;
    }
}
