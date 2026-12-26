package net.ctd.ctdmod.skill.effect;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.FlameTargets;
import net.ctd.ctdmod.combat.Defence;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Incoming;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.formation.effect.ShieldProjectileHandler;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SoulBannerItem;
import net.ctd.ctdmod.skill.SoulStore;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** The banner of a player and the souls that are out of it. On the server only. */
public final class SoulRelease {
    private static final Map<ServerPlayer, SoulRelease> ALL = new WeakHashMap<>();
    private static final ResourceKey<DamageType> DAMAGE = InnerBlast.damage("soul_strike");
    /** Where the left hand plants the pole: to the left and ahead, in blocks. */
    private static final double ASIDE = 0.8;
    private static final double AHEAD = 0.35;
    /** How far down the ground may be. */
    private static final double DEEP = 3;
    /** The cloth hangs turned this much from where they look, in degrees, not to hide it. */
    private static final float TURNED = -75;
    /** The middle of the cloth, above the ground. */
    private static final double CLOTH = 1.6;
    /** Ticks between two looks around. */
    private static final int LOOK = 4;
    /** Who has been chosen may go this much farther, in blocks. */
    private static final double ROOM = 4;
    /** How far aside of its middle a soul still touches. */
    private static final double WIDE = 0.35;
    /** Ticks before one that was dodged can touch the same one again. */
    private static final int AGAIN = 10;
    /** How it leaves the cloth: up, and around. */
    private static final double UP = 0.28;
    private static final double AROUND = 0.16;
    /** They come from all over the cloth, this far from its middle. */
    private static final double SPREAD = 0.4;
    /** Between two of them, in radians: they never line up. */
    private static final double GOLDEN = 2.4;
    /** Around the banner, those with nobody to hunt: how far, how much higher than the cloth, and how fast, in radians per tick. */
    private static final double CIRCLE = 1.6;
    private static final double OVER = 0.9;
    private static final double SPIN = 0.12;
    /** One that comes back: its speed at the end, in blocks per tick, and in how many ticks it would arrive. */
    private static final double GENTLE = 0.22;
    private static final double SLOWS = 7;
    /** None comes back for longer than this, in ticks. */
    private static final int LONGEST = 80;

    private final ServerPlayer owner;
    private final PlantedBanner banner;
    private final List<Soul> souls = new ArrayList<>();
    /** Once planted. */
    @Nullable
    private SoulBanner effect;
    @Nullable
    private Runnable serves;
    private List<LivingEntity> foes = List.of();
    private int age;

    /** One of them. */
    private static final class Soul {
        private final LooseSoul body;
        private final ResourceLocation kind;
        private final int number;
        private Vec3 speed;
        @Nullable
        private LivingEntity target;
        /** When it was dodged, and by whom. */
        @Nullable
        private Entity missed;
        private int missedAt;
        /** Ticks out, then in its state. */
        private int since;

        private Soul(LooseSoul body, ResourceLocation kind, int number, Vec3 speed) {
            this.body = body;
            this.kind = kind;
            this.number = number;
            this.speed = speed;
        }

        private void become(LooseSoul.State state) {
            body.become(state);
            target = null;
            since = 0;
        }
    }

    /** Someone a soul may choose. */
    private record Prey(LivingEntity foe, int hunters, double distance) {
        private static final Comparator<Prey> ORDER = Comparator.comparingInt(Prey::hunters).thenComparingDouble(Prey::distance);
    }

    private SoulRelease(ServerPlayer owner, PlantedBanner banner) {
        this.owner = owner;
        this.banner = banner;
    }

    // ------------------------------------------------------------------ the banner

    /** In both hands, until {@link #plant}. Souls that are already out go on. */
    static void raise(ServerPlayer owner) {
        int kept = SoulBannerItem.carried(owner, souls -> souls.count() > 0).map(SoulBannerItem::store).map(SoulStore::count).orElse(0);
        SoulRelease release = new SoulRelease(owner, PlantedBanner.of(owner, kept));
        SoulRelease before = ALL.put(owner, release);
        if (before != null) {
            release.souls.addAll(before.souls);
            release.effect = before.effect;
            release.serves = before.serves;
            before.banner.leave();
        }
        owner.level().addFreshEntity(release.banner);
        release.sound(owner.position(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), 1, 0.6f);
    }

    /** The gesture ended: whatever was not planted goes away. */
    static void lower(ServerPlayer owner) {
        SoulRelease release = ALL.get(owner);
        if (release != null && release.banner.state() == PlantedBanner.State.RAISED) {
            release.banner.discard();
            if (release.souls.isEmpty()) {
                ALL.remove(owner);
            }
        }
    }

