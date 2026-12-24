package net.ctd.ctdmod.alchemy.flame;

import java.util.ArrayList;
import java.util.List;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

/**
 * The flames a player has tamed, and the one they use. Everyone has the Qi Flame.
 *
 * @param tamed in the order they were absorbed; the Qi Flame comes first
 */
public record PlayerFlames(List<ResourceLocation> tamed, ResourceLocation active) {
    private static final ResourceLocation QI = PlayerFlame.QI.location();
    public static final PlayerFlames BEGINNER = new PlayerFlames(List.of(QI), QI);

    public static final Codec<PlayerFlames> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.listOf().fieldOf("tamed").forGetter(PlayerFlames::tamed),
            ResourceLocation.CODEC.fieldOf("active").forGetter(PlayerFlames::active)
    ).apply(instance, PlayerFlames::new));

    public static final StreamCodec<ByteBuf, PlayerFlames> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), PlayerFlames::tamed,
            ResourceLocation.STREAM_CODEC, PlayerFlames::active,
            PlayerFlames::new);

    public PlayerFlames {
        tamed = List.copyOf(tamed);
    }

    public boolean has(ResourceLocation flame) {
        return tamed.contains(flame);
    }

    /** With one more flame, which becomes the active one. */
    public PlayerFlames with(ResourceLocation flame) {
        List<ResourceLocation> more = new ArrayList<>(tamed);
        if (!has(flame)) {
            more.add(flame);
        }
        return new PlayerFlames(more, flame);
    }

    /** With this flame active, if it is tamed. */
    public PlayerFlames using(ResourceLocation flame) {
        return has(flame) ? new PlayerFlames(tamed, flame) : this;
    }
}
