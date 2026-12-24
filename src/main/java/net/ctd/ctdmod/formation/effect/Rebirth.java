package net.ctd.ctdmod.formation.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.entity.player.Player;

/**
 * What a player saved by a {@link PhoenixNirvanaEffect} keeps, even after a death. Times are those of the overworld.
 *
 * @param protectedUntil nothing can hurt them before
 * @param readyTime      they cannot be saved again before
 */
public record Rebirth(long protectedUntil, long readyTime) {
    public static final Rebirth NONE = new Rebirth(0, 0);

    public static final Codec<Rebirth> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.fieldOf("protected_until").forGetter(Rebirth::protectedUntil),
            Codec.LONG.fieldOf("ready_time").forGetter(Rebirth::readyTime)
    ).apply(instance, Rebirth::new));

    /** The clock of these times, the same in every dimension. */
    static long timeOf(Player player) {
        return player.getServer().overworld().getGameTime();
    }
}
