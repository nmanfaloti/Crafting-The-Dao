package net.ctd.ctdmod.cultivation.flight;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;

/**
 * How a flying artifact is steered. The last four tell how much nearer to what is wanted it gets at each tick, from 0 to 1.
 *
 * @param turn        the fastest each grade turns, in degrees per second
 * @param levelWithin it stays level while its rider looks up or down less than this, in degrees
 * @param steepest    the most it climbs or dives, in degrees
 * @param dive        how much faster it would go straight down, as a share of its speed
 * @param climbLoss   how much slower it would go straight up
 * @param aside       how fast it slips aside, as a share of its speed
 * @param backwards   the same for going backwards
 * @param carve       how much of its way turns with it: the more, the less speed it loses in a turn
 * @param grip        for what is left of its way before a turn
 */
public record Handling(Map<ItemGrade, Float> turn, float levelWithin, float steepest, float dive, float climbLoss, float aside, float backwards,
        float carve, float speedsUp, float slowsDown, float brakes, float grip) {
    private static final Codec<Float> SHARE = Codec.floatRange(0, 1);

    public static final Codec<Handling> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.simpleMap(ItemGrade.CODEC, ExtraCodecs.POSITIVE_FLOAT, StringRepresentable.keys(ItemGrade.values())).fieldOf("turn").forGetter(Handling::turn),
            Codec.floatRange(0, 90).fieldOf("level_within").forGetter(Handling::levelWithin),
            Codec.floatRange(0, 80).fieldOf("steepest").forGetter(Handling::steepest),
            Codec.floatRange(0, Float.MAX_VALUE).fieldOf("dive").forGetter(Handling::dive),
            SHARE.fieldOf("climb_loss").forGetter(Handling::climbLoss),
            SHARE.fieldOf("aside").forGetter(Handling::aside),
            SHARE.fieldOf("backwards").forGetter(Handling::backwards),
            SHARE.fieldOf("carve").forGetter(Handling::carve),
            SHARE.fieldOf("speeds_up").forGetter(Handling::speedsUp),
            SHARE.fieldOf("slows_down").forGetter(Handling::slowsDown),
            SHARE.fieldOf("brakes").forGetter(Handling::brakes),
            SHARE.fieldOf("grip").forGetter(Handling::grip)
    ).apply(in, Handling::new));
}
