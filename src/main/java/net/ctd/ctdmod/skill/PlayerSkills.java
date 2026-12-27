package net.ctd.ctdmod.skill;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * The skills a player has learned, and the sets of those they have at hand: one set serves at a time. A skill that a datapack took away
 * stays here, for the day it comes back.
 *
 * @param learned with how many times each one served
 * @param sets    always {@link #SETS} of them, of {@link #SLOTS} slots each, some empty
 * @param set     the one that serves
 */
public record PlayerSkills(Map<ResourceLocation, Integer> learned, List<List<Optional<ResourceLocation>>> sets, int set) {
    public static final int SETS = 3;
    public static final int SLOTS = 3;
    public static final PlayerSkills NONE = new PlayerSkills(Map.of(), List.of());

    private static final Codec<List<Optional<ResourceLocation>>> SLOTS_CODEC = Codec.STRING.xmap(
            name -> name.isEmpty() ? Optional.<ResourceLocation>empty() : Optional.ofNullable(ResourceLocation.tryParse(name)),
            skill -> skill.map(ResourceLocation::toString).orElse("")).listOf();
    public static final Codec<PlayerSkills> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT).fieldOf("learned").forGetter(PlayerSkills::learned),
            // from before there were sets: only read
            SLOTS_CODEC.optionalFieldOf("slots").forGetter(skills -> Optional.empty()),
            SLOTS_CODEC.listOf().optionalFieldOf("sets", List.of()).forGetter(PlayerSkills::sets),
            Codec.INT.optionalFieldOf("set", 0).forGetter(PlayerSkills::set)
    ).apply(in, (learned, slots, sets, set) -> new PlayerSkills(learned, slots.map(List::of).orElse(sets), set)));
    public static final StreamCodec<ByteBuf, PlayerSkills> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT), PlayerSkills::learned,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC).apply(ByteBufCodecs.list(SLOTS)).apply(ByteBufCodecs.list(SETS)), PlayerSkills::sets,
            ByteBufCodecs.VAR_INT, PlayerSkills::set,
            PlayerSkills::new);

    public PlayerSkills {
        learned = Map.copyOf(learned);
        sets = filled(sets, SETS, List.<Optional<ResourceLocation>>of()).stream().map(slots -> filled(slots, SLOTS, Optional.<ResourceLocation>empty())).toList();
        set = isSet(set) ? set : 0;
    }

    /** With a single set. */
    public PlayerSkills(Map<ResourceLocation, Integer> learned, List<Optional<ResourceLocation>> slots) {
        this(learned, List.of(slots), 0);
    }

    private static <T> List<T> filled(List<T> some, int size, T nothing) {
        List<T> all = new ArrayList<>(some.subList(0, Math.min(size, some.size())));
        while (all.size() < size) {
            all.add(nothing);
        }
        return List.copyOf(all);
    }

    public static boolean isSet(int set) {
        return set >= 0 && set < SETS;
    }

    public boolean knows(ResourceLocation skill) {
        return learned.containsKey(skill);
    }

    public int uses(ResourceLocation skill) {
        return learned.getOrDefault(skill, 0);
    }

    /** What is at hand now. */
    public List<Optional<ResourceLocation>> slots() {
        return sets.get(set);
    }

    public Optional<ResourceLocation> at(int slot) {
        return slot >= 0 && slot < SLOTS ? slots().get(slot) : Optional.empty();
    }

    /** Whether nothing is in it. */
    public boolean isEmpty(int set) {
        return sets.get(set).stream().allMatch(Optional::isEmpty);
    }

    /** With another set at hand. */
    public PlayerSkills use(int set) {
        return isSet(set) ? new PlayerSkills(learned, sets, set) : this;
    }

    /** With one more skill, at hand if there is room. */
    public PlayerSkills with(ResourceLocation skill) {
        if (knows(skill)) {
            return this;
        }
        PlayerSkills more = with(skill, 0);
        int free = slots().indexOf(Optional.<ResourceLocation>empty());
        return free < 0 ? more : more.equip(set, free, Optional.of(skill));
    }

    /** It served once more. */
    PlayerSkills used(ResourceLocation skill) {
        return knows(skill) ? with(skill, uses(skill) + 1) : this;
    }

    private PlayerSkills with(ResourceLocation skill, int uses) {
        Map<ResourceLocation, Integer> all = new HashMap<>(learned);
        all.put(skill, uses);
        return new PlayerSkills(all, sets, set);
    }

    /**
     * Puts a skill that is known in a slot of a set, or empties it. One that was in another slot of this set changes places with what was
     * there; the other sets do not change.
     */
    public PlayerSkills equip(int set, int slot, Optional<ResourceLocation> skill) {
        if (!isSet(set) || slot < 0 || slot >= SLOTS || skill.isPresent() && !knows(skill.get())) {
            return this;
        }
        List<Optional<ResourceLocation>> slots = new ArrayList<>(sets.get(set));
        int before = skill.isPresent() ? slots.indexOf(skill) : -1;
        if (before >= 0) {
            Collections.swap(slots, before, slot);
        } else {
            slots.set(slot, skill);
        }
        List<List<Optional<ResourceLocation>>> all = new ArrayList<>(sets);
        all.set(set, slots);
        return new PlayerSkills(learned, all, this.set);
    }
}
