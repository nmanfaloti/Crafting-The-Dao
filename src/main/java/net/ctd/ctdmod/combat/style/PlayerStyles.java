package net.ctd.ctdmod.combat.style;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.mastery.StyleProgress;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The styles a player has learned, and those they fight in. See {@link CombatStyles} for their names.
 *
 * @param learned in the order they were learned
 * @param chosen  for each weapon; a weapon that is not there is fought with plainly
 * @param made    what they have made of each; one that is not there is only begun
 */
public record PlayerStyles(List<String> learned, Map<String, String> chosen, Map<String, StyleProgress> made) {
    public static final PlayerStyles NONE = new PlayerStyles(List.of(), Map.of(), Map.of());

    public static final Codec<PlayerStyles> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.STRING.listOf().fieldOf("learned").forGetter(PlayerStyles::learned),
            Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("chosen").forGetter(PlayerStyles::chosen),
            // worlds from before there was any mastery do not have it
            Codec.unboundedMap(Codec.STRING, StyleProgress.CODEC).optionalFieldOf("mastery", Map.of()).forGetter(PlayerStyles::made)).apply(in, PlayerStyles::new));

    public static final StreamCodec<ByteBuf, PlayerStyles> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), PlayerStyles::learned,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.STRING_UTF8), PlayerStyles::chosen,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, StyleProgress.STREAM_CODEC), PlayerStyles::made,
            PlayerStyles::new);

    public PlayerStyles {
        learned = List.copyOf(learned);
        chosen = Map.copyOf(chosen);
        made = Map.copyOf(made);
    }

    public PlayerStyles(List<String> learned, Map<String, String> chosen) {
        this(learned, chosen, Map.of());
    }

    public StyleProgress progress(String style) {
        return made.getOrDefault(style, StyleProgress.NONE);
    }

    /** The most they have made of any style they know. */
    public MasteryLevel best() {
        return learned.stream().map(style -> progress(style).level()).max(Comparator.naturalOrder()).orElse(MasteryLevel.INITIATE);
    }

    /** Having made this of a style. */
    public PlayerStyles with(String style, StyleProgress progress) {
        Map<String, StyleProgress> now = new HashMap<>(made);
        now.put(style, progress);
        return new PlayerStyles(learned, chosen, now);
    }

    public boolean knows(String style) {
        return learned.contains(style);
    }

    /** With one more style, which becomes the one of its weapon. */
    public PlayerStyles with(String style) {
        List<String> more = new ArrayList<>(learned);
        if (!knows(style)) {
            more.add(style);
        }
        return new PlayerStyles(more, chosen, made).using(style);
    }

    /** Never having learned this style: what was made of it goes too. */
    public PlayerStyles without(String style) {
        List<String> fewer = new ArrayList<>(learned);
        fewer.remove(style);
        Map<String, String> now = new HashMap<>(chosen);
        now.values().removeIf(style::equals);
        Map<String, StyleProgress> left = new HashMap<>(made);
        left.remove(style);
        return new PlayerStyles(fewer, now, left);
    }

    /** Fighting in this style, if it is known; the name of a weapon alone is its plain fight. */
    public PlayerStyles using(String style) {
        String weapon = CombatStyles.weapon(style);
        boolean plain = weapon.equals(style);
        if (!plain && !knows(style)) {
            return this;
        }
        Map<String, String> now = new HashMap<>(chosen);
        if (plain) {
            now.remove(weapon);
        } else {
            now.put(weapon, style);
        }
        return new PlayerStyles(learned, now, made);
    }

    /** The style they fight in with this weapon. */
    public String of(String weapon) {
        return chosen.getOrDefault(weapon, weapon);
    }
}
