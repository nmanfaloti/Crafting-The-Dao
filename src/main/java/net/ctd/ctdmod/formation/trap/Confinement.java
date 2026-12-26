package net.ctd.ctdmod.formation.trap;

import java.util.Optional;

import javax.annotation.Nullable;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.ZoneForm;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The invisible walls around a prisoner of a {@link PrisonEffect}. Only this entity collides with them, on the server
 * and for a player on their own client too, so that they feel like real ones.
 *
 * @param radius from the block of the core to the last blocks inside
 */
public record Confinement(BlockPos core, int radius, int height) {
    public static final StreamCodec<RegistryFriendlyByteBuf, Confinement> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, Confinement::core,
            ByteBufCodecs.VAR_INT, Confinement::radius,
            ByteBufCodecs.VAR_INT, Confinement::height,
            Confinement::new);

    /** The walls are this much inside the zone, for who touches them to still be in it. */
    private static final double MARGIN = 0.01;
    /** This close to a wall is touching it. */
    private static final double CONTACT = 0.05;

    /** The last walls that were asked for: a prisoner asks for the same ones at each step. */
    @Nullable
    private static volatile Walls lastWalls;

    private record Walls(Confinement of, float width, float height, VoxelShape shape) {
        boolean fit(Confinement confinement, Entity entity) {
            return width == entity.getBbWidth() && height == entity.getBbHeight() && of.equals(confinement);
        }
    }

    /** The walls that hold an entity or one of its riders. */
    public static Optional<Confinement> around(Entity entity) {
        Optional<Confinement> own = entity.getExistingData(CTDAttachments.CONFINEMENT);
        if (own.isPresent() || !entity.isVehicle()) {
            return own;
        }
        return ridersOf(entity);
    }

    private static Optional<Confinement> ridersOf(Entity vehicle) {
        for (Entity rider : vehicle.getIndirectPassengers()) {
            Optional<Confinement> confinement = rider.getExistingData(CTDAttachments.CONFINEMENT);
            if (confinement.isPresent()) {
                return confinement;
            }
        }
        return Optional.empty();
    }

    /** The running formation that holds an entity, on the server. */
    static Optional<ActiveFormation> holding(Entity entity) {
        return entity.getExistingData(CTDAttachments.CONFINEMENT)
                .flatMap(confinement -> FormationCenter.runnerAt(entity.level(), confinement.core()))
                .filter(formation -> formation.isActive() && formation.formation().effect() instanceof PrisonEffect)
                .map(ActiveFormation.class::cast);
    }

    private AABB zone() {
        return new FormationShape(core, radius, height, ZoneForm.SQUARE, 0).bounds();
    }

    /** Whether an entity touches the sides or the top, and not only the ground. */
    boolean isTouchedBy(Entity entity) {
        AABB room = zone();
        double contact = MARGIN + CONTACT;
        return entity.getX() <= room.minX + contact || entity.getX() >= room.maxX - contact
                || entity.getZ() <= room.minZ + contact || entity.getZ() >= room.maxZ - contact
                || entity.getY() >= room.maxY - contact;
    }

    /**
     * What an entity collides with. The walls stop its position and not its sides, so that it never starts inside
     * them.
     */
    public VoxelShape wallsFor(Entity entity) {
        Walls known = lastWalls;
        if (known == null || !known.fit(this, entity)) {
            known = new Walls(this, entity.getBbWidth(), entity.getBbHeight(), wallsFor(entity.getBbWidth(), entity.getBbHeight()));
            lastWalls = known;
        }
        return known.shape;
    }

    private VoxelShape wallsFor(float width, float height) {
        double half = width / 2;
        AABB zone = zone();
        AABB room = new AABB(zone.minX - half + MARGIN, zone.minY, zone.minZ - half + MARGIN,
                zone.maxX + half - MARGIN, zone.maxY + height - MARGIN, zone.maxZ + half - MARGIN);
        return Shapes.join(Shapes.INFINITY, Shapes.create(room), BooleanOp.ONLY_FIRST);
    }
}
