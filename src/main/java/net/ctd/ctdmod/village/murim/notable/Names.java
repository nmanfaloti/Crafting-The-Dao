package net.ctd.ctdmod.village.murim.notable;

import java.util.List;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;

/** What people of the murim are called: always the same for the same one, so nothing is kept. */
public record Names(List<String> families, List<String> men, List<String> women) {
    public static final Codec<Names> CODEC = RecordCodecBuilder.create(in -> in.group(
            ExtraCodecs.nonEmptyList(Codec.STRING.listOf()).fieldOf("families").forGetter(Names::families),
            ExtraCodecs.nonEmptyList(Codec.STRING.listOf()).fieldOf("men").forGetter(Names::men),
            ExtraCodecs.nonEmptyList(Codec.STRING.listOf()).fieldOf("women").forGetter(Names::women)).apply(in, Names::new));

    private static final int GIVEN = 31;

    public String family(UUID who) {
        return pick(families, who.getLeastSignificantBits());
    }

    public String full(UUID who, boolean woman) {
        return family(who) + " " + pick(woman ? women : men, who.getMostSignificantBits() * GIVEN);
    }

    private static String pick(List<String> among, long seed) {
        return among.get(RandomSource.create(seed).nextInt(among.size()));
    }
}
