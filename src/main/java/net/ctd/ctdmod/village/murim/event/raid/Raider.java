package net.ctd.ctdmod.village.murim.event.raid;

import java.util.List;
import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * A cultivator who came with others to attack a village.
 *
 * @param raid   when it began: whoever is left of another one goes away
 * @param look   nothing for those who dress as their path tells
 * @param stolen what they carry away: they leave it when they die
 */
public record Raider(long village, long raid, Optional<Look> look, boolean isChief, List<ItemStack> stolen) {
    /** @param clothes and @param head as those of the villagers */
    public record Look(ResourceLocation clothes, ResourceLocation head) {
        private static final Codec<Look> CODEC = RecordCodecBuilder.create(in -> in.group(
                ResourceLocation.CODEC.fieldOf("clothes").forGetter(Look::clothes),
                ResourceLocation.CODEC.fieldOf("head").forGetter(Look::head)).apply(in, Look::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, Look> STREAM_CODEC = StreamCodec.composite(ResourceLocation.STREAM_CODEC, Look::clothes, ResourceLocation.STREAM_CODEC, Look::head, Look::new);
    }

    public static final Codec<Raider> CODEC = RecordCodecBuilder.create(in -> in.group(
            Codec.LONG.fieldOf("village").forGetter(Raider::village),
            Codec.LONG.fieldOf("raid").forGetter(Raider::raid),
            Look.CODEC.optionalFieldOf("look").forGetter(Raider::look),
            Codec.BOOL.fieldOf("chief").forGetter(Raider::isChief),
            ItemStack.CODEC.listOf().optionalFieldOf("stolen", List.of()).forGetter(Raider::stolen)).apply(in, Raider::new));
    /** Others only know what they look like. */
    public static final StreamCodec<RegistryFriendlyByteBuf, Raider> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.optional(Look.STREAM_CODEC), Raider::look, look -> new Raider(0, 0, look, false, List.of()));

    public Raider carrying(List<ItemStack> more) {
        return new Raider(village, raid, look, isChief, java.util.stream.Stream.concat(stolen.stream(), more.stream()).toList());
    }
}
