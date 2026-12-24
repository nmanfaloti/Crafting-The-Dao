package net.ctd.ctdmod.formation.concealment;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import it.unimi.dsi.fastutil.shorts.ShortOpenHashSet;
import it.unimi.dsi.fastutil.shorts.ShortSet;
import net.ctd.ctdmod.network.PlacedPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockDestructionPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundExplodePacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket;
import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSectionBlocksUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.payload.AuxiliaryLightDataPayload;

/**
 * Changes the messages of the game for the players from whom something is hidden. Every message with a place goes
 * through here just before it leaves, so that nothing real is ever sent, whatever made the message. The messages about
 * entities are stopped earlier, as the game then forgets the entity.
 */
public final class ConcealedMessages {
    private final ServerPlayer player;
    private final ServerLevel level;
    private final List<Concealment> hiding;

    private ConcealedMessages(ServerPlayer player, List<Concealment> hiding) {
        this.player = player;
        this.level = player.serverLevel();
        this.hiding = hiding;
    }

    /** What to send to a player instead of a message, or {@code null} for nothing. */
    @Nullable
    public static Packet<?> filter(ServerPlayer player, Packet<?> message) {
        if (Concealments.isEmpty() || !player.server.isSameThread()) {
            return message;
        }
        List<Concealment> hiding = Concealments.hidingFrom(player);
        Packet<?> seen = hiding.isEmpty() ? message : new ConcealedMessages(player, hiding).filter(message);
        return seen == null ? null : MuffledSounds.filter(player, seen);
    }

    @Nullable
    private Packet<?> filter(Packet<?> message) {
        return switch (message) {
            case ClientboundBundlePacket bundle -> filterAll(bundle);
            case ClientboundLevelChunkWithLightPacket chunk -> seenChunk(chunk);
            case ClientboundLightUpdatePacket light -> seenLight(light);
            case ClientboundSectionBlocksUpdatePacket blocks -> seenBlocks(blocks);
            case ClientboundBlockUpdatePacket block -> unlessHidden(message, block.getPos());
            case ClientboundBlockEntityDataPacket block -> unlessHidden(message, block.getPos());
            case ClientboundBlockEventPacket event -> unlessHidden(message, event.getPos());
            case ClientboundBlockDestructionPacket block -> unlessHidden(message, block.getPos());
            case ClientboundLevelEventPacket event ->
                    event.isGlobalEvent() ? message : unlessHidden(message, event.getPos());
            case ClientboundLevelParticlesPacket particles ->
                    unlessHidden(message, BlockPos.containing(particles.getX(), particles.getY(), particles.getZ()));
            case ClientboundSoundPacket sound ->
                    unlessHidden(message, BlockPos.containing(sound.getX(), sound.getY(), sound.getZ()));
            case ClientboundSoundEntityPacket sound -> unlessHidden(message, level.getEntity(sound.getId()));
            case ClientboundExplodePacket explosion -> seenExplosion(explosion);
            case ClientboundCustomPayloadPacket custom -> seenPayload(custom, custom.payload());
            default -> message;
        };
    }

    private boolean isHidden(BlockPos pos) {
        for (Concealment concealment : hiding) {
            if (concealment.zone().contains(pos)) {
                return true;
            }
        }
        return false;
    }

    @Nullable
    private Packet<?> unlessHidden(Packet<?> message, BlockPos pos) {
        return isHidden(pos) ? null : message;
    }

    @Nullable
    private Packet<?> unlessHidden(Packet<?> message, @Nullable Entity entity) {
        return entity != null && entity != player ? unlessHidden(message, entity.blockPosition()) : message;
    }

    @SuppressWarnings("unchecked")
    @Nullable
    private Packet<?> filterAll(ClientboundBundlePacket bundle) {
        List<Packet<? super ClientGamePacketListener>> kept = new ArrayList<>();
        for (Packet<? super ClientGamePacketListener> message : bundle.subPackets()) {
            Packet<?> seen = filter(message);
            if (seen != null) {
                kept.add((Packet<? super ClientGamePacketListener>) seen);
            }
        }
        return kept.isEmpty() ? null : new ClientboundBundlePacket(kept);
    }

    private boolean isLitDifferently(int chunkX, int chunkZ) {
        return hiding.stream().anyMatch(one -> one.zone().reaches(chunkX, chunkZ, FakeLight.REACH));
    }

    private Packet<?> seenChunk(ClientboundLevelChunkWithLightPacket message) {
        if (!isLitDifferently(message.getX(), message.getZ())) {
            return message;
        }
        LevelChunk chunk = level.getChunk(message.getX(), message.getZ());
        return new ClientboundLevelChunkWithLightPacket(Concealments.seenBy(player, chunk),
                new SeenLight(level, hiding), null, null);
    }

    private Packet<?> seenLight(ClientboundLightUpdatePacket message) {
        return !isLitDifferently(message.getX(), message.getZ()) ? message : new ClientboundLightUpdatePacket(
                new ChunkPos(message.getX(), message.getZ()), new SeenLight(level, hiding), null, null);
    }

    @Nullable
    private Packet<?> seenBlocks(ClientboundSectionBlocksUpdatePacket message) {
        ShortSet kept = new ShortOpenHashSet();
        List<BlockPos> all = new ArrayList<>();
        message.runUpdates((pos, state) -> {
            all.add(pos.immutable());
            if (!isHidden(pos)) {
                kept.add(SectionPos.sectionRelativePos(pos));
            }
        });
        if (kept.size() == all.size()) {
            return message;
        }
        if (kept.isEmpty()) {
            return null;
        }
        SectionPos section = SectionPos.of(all.getFirst());
        LevelChunk chunk = level.getChunk(section.x(), section.z());
        return new ClientboundSectionBlocksUpdatePacket(section, kept,
                chunk.getSection(chunk.getSectionIndexFromSectionY(section.y())));
    }

    /** Keeps the push of an explosion that is hidden, or the visible part of one that is not. */
    private Packet<?> seenExplosion(ClientboundExplodePacket message) {
        BlockPos center = BlockPos.containing(message.getX(), message.getY(), message.getZ());
        List<BlockPos> seen = message.getToBlow().stream().filter(pos -> !isHidden(pos)).toList();
        if (!isHidden(center) && seen.size() == message.getToBlow().size()) {
            return message;
        }
        Vec3 push = new Vec3(message.getKnockbackX(), message.getKnockbackY(), message.getKnockbackZ());
        if (isHidden(center)) {
            return new ClientboundSetEntityMotionPacket(player.getId(),
                    player.getKnownMovement().add(push));
        }
        return new ClientboundExplodePacket(message.getX(), message.getY(), message.getZ(), message.getPower(), seen,
                push, message.getBlockInteraction(), message.getSmallExplosionParticles(),
                message.getLargeExplosionParticles(), message.getExplosionSound());
    }

    @Nullable
    private Packet<?> seenPayload(Packet<?> message, CustomPacketPayload payload) {
        if (payload instanceof PlacedPayload placed) {
            return unlessHidden(message, placed.center());
        }
        if (payload instanceof AuxiliaryLightDataPayload lamps) {
            Map<BlockPos, Byte> seen = new HashMap<>(lamps.entries());
            seen.keySet().removeIf(this::isHidden);
            return new ClientboundCustomPayloadPacket(new AuxiliaryLightDataPayload(lamps.pos(), seen));
        }
        return message;
    }
}
