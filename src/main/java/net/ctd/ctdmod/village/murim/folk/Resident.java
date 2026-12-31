package net.ctd.ctdmod.village.murim.folk;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;

/**
 * A villager of a village of the murim, and what they look like: that never changes.
 *
 * @param cut of their clothes, which is that of the region: see tools/outfits/village
 */
public record Resident(long village, Optional<BlockPos> place, String cut, String face, String hair, boolean woman) implements Enrolled {
    public static final Codec<Resident> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.LONG.fieldOf("village").forGetter(Resident::village),
            BlockPos.CODEC.optionalFieldOf("place").forGetter(Resident::place),
            Codec.STRING.fieldOf("cut").forGetter(Resident::cut),
            Codec.STRING.fieldOf("face").forGetter(Resident::face),
            Codec.STRING.fieldOf("hair").forGetter(Resident::hair),
            Codec.BOOL.fieldOf("woman").forGetter(Resident::woman)).apply(in, Resident::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, Resident> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, Resident::village, ByteBufCodecs.optional(BlockPos.STREAM_CODEC), Resident::place,
            ByteBufCodecs.STRING_UTF8, Resident::cut, ByteBufCodecs.STRING_UTF8, Resident::face, ByteBufCodecs.STRING_UTF8, Resident::hair, ByteBufCodecs.BOOL, Resident::woman, Resident::new);

    public static Resident draw(VillageLife.Looks looks, long village, Optional<BlockPos> place, String cut, RandomSource random) {
        VillageLife.Face face = looks.draw(random);
        return new Resident(village, place, cut, face.face(), face.hairs().get(random.nextInt(face.hairs().size())), face.woman());
    }
}
