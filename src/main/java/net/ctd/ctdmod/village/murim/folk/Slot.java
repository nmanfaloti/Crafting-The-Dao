package net.ctd.ctdmod.village.murim.folk;

import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;

/**
 * The place of someone in a village.
 *
 * @param at   where they were when it was made
 * @param rank in the sect, or nothing for a villager
 * @param who  the last one who had it
 * @param lost when they died, by the clock of the world
 * @param bed  the one they had
 */
public record Slot(BlockPos at, Optional<String> rank, UUID who, Optional<Long> lost, Optional<BlockPos> bed) {
    static final Codec<Slot> CODEC = RecordCodecBuilder.create(in -> in.group(
            BlockPos.CODEC.fieldOf("at").forGetter(Slot::at),
            Codec.STRING.optionalFieldOf("rank").forGetter(Slot::rank),
            UUIDUtil.CODEC.fieldOf("who").forGetter(Slot::who),
            Codec.LONG.optionalFieldOf("lost").forGetter(Slot::lost),
            BlockPos.CODEC.optionalFieldOf("bed").forGetter(Slot::bed)).apply(in, Slot::new));
}
