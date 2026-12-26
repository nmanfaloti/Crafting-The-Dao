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
 * The skills a player has learned, and those they have at hand. One that a datapack took away stays here, for the day it comes back.
 *
 * @param learned with how many times each one served
 * @param slots   always {@link #SLOTS} of them, some empty
 */
public record PlayerSkills(Map<ResourceLocation, Integer> learned, List<Optional<ResourceLocation>> slots) {
    public static final int SLOTS = 3;
    public static final PlayerSkills NONE = new PlayerSkills(Map.of(), List.of());

    private static final Codec<Optional<ResourceLocation>> SLOT = Codec.STRING.xmap(
            name -> name.isEmpty() ? Optional.empty() : Optional.ofNullable(ResourceLocation.tryParse(name)),
            skill -> skill.map(ResourceLocation::toString).orElse(""));
    public static final Codec<PlayerSkills> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT).fieldOf("learned").forGetter(PlayerSkills::learned),
            SLOT.listOf().fieldOf("slots").forGetter(PlayerSkills::slots)).apply(in, PlayerSkills::new));
    public static final StreamCodec<ByteBuf, PlayerSkills> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.map(HashMap::new, ResourceLocation.STREAM_CODEC, ByteBufCodecs.VAR_INT), PlayerSkills::learned,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC).apply(ByteBufCodecs.list(SLOTS)), PlayerSkills::slots,
            PlayerSkills::new);

    public PlayerSkills {
        learned = Map.copyOf(learned);
        List<Optional<ResourceLocation>> all = new ArrayList<>(slots.subList(0, Math.min(SLOTS, slots.size())));
        while (all.size() < SLOTS) {
            all.add(Optional.empty());
        }
        slots = List.copyOf(all);
    }

    public boolean knows(ResourceLocation skill) {
        return learned.containsKey(skill);
    }

    public int uses(ResourceLocation skill) {
        return learned.getOrDefault(skill, 0);
    }

    public Optional<ResourceLocation> at(int slot) {
        return slot >= 0 && slot < SLOTS ? slots.get(slot) : Optional.empty();
    }

    /** With one more skill, at hand if there is room. */
    public PlayerSkills with(ResourceLocation skill) {
        if (knows(skill)) {
            return this;
        }
        PlayerSkills more = with(skill, 0);
        int free = slots.indexOf(Optional.<ResourceLocation>empty());
        return free < 0 ? more : more.equip(free, Optional.of(skill));
    }

    /** It served once more. */
    PlayerSkills used(ResourceLocation skill) {
        return knows(skill) ? with(skill, uses(skill) + 1) : this;
    }

    private PlayerSkills with(ResourceLocation skill, int uses) {
        Map<ResourceLocation, Integer> all = new HashMap<>(learned);
        all.put(skill, uses);
        return new PlayerSkills(all, slots);
    }

    /** Puts a skill that is known in a slot, or empties it. One that was in another slot changes places with what was there. */
    public PlayerSkills equip(int slot, Optional<ResourceLocation> skill) {
        if (slot < 0 || slot >= SLOTS || skill.isPresent() && !knows(skill.get())) {
            return this;
        }
        List<Optional<ResourceLocation>> all = new ArrayList<>(slots);
        int before = skill.isPresent() ? all.indexOf(skill) : -1;
        if (before >= 0) {
            Collections.swap(all, before, slot);
        } else {
            all.set(slot, skill);
        }
        return new PlayerSkills(learned, all);
    }
}
