package net.ctd.ctdmod.alchemy.flame;


import java.util.ArrayList;
import java.util.List;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.FlameFallPayload;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** An attack that stays on the ground where it was cast. What happens in it is told by its {@link Attack}. */
public class FlameField extends FlameEntity {
    /** An attack that burns in a field. */
    public interface Attack extends FlameAttack {
        /** Ticks it burns. */
        int duration();

        void burn(FlameField field, ServerLevel level, ServerPlayer owner);

        /** How hard it shakes the world at this age, 0 to 1; the rank of the flame makes it more or less. */
        default float violence(float age) {
            return 0;
        }

        /** How dark the sky gets at this age, 0 to 1. */
        default float gloom(float age) {
            return 0;
        }

        /** Where it happens when this player lets it go. */
        default Vec3 origin(ServerPlayer player, FlameField field) {
            return ground(player.serverLevel(), player.position(), field);
        }

        @Override
        default void launch(ServerPlayer player, Holder.Reference<AlchemyFlame> flame, float power) {
            FlameField field = new FlameField(CTDEntities.FLAME_FIELD.get(), player.level());
            field.ignite(player, flame, power);
            field.setPos(origin(player, field));
            field.setYRot(player.getYRot());
            player.level().addFreshEntity(field);
        }
    }

    /** How far under a place its ground is looked for, in blocks. */
    private static final double DROP = 6;

    /** Something on its way to a place. */
    private record Fall(int landing, Vec3 place) {
    }

    private final List<Fall> falls = new ArrayList<>();
    /** Blocks torn off the ground, that fly in it. */
    private final List<FallingBlockEntity> debris = new ArrayList<>();

    public FlameField(EntityType<? extends FlameField> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** The ground under this place, or the place itself above a chasm. */
    static Vec3 ground(ServerLevel level, Vec3 from, FlameEntity source) {
        Vec3 above = from.add(0, 0.5, 0);
        HitResult hit = level.clip(new ClipContext(above, above.subtract(0, DROP, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source));
        return hit.getType() == HitResult.Type.MISS ? from : hit.getLocation();
    }

    /** A blow at one moment, that dies down: 1 to 0. */
    static float blow(float age, float at, float length) {
        return age < at ? 0 : Math.max(0, 1 - (age - at) / length);
    }

    /** Sends something down to this place, for the clients to see; {@link #landed} tells when it is there. */
    void send(ServerLevel level, Vec3 place, int ticks) {
        falls.add(new Fall(tickCount + ticks, place));
        flame().ifPresent(flame -> CTDNetworking.sendNear(level, place, FlameFallPayload.RADIUS,
                new FlameFallPayload(position(), place, flame.key().location(), size(), ticks, random.nextInt(128))));
    }

    /** The places reached at this tick. */
    List<Vec3> landed() {
        List<Vec3> now = falls.stream().filter(fall -> fall.landing() <= tickCount).map(Fall::place).toList();
        falls.removeIf(fall -> fall.landing() <= tickCount);
        return now;
    }

    /** A place at random in this circle, a little above the ground. */
    Vec3 somewhere(float radius) {
        double angle = random.nextDouble() * Mth.TWO_PI;
        double far = radius * Math.sqrt(random.nextDouble());
        return position().add(Math.cos(angle) * far, 0.5, Math.sin(angle) * far);
    }

    void sound(SoundEvent sound, float volume, float pitch) {
        level().playSound(null, getX(), getY(), getZ(), sound, SoundSource.PLAYERS, volume, pitch);
    }

    List<FallingBlockEntity> debris() {
        debris.removeIf(Entity::isRemoved);
        return debris;
    }

    @Override
    public void remove(RemovalReason reason) {
        debris.forEach(Entity::discard);
        super.remove(reason);
    }

    @Override
    protected boolean act(ServerLevel level, ServerPlayer owner) {
        return attack(Attack.class).filter(attack -> tickCount <= attack.duration()).map(attack -> {
            attack.burn(this, level, owner);
            return true;
        }).orElse(false);
    }
}
