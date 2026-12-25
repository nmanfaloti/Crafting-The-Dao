package net.ctd.ctdmod.combat.style;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * The styles a player has learned, and those they fight in. See {@link CombatStyles} for their names.
 *
 * @param learned in the order they were learned
 * @param chosen  for each weapon; a weapon that is not there is fought with plainly
 */
public record PlayerStyles(List<String> learned, Map<String, String> chosen) {
    public static final PlayerStyles NONE = new PlayerStyles(List.of(), Map.of());

    public static final Codec<PlayerStyles> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.STRING.listOf().fieldOf("learned").forGetter(PlayerStyles::learned),
            Codec.unboundedMap(Codec.STRING, Codec.STRING).fieldOf("chosen").forGetter(PlayerStyles::chosen)).apply(in, PlayerStyles::new));

    public static final StreamCodec<ByteBuf, PlayerStyles> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()), PlayerStyles::learned,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.STRING_UTF8), PlayerStyles::chosen,
            PlayerStyles::new);

    public PlayerStyles {
        learned = List.copyOf(learned);
        chosen = Map.copyOf(chosen);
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
        return new PlayerStyles(more, chosen).using(style);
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
        return new PlayerStyles(learned, now);
    }

    /** The style they fight in with this weapon. */
    public String of(String weapon) {
        return chosen.getOrDefault(weapon, weapon);
    }
}
