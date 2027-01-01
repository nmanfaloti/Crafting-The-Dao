package net.ctd.ctdmod.village.murim.notable;

import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;

/** The last one who was a {@link Notable} of a village. @param lost when they died, by the clock of the world */
public record Tenant(UUID who, Optional<Long> lost) {
    public static final Codec<Tenant> CODEC = RecordCodecBuilder.create(in -> in.group(
            UUIDUtil.CODEC.fieldOf("who").forGetter(Tenant::who),
            Codec.LONG.optionalFieldOf("lost").forGetter(Tenant::lost)).apply(in, Tenant::new));
}