    /** It enters the ground, is theirs from now on, and lets its souls go. */
    static void plant(ServerPlayer owner, SoulBanner effect, int rank) {
        SoulRelease release = ALL.get(owner);
        ItemStack item = SoulBannerItem.carried(owner, souls -> souls.count() > 0).orElse(null);
        if (release == null || item == null) {
            lower(owner);
            return;
        }
        SoulStore kept = SoulBannerItem.store(item).boundTo(owner);
        List<ResourceLocation> called = kept.first(effect.released(rank));
        kept = kept.without(called);
        SoulBannerItem.store(item, kept);
        release.effect = effect;
        release.serves = SkillCaster.of(owner).served();
        release.banner.tell(kept.count());
        release.banner.plant(release.ground(), owner.getYRot() + TURNED);
        Vec3 cloth = release.cloth();
        for (int i = 0; i < called.size(); i++) {
            LooseSoul body = LooseSoul.of(owner, LooseSoul.State.HUNTS, cloth.add(Math.cos(i * GOLDEN) * SPREAD, SPREAD * (2.0 * i / called.size() - 1), Math.sin(i * GOLDEN) * SPREAD));
            release.souls.add(new Soul(body, called.get(i), i, new Vec3(Math.cos(i * GOLDEN) * AROUND, UP, Math.sin(i * GOLDEN) * AROUND)));
            owner.level().addFreshEntity(body);
        }
        release.sound(cloth, SoundEvents.WARDEN_HEARTBEAT, 1.5f, 0.7f);
        release.sound(cloth, SoundEvents.SOUL_ESCAPE.value(), 2, 0.7f);
        release.sound(release.banner.position(), SoundEvents.TRIDENT_HIT_GROUND, 1, 0.6f);
    }

    /** Beside its owner, where nothing is in the way. */
    private Vec3 ground() {
        Vec3 ahead = Vec3.directionFromRotation(0, owner.getYRot());
        Vec3 left = Vec3.directionFromRotation(0, owner.getYRot() - 90);
        Vec3 eyes = owner.getEyePosition();
        Vec3 beside = eyes.add(left.scale(ASIDE)).add(ahead.scale(AHEAD));
        if (clip(eyes, beside).getType() != HitResult.Type.MISS) {
            beside = eyes;
        }
        BlockHitResult floor = clip(beside, beside.subtract(0, owner.getEyeHeight() + DEEP, 0));
        return floor.getType() == HitResult.Type.MISS ? new Vec3(beside.x, owner.getY(), beside.z) : floor.getLocation();
    }

    private BlockHitResult clip(Vec3 from, Vec3 to) {
        return owner.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
    }

    private Vec3 cloth() {
        return (banner.isRemoved() ? owner.position() : banner.position()).add(0, CLOTH, 0);
    }

    /** Whether a banner still belongs to someone. */
    static boolean holds(PlantedBanner body) {
        return body.level().getEntity(body.owner()) instanceof ServerPlayer owner && ALL.containsKey(owner) && ALL.get(owner).banner == body;
    }

    /** Whether a soul still belongs to a release. */
    static boolean moves(LooseSoul body) {
        return body.level().getEntity(body.owner()) instanceof ServerPlayer owner && ALL.containsKey(owner)
                && ALL.get(owner).souls.stream().anyMatch(soul -> soul.body == body);
    }

    // ------------------------------------------------------------------ time

    /** All that did not touch anyone is in the banner again, at once. */
    static void end(ServerPlayer owner) {
        SoulRelease release = ALL.remove(owner);
        if (release != null) {
            for (Soul soul : release.souls) {
                if (soul.body.state() != LooseSoul.State.SPENT) {
                    release.giveBack(soul);
                }
                soul.body.discard();
            }
            release.banner.discard();
        }
    }

    public static void tick(ServerPlayer owner) {
        SoulRelease release = ALL.isEmpty() ? null : ALL.get(owner);
        if (release != null && release.effect != null) {
            release.advance();
            if (release.souls.isEmpty() && release.banner.state() != PlantedBanner.State.RAISED) {
                ALL.remove(owner);
                release.banner.leave();
            }
        }
    }

    private void advance() {
        if (age++ % LOOK == 0) {
            foes = souls.stream().allMatch(soul -> soul.body.state() != LooseSoul.State.HUNTS) ? List.of() : around();
        }
        for (Soul soul : List.copyOf(souls)) {
            if (soul.body.isRemoved() || !move(soul)) {
                soul.body.discard();
                souls.remove(soul);
            }
        }
    }

