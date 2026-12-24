package net.ctd.ctdmod.alchemy.flame;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/**
 * Something the active flame does for its owner all the time, written in the flame's JSON as
 * {@code {"type": "ctdmod:poison_ward", ...}}. The kinds are registered in {@link FlamePassives} (or by an addon).
 * They are plain data: whoever deals with the thing they change looks for them with {@link #of}.
 */
public interface FlamePassive {
    Codec<FlamePassive> CODEC = Codec.lazyInitialized(() ->
            CTDRegistries.FLAME_PASSIVE_TYPES.byNameCodec().dispatch(FlamePassive::codec, codec -> codec));

    MapCodec<? extends FlamePassive> codec();

    /** One line saying what it does when the flame gives this share of its power, 0 to 1. */
    Component describe(float power);

    /** The passive of this kind in the active flame of the player, if they can use the flame. */
    static <T extends FlamePassive> Optional<T> of(Player player, Class<T> kind) {
        return PlayerFlame.of(player).filter(flame -> PlayerFlame.hasRealm(player, flame.value()))
                .flatMap(flame -> flame.value().carried())
                .flatMap(carried -> carried.passives().stream().filter(kind::isInstance).map(kind::cast).findFirst());
    }
}
