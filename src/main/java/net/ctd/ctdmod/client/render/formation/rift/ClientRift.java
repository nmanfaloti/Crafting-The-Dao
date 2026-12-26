package net.ctd.ctdmod.client.render.formation.rift;

import javax.annotation.Nullable;

import net.ctd.ctdmod.formation.teleportation.RiftBlockChanges;
import net.ctd.ctdmod.formation.teleportation.RiftPlane;
import net.ctd.ctdmod.formation.teleportation.RiftView;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;

/** A rift the player knows about: how far it is open, and what is seen through it. */
final class ClientRift {
    private static final float OPENING_TIME = 1000;
    private static final float CLOSING_TIME = 450;
    private static final float FLASH_TIME = 500;
    private static final float VIEW_TIME = 350;
    private static final int TICK_TIME = 50;

    private final RiftLook look;
    private final RiftPlane plane;
    private final RiftPlane other;
    // Times are in milliseconds
    private final long openedAt;
    private long closedAt = Long.MAX_VALUE;
    private long flashedAt;
    private long viewedAt = Long.MAX_VALUE;

    @Nullable
    private RiftView view;
    @Nullable
    private RiftWorld world;
    private final RiftMesh mesh = new RiftMesh();
    private final RiftActors actors = new RiftActors();
    @Nullable
    private RiftSky sky;

    /** @param other the rift on the other side; its position is only known once there is a view */
    ClientRift(RiftLook look, RiftPlane plane, RiftPlane other, int age) {
        this.look = look;
        this.plane = plane;
        this.other = other;
        this.openedAt = Util.getMillis() - (long) age * TICK_TIME;
    }

    RiftLook look() {
        return look;
    }

    RiftPlane plane() {
        return plane;
    }

    /** The rift on the other side. Only call it when {@link #isViewReady}. */
    RiftPlane other() {
        return new RiftPlane(view.center(), other.facing());
    }

    void setView(RiftView latest) {
        view = latest;
        mesh.markAll();
        if (world != null) {
            world.setView(latest);
        } else {
            world = new RiftWorld(latest, Minecraft.getInstance().level);
        }
        if (sky != null) {
            sky.close();
        }
        sky = new RiftSky(latest);
    }

    void change(RiftBlockChanges changes) {
        if (view == null) {
            return;
        }
        RiftView latest = changes.applyTo(view);
        view = latest;
        world.setLight(latest);
        changes.blocks().keySet().forEach(place -> {
            world.setBlock(latest, latest.positionOf(place));
            mesh.mark(place);
        });
        changes.blockData().keySet().forEach(place -> world.setBlock(latest, latest.positionOf(place)));
        for (int place : changes.litPlaces()) {
            mesh.mark(place);
        }
    }

    @Nullable
    RiftWorld world() {
        return world;
    }

    RiftActors actors() {
        return actors;
    }

    void tick(ClientLevel level) {
        if (world != null) {
            world.tick(level);
        }
    }

    /** Prepares what is needed to see through the rift. Called each frame while the player is close. */
    void prepareView(ClientLevel level) {
        if (view != null && mesh.update(view, level) && viewedAt == Long.MAX_VALUE) {
            viewedAt = Util.getMillis();
        }
    }

    boolean isViewReady() {
        return viewedAt != Long.MAX_VALUE;
    }

    RiftMesh mesh() {
        return mesh;
    }

    RiftSky sky() {
        return sky;
    }

    BlockPos viewOrigin() {
        return view.origin();
    }

    // ANIMATION

    void flash() {
        flashedAt = Util.getMillis();
    }

    void startClosing() {
        closedAt = Math.min(closedAt, Util.getMillis());
    }

    boolean isGone() {
        return Util.getMillis() - closedAt > CLOSING_TIME;
    }

    /** How wide it is, from 0 to 1. */
    float opening() {
        float left = 1 - progress(openedAt, OPENING_TIME);
        float closing = progress(closedAt, CLOSING_TIME);
        return (1 - left * left * left) * (1 - closing * closing);
    }

    /** How strong the light of the last passage still is, from 1 to 0. */
    float flashing() {
        return 1 - progress(flashedAt, FLASH_TIME);
    }

    /** How much the view replaces the whirl since it is ready, from 0 to 1. */
    float viewing() {
        return progress(viewedAt, VIEW_TIME);
    }

    private static float progress(long since, float duration) {
        long now = Util.getMillis();
        return now < since ? 0 : Mth.clamp((now - since) / duration, 0, 1);
    }

    /** Frees everything. */
    void close() {
        mesh.close();
        actors.close();
        if (world != null) {
            world.close();
            world = null;
        }
        if (sky != null) {
            sky.close();
        }
        sky = null;
        view = null;
    }
}
