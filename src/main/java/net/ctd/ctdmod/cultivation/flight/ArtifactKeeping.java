package net.ctd.ctdmod.cultivation.flight;

import java.util.Optional;
import java.util.UUID;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.data.CTDAttachments;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Puts a flying artifact in the world, takes it back and calls it, from any distance. Each player has one there at most. */
public final class ArtifactKeeping {
    /** A mount farther than this, in blocks, comes from this far; nearer where the world is not loaded so far. */
    private static final int COMES_FROM = 64;
    private static final int NEARER = 16;
    private static final double ABOVE = 8;

    private ArtifactKeeping() {
    }

    public static Optional<PlacedArtifact> placed(ServerPlayer owner) {
        return owner.getExistingData(CTDAttachments.PLACED_ARTIFACT);
    }

    /** Whether this is the likeness of what they have placed. */
    static boolean isTrue(ServerPlayer owner, FlyingMount mount) {
        return placed(owner).filter(placed -> placed.mount().equals(mount.getUUID())).isPresent();
    }

    /** Takes one item from this stack, which is theirs. The one they had placed comes back to them. */
    public static FlyingMount place(ServerPlayer owner, ItemStack stack, Vec3 at) {
        ItemStack artifact = stack.split(1);
        store(owner);
        FlyingMount mount = appear(owner, artifact, at);
        sound(mount, 1.3f);
        return mount;
    }

    private static FlyingMount appear(ServerPlayer owner, ItemStack artifact, Vec3 at) {
        FlyingMount mount = new FlyingMount(owner, artifact, at);
        owner.setData(CTDAttachments.PLACED_ARTIFACT, new PlacedArtifact(mount.getUUID(), artifact.copy()));
        owner.serverLevel().addFreshEntity(mount);
        return mount;
    }

    /** Back into their inventory, wherever it is. Tells whether there was one. */
    public static boolean store(ServerPlayer owner) {
        PlacedArtifact placed = placed(owner).orElse(null);
        if (placed == null) {
            return false;
        }
        FlyingMount mount = find(owner, placed.mount());
        if (mount != null) {
            mount.ejectPassengers();
            mount.discard();
        }
        owner.removeData(CTDAttachments.PLACED_ARTIFACT);
        owner.getInventory().placeItemBackInInventory(placed.stack().copy());
        sound(owner, 0.8f);
        return true;
    }

    /** Makes it fly to them. Tells whether there was one. */
    public static boolean call(ServerPlayer owner) {
        PlacedArtifact placed = placed(owner).orElse(null);
        if (placed == null) {
            return false;
        }
        FlyingMount mount = find(owner, placed.mount());
        if (mount == null || mount.level() != owner.level() || mount.distanceTo(owner) > COMES_FROM) {
            if (mount != null) {
                mount.discard();
            }
            // one in a place that is not loaded goes away when it is
            mount = appear(owner, placed.stack().copy(), farFrom(owner));
        }
        mount.comeBack();
        sound(owner, 1.3f);
        return true;
    }

    /** Ahead of them, for them to see it come. The whole way back is loaded, or it would be lost on it. */
    private static Vec3 farFrom(ServerPlayer owner) {
        Vec3 ahead = Vec3.directionFromRotation(0, owner.getYRot());
        Vec3 from = owner.position();
        for (int far = NEARER; far <= COMES_FROM; far += NEARER) {
            Vec3 at = owner.position().add(ahead.scale(far)).add(0, ABOVE, 0);
            if (!owner.serverLevel().isPositionEntityTicking(BlockPos.containing(at))) {
                break;
            }
            from = at;
        }
        return from;
    }

    @Nullable
    private static FlyingMount find(ServerPlayer owner, UUID id) {
        for (ServerLevel level : owner.server.getAllLevels()) {
            if (level.getEntity(id) instanceof FlyingMount mount) {
                return mount;
            }
        }
        return null;
    }

    private static void sound(Entity at, float pitch) {
        at.level().playSound(null, at.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.8f, pitch);
    }
}
