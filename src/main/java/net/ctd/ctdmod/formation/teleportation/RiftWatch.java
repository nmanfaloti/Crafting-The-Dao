package net.ctd.ctdmod.formation.teleportation;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;

import javax.annotation.Nullable;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.ints.IntSet;
import net.ctd.ctdmod.network.RiftBlocksPayload;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.lighting.LightEngine;
import net.neoforged.neoforge.network.PacketDistributor;

/** Shows the place around a rift, as it is now, to the players in front of the other rift. */
public final class RiftWatch {
    /** Ticks between two full checks, for what changes without a message. */
    private static final int CHECK_INTERVAL = 100;
    /** When a block changes, the light around is read this many ticks later. */
    private static final int LIGHT_DELAY = 2;
    /** How far a block can change the light. */
    private static final int LIGHT_REACH = LightEngine.MAX_LEVEL;
    /** Time of a tick given to the copy, in nanoseconds. */
    private static final long COPY_TIME = 400_000;
    /** Above this, sending everything again is shorter. */
    private static final int MAX_CHANGES = 512;

    private final ServerLevel level;
    private final BlockPos center;
    private final BlockPos shownAt;
    private final BoundingBox zone;
    private final BoundingBox checked;
    private final RiftEntityFeed entities;
    /** The players who have the view, and only need to know what changes. */
    private final Set<ServerPlayer> viewers = new HashSet<>();
    private final Set<BlockPos> changed = new HashSet<>();
    /** What the viewers have. */
    @Nullable
    private RiftView view;

    // Reading the place again
    @Nullable
    private RiftViewCapture capture;
    /** Finds in the background what a finished capture changes. */
    @Nullable
    private CompletableFuture<RiftBlockChanges> comparison;
    /** The places whose change was sent since the capture began, which may hold their old block. */
    private final IntSet sentSince = new IntOpenHashSet();
    /** Where blocks just changed the light. */
    @Nullable
    private BoundingBox relit;
    private int lightDelay;
    /** Where the light must be read again, once the game has computed it. */
    @Nullable
    private BoundingBox settling;
    private CompletableFuture<?> settled = CompletableFuture.completedFuture(null);
    private int nextCheck;

    /**
     * @param shownAt centre of the rift through which the place is seen
     * @param checked where something may change without a message, inside the zone of the view
     */
    public RiftWatch(ServerLevel level, BlockPos center, BlockPos shownAt, BoundingBox checked, int maxCreatures) {
        this.level = level;
        this.center = center;
        this.shownAt = shownAt;
        this.zone = RiftView.box(center);
        this.checked = checked;
        this.entities = new RiftEntityFeed(level, center, shownAt, maxCreatures);
    }

    public void onBlockChanged(ServerLevel where, BlockPos pos) {
        if (where == level && (view != null || capture != null) && zone.isInside(pos)) {
            changed.add(pos.immutable());
        }
    }

    /**
     * @param nearby   the players who must see it
     * @param sendView sends the whole view to a player
     */
    public void tick(Collection<ServerPlayer> nearby, BiConsumer<ServerPlayer, RiftView> sendView) {
        viewers.removeIf(player -> {
            boolean left = !nearby.contains(player);
            if (left) {
                entities.removeViewer(player);
            }
            return left;
        });
        if (nearby.isEmpty()) {
            clear();
            return;
        }
        sendChangedBlocks(sendView);
        readAgain(sendView);
        if (view == null) {
            return;
        }
        for (ServerPlayer player : nearby) {
            if (viewers.add(player)) {
                sendView.accept(player, view);
                entities.addViewer(player);
            }
        }
        entities.tick();
    }

    // BLOCKS

