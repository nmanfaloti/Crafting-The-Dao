package net.ctd.ctdmod.formation.teleportation;

import java.util.Optional;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

/**
 * The first formation of a link, engraved on a Void Stone.
 *
 * @param center its centre
 * @param facing side where its rift will face
 * @param owner  who owned it, and so allowed the link
 */
public record VoidMark(GlobalPos center, Direction facing, UUID owner) {
    public static final Codec<VoidMark> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            GlobalPos.CODEC.fieldOf("center").forGetter(VoidMark::center),
            Direction.CODEC.fieldOf("facing").forGetter(VoidMark::facing),
            UUIDUtil.CODEC.fieldOf("owner").forGetter(VoidMark::owner)
    ).apply(instance, VoidMark::new));

    /** The engraved formation, if it is still there and still belongs to the same player. Loads its chunk if needed. */
    public Optional<FormationRunner> formation(MinecraftServer server) {
        ServerLevel level = server.getLevel(center.dimension());
        return level == null ? Optional.empty()
                : FormationCenter.runnerAt(level, center.pos()).filter(formation -> formation.isOwner(owner));
    }

    public static final StreamCodec<RegistryFriendlyByteBuf, VoidMark> STREAM_CODEC = StreamCodec.composite(
            GlobalPos.STREAM_CODEC, VoidMark::center,
            Direction.STREAM_CODEC, VoidMark::facing,
            UUIDUtil.STREAM_CODEC, VoidMark::owner,
            VoidMark::new);
}
