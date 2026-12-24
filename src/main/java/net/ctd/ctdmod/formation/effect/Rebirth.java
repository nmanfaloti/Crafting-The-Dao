package net.ctd.ctdmod.formation.effect;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.world.entity.LivingEntity;

/**
 * What a player, or a pet, saved by a {@link PhoenixNirvanaEffect} keeps, even after a death.
 * Times are those of the overworld.
 *
 * @param protectedUntil nothing can hurt them before
 */
public record Rebirth(long protectedUntil) {
    public static final Rebirth NONE = new Rebirth(0);

    public static final Codec<Rebirth> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.fieldOf("protected_until").forGetter(Rebirth::protectedUntil)
    ).apply(instance, Rebirth::new));

    /** The clock of these times, the same in every dimension. */
    static long timeOf(LivingEntity entity) {
        return entity.getServer().overworld().getGameTime();
    }
}
