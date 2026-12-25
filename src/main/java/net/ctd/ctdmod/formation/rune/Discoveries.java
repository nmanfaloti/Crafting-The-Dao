package net.ctd.ctdmod.formation.rune;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/** The secret combinations a player already had in one of their formations. */
public record Discoveries(Set<ResourceKey<RuneCombination>> found) {
    public static final Discoveries NONE = new Discoveries(Set.of());
    public static final Codec<Discoveries> CODEC = ResourceKey.codec(CTDRegistries.RUNE_COMBINATION).listOf()
            .xmap(found -> new Discoveries(Set.copyOf(found)), discoveries -> List.copyOf(discoveries.found()));
    public static final StreamCodec<ByteBuf, Discoveries> STREAM_CODEC =
            ResourceKey.streamCodec(CTDRegistries.RUNE_COMBINATION).apply(ByteBufCodecs.list())
                    .map(found -> new Discoveries(Set.copyOf(found)), discoveries -> List.copyOf(discoveries.found()));

    /** Those of a player. On the client, only of the one who plays there. */
    public static Discoveries of(Player player) {
        return player.getData(CTDAttachments.DISCOVERIES);
    }

    public boolean has(ResourceKey<RuneCombination> combination) {
        return found.contains(combination);
    }

    /** How many of the combinations that exist are found. */
    public int countIn(Registry<RuneCombination> combinations) {
        return (int) found.stream().filter(combinations::containsKey).count();
    }

    /** Gives its owner the combination a running formation has now, if they are online and did not have it. */
    public static void look(ActiveFormation formation) {
        formation.runes().combination().ifPresent(combination -> formation.onlineOwner()
                .filter(owner -> !of(owner).has(combination)).ifPresent(owner -> of(owner).add(owner, combination)));
    }

    private void add(ServerPlayer player, ResourceKey<RuneCombination> combination) {
        Set<ResourceKey<RuneCombination>> more = new HashSet<>(found);
        more.add(combination);
        Discoveries now = new Discoveries(Set.copyOf(more));
        player.setData(CTDAttachments.DISCOVERIES, now);
        Registry<RuneCombination> all = player.registryAccess().registryOrThrow(CTDRegistries.RUNE_COMBINATION);
        player.sendSystemMessage(Component.translatable("message.ctdmod.formation.combination_found",
                RuneCombination.displayName(combination), now.countIn(all), all.size()));
        player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.4f);
    }
}
