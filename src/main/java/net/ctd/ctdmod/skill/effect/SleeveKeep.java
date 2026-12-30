package net.ctd.ctdmod.skill.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.nbt.CompoundTag;

/**
 * The creature in the sleeve of a player, saved with them. It is only read when it comes out: the world still loads once the mod it came
 * from is gone.
 *
 * @param body  all the game saves of it
 * @param until the time of the game when it comes out by itself
 */
public record SleeveKeep(CompoundTag body, long until) {
    static final SleeveKeep NOTHING = new SleeveKeep(new CompoundTag(), 0);

    public static final Codec<SleeveKeep> CODEC = RecordCodecBuilder.create(in -> in.group(
            CompoundTag.CODEC.fieldOf("body").forGetter(SleeveKeep::body),
            Codec.LONG.fieldOf("until").forGetter(SleeveKeep::until)
    ).apply(in, SleeveKeep::new));

    /** For the attachment, which wants a value to begin with. */
    public static SleeveKeep nothing() {
        return NOTHING;
    }

    boolean isNothing() {
        return body.isEmpty();
    }
}
