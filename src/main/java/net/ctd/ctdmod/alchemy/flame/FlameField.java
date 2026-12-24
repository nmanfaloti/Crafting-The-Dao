package net.ctd.ctdmod.alchemy.flame;

import java.util.HashMap;
import java.util.Map;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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

        @Override
        default void launch(ServerPlayer player, Holder.Reference<AlchemyFlame> flame, float power) {
            FlameField field = new FlameField(CTDEntities.FLAME_FIELD.get(), player.level());
            field.ignite(player, flame, power);
            field.setPos(ground(player.serverLevel(), player.position(), field));
            player.level().addFreshEntity(field);
        }
    }

    /** How far under a place its ground is looked for, in blocks. */
    private static final double DROP = 6;

    /** Age of the field at the last blow each target took from it. */
    private final Map<Integer, Integer> struck = new HashMap<>();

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

    @Override
    protected boolean act(ServerLevel level, ServerPlayer owner) {
        return attack(Attack.class).filter(attack -> tickCount <= attack.duration()).map(attack -> {
            attack.burn(this, level, owner);
            return true;
        }).orElse(false);
    }

    /** Whether the target took no blow from this field in the last ticks. */
    boolean spared(LivingEntity target, int ticks) {
        Integer last = struck.get(target.getId());
        return last == null || tickCount - last >= ticks;
    }

    void strike(LivingEntity target, FlameHit hit, Vec3 from) {
        struck.put(target.getId(), tickCount);
        hit.strike(this, target, from);
    }
}