    private void sendChangedBlocks(BiConsumer<ServerPlayer, RiftView> sendView) {
        if (changed.isEmpty() || view == null) {
            return; // Without a view, they wait for the one in preparation
        }
        Int2ObjectMap<BlockState> blocks = new Int2ObjectOpenHashMap<>();
        Int2ObjectMap<CompoundTag> data = new Int2ObjectOpenHashMap<>();
        for (BlockPos pos : changed) {
            int place = view.indexOf(pos);
            BlockState old = view.blocks()[place];
            BlockState latest = level.getBlockState(pos);
            if (old != latest) {
                blocks.put(place, latest);
                if (LightEngine.hasDifferentLightProperties(level, pos, old, latest)) {
                    readLightAround(pos);
                }
            }
            CompoundTag tag = RiftViewCapture.dataOf(level.getBlockEntity(pos));
            if (tag != null && !tag.equals(view.blockData().get(place))) {
                data.put(place, tag);
            }
        }
        changed.clear();
        sentSince.addAll(blocks.keySet());
        sentSince.addAll(data.keySet());
        publish(new RiftBlockChanges(blocks, data), sendView);
    }

    private void publish(RiftBlockChanges changes, BiConsumer<ServerPlayer, RiftView> sendView) {
        if (changes.isEmpty()) {
            return;
        }
        view = changes.applyTo(view);
        if (changes.blocks().size() > MAX_CHANGES) {
            viewers.forEach(player -> sendView.accept(player, view));
        } else {
            viewers.forEach(player ->
                    PacketDistributor.sendToPlayer(player, new RiftBlocksPayload(shownAt, changes)));
        }
    }

    // READING AGAIN

    private void readLightAround(BlockPos pos) {
        BoundingBox around = new BoundingBox(pos).inflatedBy(LIGHT_REACH);
        if (relit == null) {
            relit = around;
            lightDelay = LIGHT_DELAY;
        } else {
            relit = BoundingBox.encapsulatingBoxes(List.of(relit, around)).orElseThrow();
        }
    }

    /** Reads the place little by little: whole the first time and sometimes later, or only where the light changed. */
    private void readAgain(BiConsumer<ServerPlayer, RiftView> sendView) {
        if (comparison != null) {
            if (comparison.isDone()) {
                RiftBlockChanges changes = comparison.join().without(sentSince);
                comparison = null;
                publish(changes, sendView);
            }
            return;
        }
        if (capture == null || view != null && capture.covers(checked)) {
            begin(); // Light does not wait for the end of a full check
        }
        if (capture == null || !capture.step(COPY_TIME)) {
            return;
        }
        RiftView latest = capture.result();
        capture = null;
        nextCheck = CHECK_INTERVAL;
        if (view == null) {
            view = latest;
        } else {
            RiftView old = view;
            comparison = CompletableFuture.supplyAsync(() -> RiftBlockChanges.between(old, latest),
                    Util.backgroundExecutor());
        }
    }

    private void begin() {
        if (relit != null && lightDelay-- <= 0 && settling == null) {
            settling = clip(relit);
            settled = level.getChunkSource().getLightEngine().waitForPendingTasks(
                    SectionPos.blockToSectionCoord(center.getX()), SectionPos.blockToSectionCoord(center.getZ()));
            relit = null;
        }
        if (settling != null && settled.isDone()) {
            capture = new RiftViewCapture(level, center, settling, view);
            settling = null;
            sentSince.clear();
        } else if (capture == null && nextCheck-- <= 0) {
            capture = new RiftViewCapture(level, center, view == null ? zone : checked, view);
            sentSince.clear();
        }
    }

    private BoundingBox clip(BoundingBox box) {
        return new BoundingBox(Math.max(box.minX(), zone.minX()), Math.max(box.minY(), zone.minY()),
                Math.max(box.minZ(), zone.minZ()), Math.min(box.maxX(), zone.maxX()),
                Math.min(box.maxY(), zone.maxY()), Math.min(box.maxZ(), zone.maxZ()));
    }

    /** Stops everything until someone looks again. */
    public void clear() {
        entities.clear();
        viewers.clear();
        changed.clear();
        view = null;
        capture = null;
        comparison = null;
        relit = null;
        settling = null;
        nextCheck = 0;
    }
}
