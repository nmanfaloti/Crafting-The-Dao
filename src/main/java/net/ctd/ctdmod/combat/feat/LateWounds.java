package net.ctd.ctdmod.combat.feat;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Wounds that open once the blade is already gone, on all those the blow had touched by then. They open even if whoever gave them does something else.
 *
 * @param at    when those who will be hurt are known: just after the blow has cut
 * @param after ticks from there to the first wound, and {@code every} between two of them
 * @param count how many each one gets
 * @param cut   what each wound does; its movement tells how it is seen
 */
public record LateWounds(int at, int after, int every, int count, StrikeProfile cut) implements Feat {
    public static final String KIND = "wounds";
    /** The profile of a blow has feats of its own: it is not known yet when this is read for the first time. */
    public static final MapCodec<LateWounds> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("at").forGetter(LateWounds::at),
            ExtraCodecs.POSITIVE_INT.fieldOf("after").forGetter(LateWounds::after),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("every", 1).forGetter(LateWounds::every),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("count", 1).forGetter(LateWounds::count),
            Codec.lazyInitialized(() -> StrikeProfile.CODEC).fieldOf("cut").forGetter(LateWounds::cut)).apply(in, LateWounds::new));

    @Override
    public String kind() {
        return KIND;
    }

    @Override
    public void release(Fighter fighter, StrikeAction blow) {
        List<Entity> touched = new ArrayList<>(blow.touched());
        if (!touched.isEmpty()) {
            fighter.await(new Opening(touched));
        }
    }

    /** Those that are still to open. */
    private final class Opening implements Fighter.Awaited {
        private final List<Entity> touched;
        private int age;
        private int opened;

        private Opening(List<Entity> touched) {
            this.touched = touched;
        }

        @Override
        public boolean goesOn(Fighter fighter) {
            if (++age >= after + opened * every) {
                opened++;
                for (Entity one : touched) {
                    if (one instanceof LivingEntity target) {
                        Blows.cut(fighter, StrikeAction.sudden(cut), target);
                    }
                }
            }
            return opened < count;
        }
    }
}
