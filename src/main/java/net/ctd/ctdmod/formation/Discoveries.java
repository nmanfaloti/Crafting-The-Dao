package net.ctd.ctdmod.formation;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.attachment.AttachmentType;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The secrets of one kind that a player already found with their formations. */
public record Discoveries<T>(Set<ResourceKey<T>> found) {
    public static <T> Codec<Discoveries<T>> codec(ResourceKey<Registry<T>> kind) {
        return ResourceKey.codec(kind).listOf()
                .xmap(found -> new Discoveries<>(Set.copyOf(found)), discoveries -> List.copyOf(discoveries.found()));
    }

    public static <T> StreamCodec<ByteBuf, Discoveries<T>> streamCodec(ResourceKey<Registry<T>> kind) {
        return ResourceKey.streamCodec(kind).apply(ByteBufCodecs.list())
                .map(found -> new Discoveries<>(Set.copyOf(found)), discoveries -> List.copyOf(discoveries.found()));
    }

    public static <T> Discoveries<T> none() {
        return new Discoveries<>(Set.of());
    }

    public boolean has(ResourceKey<T> secret) {
        return found.contains(secret);
    }

    /** How many of those that exist are found. */
    public int countIn(Registry<T> all) {
        return (int) found.stream().filter(all::containsKey).count();
    }

    /**
     * Gives a player a secret, unless they already have it.
     *
     * @param message key of what they are told: its name, how many they found, and how many there are
     */
    public static <T> void find(ServerPlayer player, AttachmentType<Discoveries<T>> known, ResourceKey<T> secret,
            Component name, String message) {
        Discoveries<T> before = player.getData(known);
        if (before.has(secret)) {
            return;
        }
        Set<ResourceKey<T>> more = new HashSet<>(before.found());
        more.add(secret);
        Discoveries<T> now = new Discoveries<>(Set.copyOf(more));
        player.setData(known, now);
        Registry<T> all = player.registryAccess().registryOrThrow(secret.registryKey());
        player.sendSystemMessage(Component.translatable(message, name, now.countIn(all), all.size()));
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.4f);
    }
}