    private List<LivingEntity> around() {
        return owner.level().getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(effect.range()),
                other -> FlameTargets.isFoe(owner, other) && other.closerThan(owner, effect.range()));
    }

    /** Tells whether it is still out. */
    private boolean move(Soul soul) {
        soul.since++;
        Vec3 from = soul.body.position();
        switch (soul.body.state()) {
            case HUNTS -> {
                if (soul.since > effect.life()) {
                    soul.become(LooseSoul.State.RETURNS);
                } else if (soul.since > effect.flight().rise()) {
                    if (!isGood(soul.target)) {
                        soul.target = age % LOOK == 1 ? choose(soul) : null;
                    }
                    steer(soul, soul.target == null ? circle(soul) : soul.target.getBoundingBox().getCenter());
                }
                Vec3 to = from.add(soul.speed);
                // as anything that flies, it does not enter a formation that repels
                soul.body.setPos(ShieldProjectileHandler.stop(owner.level(), from, to).orElse(to));
                strike(soul, from);
            }
            case RETURNS -> {
                Vec3 left = cloth().subtract(from);
                // slower as it comes near
                double speed = Mth.clamp(left.length() / SLOWS, GENTLE, effect.flight().speed());
                if (left.length() <= 2 * GENTLE || soul.since > LONGEST) {
                    giveBack(soul);
                    return false;
                }
                soul.speed = soul.speed.lerp(left.normalize().scale(speed), effect.flight().steer());
                soul.body.setPos(from.add(soul.speed));
            }
            default -> {
                soul.body.setPos(from.add(soul.speed));
                return soul.since < LooseSoul.FADING;
            }
        }
        return true;
    }

    private void steer(Soul soul, Vec3 to) {
        Vec3 left = to.subtract(soul.body.position());
        Vec3 wanted = left.lengthSqr() < 1e-6 ? Vec3.ZERO : left.normalize().scale(Math.min(effect.flight().speed(), left.length()));
        // always through who it hunts, never up to them only
        soul.speed = soul.speed.lerp(soul.target != null ? left.normalize().scale(effect.flight().speed()) : wanted, effect.flight().steer());
    }

    /** Around the banner, each at its place. */
    private Vec3 circle(Soul soul) {
        double angle = soul.number * GOLDEN + soul.since * SPIN;
        return cloth().add(Math.cos(angle) * CIRCLE, OVER, Math.sin(angle) * CIRCLE);
    }

    // ------------------------------------------------------------------ whom they hunt

    private boolean isGood(@Nullable LivingEntity target) {
        return target != null && target.isAlive() && target.level() == owner.level() && target.closerThan(owner, effect.range() + ROOM);
    }

    /** The one that the fewest of the others hunt, then the nearest. Its owner or itself must see them. */
    @Nullable
    private LivingEntity choose(Soul soul) {
        return foes.stream().filter(foe -> isGood(foe) && !(foe == soul.missed && age - soul.missedAt < AGAIN))
                .map(foe -> new Prey(foe, hunters(foe), foe.distanceToSqr(soul.body)))
                .filter(prey -> prey.hunters < effect.together()).sorted(Prey.ORDER).map(Prey::foe)
                .filter(foe -> owner.hasLineOfSight(foe) || clip(soul.body.position(), foe.getBoundingBox().getCenter()).getType() == HitResult.Type.MISS)
                .findFirst().orElse(null);
    }

    private int hunters(LivingEntity foe) {
        int hunters = 0;
        for (Soul soul : souls) {
            if (soul.target == foe) {
                hunters++;
            }
        }
        return hunters;
    }

    // ------------------------------------------------------------------ what they do

    private void strike(Soul soul, Vec3 from) {
        LivingEntity target = soul.target;
        if (target == null) {
            return;
        }
        AABB box = target.getBoundingBox().inflate(WIDE);
        if (!box.contains(from) && box.clip(from, soul.body.position()).isEmpty()) {
            return;
        }
        Fighter fighter = Fighter.of(target);
        Defence.Outcome outcome = fighter == null ? Defence.Outcome.RECEIVED
                : Defence.receive(fighter, new Incoming(owner, from, Signal.NONE, 0, true, true));
        if (outcome == Defence.Outcome.DODGED) {
            soul.missed = target;
            soul.missedAt = age;
            soul.target = null;
            return;
        }
        soul.become(LooseSoul.State.SPENT);
        if (outcome == Defence.Outcome.DEFLECTED) {
            return;
        }
        owner.setLastHurtMob(target);
        InnerBlast.hurt(owner, target, DAMAGE, effect.damage() * (outcome == Defence.Outcome.GUARDED ? fighter.rules().guard().damage() : 1));
        sound(target.position(), SoundEvents.VEX_HURT, 0.7f, 0.6f);
        if (serves != null) {
            serves.run();
            serves = null;
        }
    }

    /** It is in the banner again, if its owner still carries one that has room. */
    private void giveBack(Soul soul) {
        int capacity = effect.keeper().capacity();
        SoulBannerItem.carried(owner, kept -> kept.owner().isPresent() && kept.count() < capacity).ifPresent(item -> {
            SoulStore kept = SoulBannerItem.store(item).with(soul.kind, 1, capacity);
            SoulBannerItem.store(item, kept);
            banner.tell(kept.count());
        });
    }

    private void sound(Vec3 at, SoundEvent sound, float volume, float pitch) {
        owner.level().playSound(null, at.x, at.y, at.z, sound, owner.getSoundSource(), volume, pitch);
    }

    @EventBusSubscriber(modid = CTDMod.MODID)
    static final class Owners {
        private Owners() {
        }

        @SubscribeEvent
        static void onTick(PlayerTickEvent.Post event) {
            if (event.getEntity() instanceof ServerPlayer owner) {
                tick(owner);
            }
        }

        @SubscribeEvent
        static void onLeave(PlayerEvent.PlayerLoggedOutEvent event) {
            leave(event.getEntity());
        }

        @SubscribeEvent
        static void onChangeDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
            leave(event.getEntity());
        }

        private static void leave(Entity entity) {
            if (!ALL.isEmpty() && entity instanceof ServerPlayer owner) {
                end(owner);
            }
        }
    }
}
