package net.ctd.ctdmod.village.murim.talk;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.entity.LivingEntity;

/**
 * Whom someone of a village knows.
 *
 * @param met      the players they talked with
 * @param respects those who beat them in a duel
 * @param rested   when they are ready for another duel, by the clock of the world
 */
public record Acquaintances(Set<UUID> met, Set<UUID> respects, long rested) {
    private static final Codec<Set<UUID>> PEOPLE = UUIDUtil.CODEC.listOf().xmap(Set::copyOf, List::copyOf);
    public static final Codec<Acquaintances> CODEC = RecordCodecBuilder.create(in -> in.group(
            PEOPLE.fieldOf("met").forGetter(Acquaintances::met),
            PEOPLE.fieldOf("respects").forGetter(Acquaintances::respects),
            Codec.LONG.fieldOf("rested").forGetter(Acquaintances::rested)).apply(in, Acquaintances::new));
    public static final Acquaintances NONE = new Acquaintances(Set.of(), Set.of(), 0);

    public static Acquaintances of(LivingEntity one) {
        return one.getExistingData(CTDAttachments.ACQUAINTANCES).orElse(NONE);
    }

    public Acquaintances meet(UUID player) {
        return new Acquaintances(with(met, player), respects, rested);
    }

    public Acquaintances respect(UUID player) {
        return new Acquaintances(met, with(respects, player), rested);
    }

    public Acquaintances rest(long until) {
        return new Acquaintances(met, respects, until);
    }

    private static Set<UUID> with(Set<UUID> people, UUID one) {
        Set<UUID> all = new HashSet<>(people);
        all.add(one);
        return Set.copyOf(all);
    }
}
