package net.ctd.ctdmod.alchemy.flame;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.minecraft.core.Holder;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A small creature of fire that hunts the enemies near its owner, or near the place where it was let loose. */
public class FlameSpirit extends FlameEntity {
    private static final EntityDataAccessor<Integer> RANK = SynchedEntityData.defineId(FlameSpirit.class, EntityDataSerializers.INT);
    /** It gives a prey up this much farther than where it would have noticed it. */
    private static final double STUBBORN = 1.3;
    /** Seconds of a round when it has no prey. */
    private static final float ROUND = 5;
    /** Ticks the vanilla movement packets are smoothed over. */
    private static final int SMOOTH = 3;

    private Vec3 home = Vec3.ZERO;
    private LivingEntity prey;
    private int rest;

    private int steps;
    private Vec3 place = Vec3.ZERO;
    private float yaw;

    public FlameSpirit(EntityType<? extends FlameSpirit> type, Level level) {
        super(type, level);
    }

    static void release(ServerPlayer owner, Holder.Reference<AlchemyFlame> flame, FlameAttacks.Spirits attack, float power, int rank, int count) {
        FlameSpirit spirit = new FlameSpirit(CTDEntities.FLAME_SPIRIT.get(), owner.level());
        spirit.ignite(owner, flame, power);
        spirit.entityData.set(RANK, rank);
        spirit.home = owner.position();
        float angle = Mth.TWO_PI * rank / count - owner.getYRot() * Mth.DEG_TO_RAD;
        Vec3 out = new Vec3(Mth.sin(angle), 0, Mth.cos(angle));
        spirit.setPos(owner.position().add(out.scale(0.6)).add(0, attack.kind().height(), 0));
        spirit.setDeltaMovement(out.scale(attack.speed()));
        spirit.face(out);
        owner.level().addFreshEntity(spirit);
    }

    /** Its number among those let loose together. */
    public int rank() {
        return entityData.get(RANK);
    }

    public SpiritKind kind() {
        return attack(FlameAttacks.Spirits.class).map(FlameAttacks.Spirits::kind).orElse(SpiritKind.BUTTERFLY);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && steps > 0) {
            lerpPositionAndRotationStep(steps, place.x, place.y, place.z, yaw, 0);
            steps--;
        }
    }

    // HUNT

    @Override
    protected boolean act(ServerLevel level, ServerPlayer owner) {
        FlameAttacks.Spirits attack = attack(FlameAttacks.Spirits.class).orElse(null);
        if (attack == null || tickCount > attack.duration()) {
            return false;
        }
        Vec3 centre = attack.following() ? owner.position() : home;
        double radius = attack.radius() * size();
        if (attack.kind().piercing()) {
            pierce(owner, attack, centre, radius);
            return true;
        }
        if (prey != null && (!FlameTargets.isFoe(owner, prey) || prey.position().distanceTo(centre) > radius * STUBBORN)) {
            prey = null;
        }
        if (prey == null) {
            List<LivingEntity> foes = FlameTargets.around(this, owner, centre, radius);
            prey = foes.isEmpty() ? null : foes.get(rank() % foes.size());       // they share the preys
        }
        rest--;
        Vec3 goal = prey != null && rest <= 0 ? prey.getBoundingBox().getCenter() : round(centre, radius, attack.kind());
        if (prey != null && rest <= 0 && getBoundingBox().inflate(attack.kind().reach() * size()).intersects(prey.getBoundingBox())
                && prey.invulnerableTime <= prey.invulnerableDuration / 2) {
            attack.hit().strike(this, prey, position());
            rest = attack.rest();
        }
        walk(goal, attack);
        return true;
    }

    /** Goes for the nearest enemy it has left in peace for a while, and strikes whatever is on its way. */
    private void pierce(ServerPlayer owner, FlameAttacks.Spirits attack, Vec3 centre, double radius) {
        List<LivingEntity> foes = new ArrayList<>(FlameTargets.around(this, owner, centre, radius));
        foes.removeIf(foe -> !spared(foe, attack.rest()));
        for (LivingEntity foe : List.copyOf(foes)) {
            if (getBoundingBox().inflate(attack.kind().reach() * size()).intersects(foe.getBoundingBox())) {
                strike(foe, attack.hit(), position());
                foes.remove(foe);
            }
        }
        walk(foes.stream().min(Comparator.comparingDouble(this::distanceToSqr)).map(foe -> foe.getBoundingBox().getCenter())
                .orElseGet(() -> round(centre, radius, attack.kind())), attack);
    }

    /** Where it should be on its round. */
    private Vec3 round(Vec3 centre, double radius, SpiritKind kind) {
        float angle = Mth.TWO_PI * (tickCount / (ROUND * 20) + rank() * 0.382f);
        double far = radius * (0.35 + 0.25 * (rank() % 3) / 2.0);
        return centre.add(Mth.sin(angle) * far, kind.height() + kind.sway() * Mth.sin(tickCount * 0.2f + rank()), Mth.cos(angle) * far);
    }

    private void walk(Vec3 goal, FlameAttacks.Spirits attack) {
        SpiritKind kind = attack.kind();
        Vec3 way = goal.subtract(getBoundingBox().getCenter());
        if (kind.onGround()) {
            way = way.multiply(1, 0, 1);
        }
        Vec3 wished = way.length() < 0.2 ? Vec3.ZERO : way.normalize().scale(Math.min(attack.speed(), way.length()));
        Vec3 step = getDeltaMovement().multiply(1, kind.onGround() ? 0 : 1, 1).lerp(wished, kind.agility());
        if (kind.onGround()) {
            double fall = getDeltaMovement().y - kind.gravity();
            boolean leaps = onGround() && (horizontalCollision || prey != null && rest <= 0 && way.length() < kind.leapFrom());
            step = step.add(0, leaps ? kind.leap() : fall, 0);
        }
        setDeltaMovement(step);
        noPhysics = !kind.onGround();
        move(MoverType.SELF, step);
        setDeltaMovement(kind.onGround() && onGround() ? step.multiply(1, 0, 1) : step);
        face(step);
    }

    private void face(Vec3 step) {
        if (step.horizontalDistanceSqr() > 1e-3) {
            setYRot((float) Math.toDegrees(Mth.atan2(-step.x, step.z)));
        }
    }

    @Override
    public float maxUpStep() {
        return 1.1f;
    }

    // SYNC

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(RANK, 0);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int count) {
        place = new Vec3(x, y, z);
        yaw = yRot;
        steps = SMOOTH;
    }
}
