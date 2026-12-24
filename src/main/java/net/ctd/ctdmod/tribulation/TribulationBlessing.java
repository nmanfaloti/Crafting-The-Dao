package net.ctd.ctdmod.tribulation;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.server.level.ServerPlayer;

/**
 * What pills prepared for the next Tribulation: less damage from the lightning (Celestial
 * Protection Pill) and a chance to withstand each strike (Breakthrough Pill). Used up when the
 * Tribulation ends, whatever the outcome. A new pill keeps the stronger of both values.
 *
 * @param damageReduction share of the lightning damage removed (0-1)
 * @param resistChance    chance (0-1) that a strike does no harm at all
 */
public record TribulationBlessing(float damageReduction, float resistChance) {
    public static final TribulationBlessing NONE = new TribulationBlessing(0f, 0f);
    /** Never a full immunity. */
    public static final float CAP = 0.9f;

    public static final Codec<TribulationBlessing> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.optionalFieldOf("damage_reduction", 0f).forGetter(TribulationBlessing::damageReduction),
            Codec.FLOAT.optionalFieldOf("resist_chance", 0f).forGetter(TribulationBlessing::resistChance)
    ).apply(instance, TribulationBlessing::new));

    public static TribulationBlessing of(ServerPlayer player) {
        return player.getData(CTDAttachments.TRIBULATION_BLESSING);
    }

    public static void grant(ServerPlayer player, float damageReduction, float resistChance) {
        TribulationBlessing current = of(player);
        player.setData(CTDAttachments.TRIBULATION_BLESSING, new TribulationBlessing(
                Math.min(CAP, Math.max(current.damageReduction, damageReduction)),
                Math.min(CAP, Math.max(current.resistChance, resistChance))));
    }

    public static void consume(ServerPlayer player) {
        player.removeData(CTDAttachments.TRIBULATION_BLESSING);
    }

    /** Damage a lightning strike really does to the player. */
    public static float strike(ServerPlayer player, float damage) {
        TribulationBlessing blessing = of(player);
        if (player.getRandom().nextFloat() < blessing.resistChance) {
            return 0f;
        }
        return damage * (1 - blessing.damageReduction);
    }
}
