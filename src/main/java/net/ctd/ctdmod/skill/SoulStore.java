package net.ctd.ctdmod.skill;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.player.Player;

/**
 * What a soul banner keeps.
 *
 * @param owner who planted it first, if someone did
 * @param souls how many of each kind of monster
 */
public record SoulStore(Optional<Owner> owner, Map<ResourceLocation, Integer> souls) {
    /** @param name as it was then, to be told */
    public record Owner(UUID id, String name) {
        static final Codec<Owner> CODEC = RecordCodecBuilder.create(in -> in.group(
                UUIDUtil.CODEC.fieldOf("id").forGetter(Owner::id),
                Codec.STRING.fieldOf("name").forGetter(Owner::name)
        ).apply(in, Owner::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Owner> STREAM_CODEC = StreamCodec.composite(
                UUIDUtil.STREAM_CODEC, Owner::id, ByteBufCodecs.STRING_UTF8, Owner::name, Owner::new);
    }

    public static final SoulStore EMPTY = new SoulStore(Optional.empty(), Map.of());
    public static final Codec<SoulStore> CODEC = RecordCodecBuilder.create(in -> in.group(
            Owner.CODEC.optionalFieldOf("owner").forGetter(SoulStore::owner),
            Codec.unboundedMap(ResourceLocation.CODEC, ExtraCodecs.POSITIVE_INT).optionalFieldOf("souls", Map.of()).forGetter(SoulStore::souls)
    ).apply(in, SoulStore::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, SoulStore> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(Owner.STREAM_CODEC), SoulStore::owner,
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT), SoulStore::souls, SoulStore::new);

    public SoulStore {
        souls = Map.copyOf(souls);
    }

    public int count() {
        return souls.values().stream().mapToInt(Integer::intValue).sum();
    }

    /** Whether it obeys someone: it belongs to them, or to nobody yet. */
    public boolean obeys(Player player) {
        return owner.isEmpty() || owner.get().id().equals(player.getUUID());
    }

    public SoulStore boundTo(Player player) {
        return new SoulStore(Optional.of(new Owner(player.getUUID(), player.getGameProfile().getName())), souls);
    }

    /** The kinds, those with the most souls first. */
    public List<ResourceLocation> kinds() {
        return souls.keySet().stream().sorted(Comparator.<ResourceLocation>comparingInt(souls::get).reversed().thenComparing(Comparator.naturalOrder())).toList();
    }

    /** With more souls of a kind, as long as there is room. */
    public SoulStore with(ResourceLocation kind, int more, int capacity) {
        int added = Math.min(more, capacity - count());
        if (added <= 0) {
            return this;
        }
        Map<ResourceLocation, Integer> now = new HashMap<>(souls);
        now.merge(kind, added, Integer::sum);
        return new SoulStore(owner, now);
    }

    /** The souls that go out when so many are called: one of the kind there is most of, again and again. */
    public List<ResourceLocation> first(int wanted) {
        Map<ResourceLocation, Integer> left = new HashMap<>(souls);
        List<ResourceLocation> chosen = new ArrayList<>();
        while (chosen.size() < wanted && !left.isEmpty()) {
            ResourceLocation most = new SoulStore(owner, left).kinds().getFirst();
            chosen.add(most);
            left.computeIfPresent(most, (kind, count) -> count == 1 ? null : count - 1);
        }
        return chosen;
    }

    public SoulStore without(Collection<ResourceLocation> gone) {
        Map<ResourceLocation, Integer> left = new HashMap<>(souls);
        gone.forEach(kind -> left.computeIfPresent(kind, (any, count) -> count == 1 ? null : count - 1));
        return new SoulStore(owner, left);
    }
}
