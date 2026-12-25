package net.ctd.ctdmod.formation.trap;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.SafePlace;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundAnimatePacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A monster that is not in the world: only one player is told about it. It runs at them without hurting them, and
 * vanishes at the first hit.
 */
public final class FakeMonster {
    /** What it can look like. */
    private static final TagKey<EntityType<?>> KINDS = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "seen_in_mist"));
    /** By network id, to find the one a player hits. */
    private static final Map<Integer, FakeMonster> SEEN = new HashMap<>();

    /** It appears between this share of the sight of the player and its limit. */
    private static final double CLOSEST = 0.6;
    private static final int TRIES = 8;
    private static final int[] HEIGHTS = {0, 1, -1, 2, -2};
    /** Ticks between two moves, each one sent to the player. */
    private static final int MOVE_INTERVAL = 2;
    /** Ticks between two looks at what is under it while it stands still. */
    private static final int GROUND_INTERVAL = 10;
    // Its moves, in blocks per tick
    private static final double SPEED = 0.17;
    private static final double GRAVITY = 0.08;
    private static final double JUMP = 0.42;
    private static final double ATTACK_DISTANCE = 1.6;
    private static final int ATTACK_INTERVAL = 20;
    private static final double PROJECTILE_ROOM = 0.3;
    /** Farther than this out of the sight of the player, another one takes its place. */
    static final double LOST_DISTANCE = 6;

    private final ServerPlayer victim;
    private final Mob body;
    private final ServerEntity messages;
    private boolean destroyed;
    private boolean attacking;

    private FakeMonster(ServerLevel level, ServerPlayer victim, Mob body) {
        this.victim = victim;
        this.body = body;
        messages = new ServerEntity(level, body, 1, true, victim.connection::send);
        messages.addPairing(victim);
        SEEN.put(body.getId(), this);
    }

    /** Makes one appear near a player, if there is room for it. */
    static Optional<FakeMonster> appear(ServerLevel level, ServerPlayer victim, float sight) {
        Mob body = BuiltInRegistries.ENTITY_TYPE.getRandomElementOf(KINDS, level.getRandom()).map(Holder::value)
                .map(type -> type.create(level)).filter(Mob.class::isInstance).map(Mob.class::cast).orElse(null);
        if (body == null) {
            return Optional.empty();
        }
        for (int i = 0; i < TRIES; i++) {
            double angle = level.getRandom().nextDouble() * Mth.TWO_PI;
            double distance = sight * Mth.lerp(level.getRandom().nextDouble(), CLOSEST, 1);
            for (int height : HEIGHTS) {
                Vec3 place = new Vec3(victim.getX() + distance * Math.cos(angle), victim.getBlockY() + height,
                        victim.getZ() + distance * Math.sin(angle));
                if (SafePlace.isFree(level, body.getDimensions(body.getPose()).makeBoundingBox(place))) {
                    body.moveTo(place);
                    body.setSilent(true);
                    body.setInvulnerable(true);
                    body.setShiftKeyDown(true); // Its steps change nothing in the world
                    return Optional.of(new FakeMonster(level, victim, body));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Moves it.
     *
     * @param haste       its speed, 1 being the normal one
     * @param projectiles those of the player around
     */
    void tick(ServerLevel level, float haste, List<Projectile> projectiles) {
        attacking = false;
        if (++body.tickCount % MOVE_INTERVAL == 0) {
            act(level, haste);
        }
        if (!projectiles.isEmpty()) {
            AABB reach = body.getBoundingBox().inflate(PROJECTILE_ROOM);
            destroyed |= projectiles.stream().anyMatch(projectile -> reach.intersects(projectile.getBoundingBox()));
        }
    }

    private void act(ServerLevel level, float haste) {
        Vec3 way = victim.position().subtract(body.position());
        double distance = way.horizontalDistance();
        float yaw = (float) Math.toDegrees(Mth.atan2(way.z, way.x)) - 90;
        attacking = distance <= ATTACK_DISTANCE && body.tickCount % ATTACK_INTERVAL == 0;
        if (attacking) {
            victim.connection.send(new ClientboundAnimatePacket(body, ClientboundAnimatePacket.SWING_MAIN_HAND));
        }
        if (distance <= ATTACK_DISTANCE && yaw == body.getYRot() && body.onGround()
                && body.getDeltaMovement().equals(Vec3.ZERO) && body.tickCount % GROUND_INTERVAL != 0) {
            return; // Nothing changed since the last time
        }
        body.setYRot(yaw);
        body.setYHeadRot(yaw);
        double fall = body.onGround() ? 0 : body.getDeltaMovement().y;
        double speed = SPEED * haste;
        if (distance > ATTACK_DISTANCE) {
            boolean blocked = body.horizontalCollision && body.onGround();
            body.setDeltaMovement(way.x / distance * speed, blocked ? JUMP : fall - GRAVITY, way.z / distance * speed);
        } else {
            body.setDeltaMovement(0, fall - GRAVITY, 0);
        }
        move(level);
        messages.sendChanges();
    }

    /** The full move of the game is slow, and only useful against a wall or in something else than air. */
    private void move(ServerLevel level) {
        Vec3 speed = body.getDeltaMovement();
        if (body.onGround() && speed.x == 0 && speed.z == 0 && body.tickCount % GROUND_INTERVAL != 0) {
            body.setDeltaMovement(Vec3.ZERO);
            return;
        }
        Vec3 wanted = new Vec3(speed.x * MOVE_INTERVAL, 0, speed.z * MOVE_INTERVAL);
        for (int i = 0; i < MOVE_INTERVAL; i++) {
            wanted = wanted.add(0, speed.y - i * GRAVITY, 0);
        }
        Vec3 last = speed.add(0, (1 - MOVE_INTERVAL) * GRAVITY, 0);
        body.setDeltaMovement(last);
        if (body.getInBlockState().isAir()) {
            Vec3 free = Entity.collideBoundingBox(body, wanted, body.getBoundingBox(), level, List.of());
            if (free.x == wanted.x && free.z == wanted.z) {
                body.setPos(body.position().add(free));
                body.horizontalCollision = false;
                boolean stopped = free.y != wanted.y;
                if (body.onGround() != (stopped && wanted.y < 0)) {
                    body.setOnGround(!body.onGround()); // Slow, as it looks for the block below
                }
                body.setDeltaMovement(last.x, stopped ? 0 : last.y, last.z);
                return;
            }
        }
        body.resetFallDistance(); // It never damages the farmland
        body.move(MoverType.SELF, wanted);
    }

    /** Whether it attacked in its last tick. */
    boolean isAttacking() {
        return attacking;
    }

    boolean isDestroyed() {
        return destroyed;
    }

    boolean isLost(float sight) {
        return !body.position().closerThan(victim.position(), sight + LOST_DISTANCE);
    }

    void vanish(ServerLevel level) {
        SEEN.remove(body.getId());
        messages.removePairing(victim);
        level.sendParticles(victim, ParticleTypes.POOF, false, body.getX(), body.getY(0.5), body.getZ(), 12, 0.3, 0.5,
                0.3, 0.02);
    }

    /** Called when a player hits an entity the server may not know. */
    public static void onHit(ServerPlayer player, int id) {
        FakeMonster monster = SEEN.get(id);
        if (monster != null && monster.victim == player
                && player.canInteractWithEntity(monster.body.getBoundingBox(), 1)) {
            monster.destroyed = true;
        }
    }
}
