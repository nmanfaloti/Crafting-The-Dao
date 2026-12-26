package net.ctd.ctdmod.skill.effect;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;

import com.mojang.datafixers.util.Pair;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.CombatQi;
import net.ctd.ctdmod.combat.Defence;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Signal;
import net.ctd.ctdmod.combat.action.StrikeAction;
import net.ctd.ctdmod.combat.style.StrikeProfile;
import net.ctd.ctdmod.formation.effect.ShieldProjectileHandler;
import net.ctd.ctdmod.mixin.AttackStrengthAccessor;
import net.ctd.ctdmod.mixin.LivingEntityAccessor;
import net.ctd.ctdmod.skill.LockedSlot;
import net.ctd.ctdmod.skill.SkillCaster;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/** One flight of the weapon of a player, from their hand and back to it. On the server only. */
public final class SwordFlight {
    private static final Map<ServerPlayer, SwordFlight> ALL = new WeakHashMap<>();
    private static final int SECOND = 20;
    /** It needs this much room to turn, in blocks: farther away, it is its owner who left. */
    private static final double ROOM = 6;
    /** This near, it has reached it. */
    private static final double REACHED = 1;
    /** How far over or under its middle it still touches, however wide it is. */
    private static final double TALL = 0.4;
    /** From a block that is looked at to where it goes. */
    private static final double OFF = 0.6;
    /** How far those of Qi keep from the other; nearer than this to what they aim at, they close in on it. */
    private static final double APART = 1.4;
    private static final double CLOSE = 7;
    /** From the eyes to the hand that takes it: to the right, and down. */
    private static final double ASIDE = 0.4;
    private static final double HAND = 0.4;
    private static final double GRAVITY = 0.08;
    /** It never comes back for longer than this, in ticks. */
    private static final int LONGEST = 80;

    private final ServerPlayer owner;
    private final GuidedSword effect;
    private final FlyingWeapon weapon;
    private final FlightAim aim;
    private final int slot;
    private final ItemStack item;
    /** Share of the usual cost that they pay, at their rank. */
    private final float paid;
    @Nullable
    private Runnable serves;
    private final List<Flown> swords = new ArrayList<>();
    private int age;

    /** One of them. */
    private static final class Flown {
        private final FlyingSword body;
        /** To the right of what is aimed at, in blocks. */
        private final double aside;
        /** Where it goes: a direction. */
        private Vec3 way;
        /** It went through what it aimed at, and goes straight on. */
        private boolean past;
        /** Those it touched, and when. */
        private final Map<Entity, Integer> touched = new HashMap<>();
        /** Ticks in its state. */
        private int since;
        private boolean harmless;

        private Flown(FlyingSword body, double aside, Vec3 way) {
            this.body = body;
            this.aside = aside;
            this.way = way;
        }

        private void become(FlyingSword.State state) {
            body.become(state);
            since = 0;
        }
    }

    private SwordFlight(ServerPlayer owner, GuidedSword effect, FlyingWeapon weapon) {
        this.owner = owner;
        this.effect = effect;
        this.weapon = weapon;
        aim = new FlightAim(owner, effect.aim(), effect.range());
        slot = owner.getInventory().selected;
        item = owner.getMainHandItem();
        paid = SkillCaster.of(owner).paid();
        serves = SkillCaster.of(owner).served();
    }

    static void begin(ServerPlayer owner, GuidedSword effect, FlyingWeapon weapon, int rank) {
        end(owner);
        SwordFlight flight = new SwordFlight(owner, effect, weapon);
        ALL.put(owner, flight);
        flight.launch(false, 0);
        for (int i = 0; i < effect.swordsOfQi(rank); i++) {
            flight.launch(true, i % 2 == 0 ? APART : -APART);
        }
        LockedSlot.set(owner, flight.slot);
        flight.sound(owner.getEyePosition(), SoundEvents.TRIDENT_THROW.value(), 0.8f, 1.3f);
    }

    private void launch(boolean ofQi, double aside) {
        Vec3 ahead = owner.getLookAngle();
        Vec3 at = owner.getEyePosition().add(right().scale(weapon.launch().aside() + aside)).add(0, weapon.launch().above(), 0);
        BlockHitResult wall = owner.level().clip(new ClipContext(owner.getEyePosition(), at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner));
        FlyingSword body = FlyingSword.of(owner, item, ofQi, wall.getType() == HitResult.Type.MISS ? at : owner.getEyePosition());
        Flown sword = new Flown(body, aside, ahead.add(0, weapon.launch().rise(), 0).normalize());
        turn(body, sword.way);
        swords.add(sword);
        owner.level().addFreshEntity(body);
    }

    private Vec3 right() {
        return Vec3.directionFromRotation(0, owner.getYRot() + 90);
    }

    /** Whether a sword still belongs to a flight. */
    static boolean moves(FlyingSword body) {
        return body.level().getEntity(body.owner()) instanceof ServerPlayer owner && ALL.containsKey(owner)
                && ALL.get(owner).swords.stream().anyMatch(sword -> sword.body == body);
    }

    /** The hand calls it: it comes straight back and strikes on its way. */
    static void call(ServerPlayer owner) {
        SwordFlight flight = ALL.get(owner);
        if (flight != null) {
            flight.back(FlyingSword.State.CALLED);
        }
    }

    private void back(FlyingSword.State how) {
        for (Flown sword : swords) {
            if (sword.body.state() == FlyingSword.State.FLIES) {
                sword.become(how);
                sword.touched.clear();
                sword.body.noPhysics = true;
            }
        }
        sound(swords.getFirst().body.position(), SoundEvents.TRIDENT_RETURN, 0.8f, 1.2f);
    }

    /** It is in the hand again, wherever it was. */
    private static void end(ServerPlayer owner) {
        SwordFlight flight = ALL.remove(owner);
        if (flight != null) {
            flight.swords.forEach(sword -> sword.body.discard());
            LockedSlot.set(owner, LockedSlot.NONE);
        }
    }

    // ------------------------------------------------------------------ time

    public static void tick(ServerPlayer owner) {
        SwordFlight flight = ALL.isEmpty() ? null : ALL.get(owner);
        if (flight != null && !flight.goesOn()) {
            end(owner);
        }
    }

    private boolean goesOn() {
        Flown first = swords.getFirst();
        // whatever took the item from its place, there is no more than one of it
        if (item.isEmpty() || owner.getInventory().getItem(slot) != item || first.body.isRemoved() || first.body.level() != owner.level()) {
            return false;
        }
        age++;
        if (first.body.state() == FlyingSword.State.FLIES
                && (age % SECOND == 0 && !drain() || !owner.closerThan(first.body, effect.range() + ROOM))) {
            back(FlyingSword.State.RETURNS);
        }
        if (first.body.state() == FlyingSword.State.FLIES) {
            aim.tick();
            first.body.follows(aim.target());
        }
        for (Flown sword : List.copyOf(swords)) {
            if (!move(sword)) {
                if (sword == first) {
                    sound(owner.position(), SoundEvents.ARMOR_EQUIP_CHAIN.value(), 0.9f, 1.4f);
                    return false;
                }
                sword.body.discard();
                swords.remove(sword);
            }
        }
        return !item.isEmpty();
    }

    private boolean drain() {
        if (!CombatQi.canPay(owner, effect.drain() * paid)) {
            return false;
        }
        CombatQi.spend(owner, effect.drain() * paid);
        return true;
    }

    /** The place its owner looks at, near enough for it to turn there. */
    private Vec3 looked() {
        return aim.seen() instanceof BlockHitResult wall && wall.getType() != HitResult.Type.MISS
                ? wall.getLocation().add(Vec3.atLowerCornerOf(wall.getDirection().getNormal()).scale(OFF)) : owner.getEyePosition().add(owner.getLookAngle().scale(effect.range()));
    }

    /** Tells whether it still flies. */
    private boolean move(Flown sword) {
        sword.since++;
        FlyingSword body = sword.body;
        Vec3 from = body.position();
        switch (body.state()) {
            case FLIES -> {
                Vec3 there = aim.target() == null ? looked() : aim.meets(from, weapon.flight().fast());
                fly(sword, there.add(right().scale(sword.aside * Math.min(1, there.distanceTo(from) / CLOSE))));
                // as anything that flies, it does not enter a formation that repels
                ShieldProjectileHandler.stop(owner.level(), from, body.position()).ifPresent(body::setPos);
                strike(sword, from);
            }
            case FALLS -> {
                body.move(MoverType.SELF, new Vec3(0, -GRAVITY * sword.since, 0));
                if (sword.since >= effect.fallen()) {
                    sword.become(FlyingSword.State.RETURNS);
                    body.noPhysics = true;
                }
            }
            default -> {
                Vec3 hand = owner.getEyePosition().subtract(0, HAND, 0).add(right().scale(ASIDE));
                Vec3 left = hand.subtract(from);
                if (left.length() <= effect.back() || sword.since > LONGEST) {
                    return false;
                }
                sword.way = left.normalize();
                body.setPos(from.add(sword.way.scale(effect.back())));
                turn(body, sword.way);
                sword.harmless |= ShieldProjectileHandler.stop(owner.level(), from, body.position()).isPresent();
                strike(sword, from);
            }
        }
        return true;
    }

    /** Straight ahead it is fast; it turns as it can, slowly. */
    private void fly(Flown sword, Vec3 aim) {
        FlyingWeapon.Flight flight = weapon.flight();
        Vec3 left = aim.subtract(sword.body.position());
        double far = left.length();
        sword.past = far < REACHED || sword.past && far < flight.past() && owner.closerThan(sword.body, effect.range());
        double off = far < 1e-4 ? 0 : Math.acos(Mth.clamp(left.dot(sword.way) / far, -1, 1));
        if (!sword.past && off > 1e-4) {
            sword.way = towards(sword.way, left.scale(1 / far), off, Math.min(off, flight.turn() * Mth.DEG_TO_RAD));
        }
        double straight = sword.past ? 1 : Mth.clamp(1 - off / Mth.HALF_PI, 0, 1);
        sword.body.move(MoverType.SELF, sword.way.scale(Mth.lerp(straight, flight.slow(), flight.fast())));
        turn(sword.body, sword.way);
    }

    /** From a direction to another one that is {@code off} away, by {@code turn}. */
    private static Vec3 towards(Vec3 from, Vec3 to, double off, double turn) {
        Vec3 aside = to.subtract(from.scale(from.dot(to)));
        if (aside.lengthSqr() < 1e-8) {
            // right behind: any way around will do, the one over it is the shortest to see
            aside = Math.abs(from.y) < 0.9 ? new Vec3(0, 1, 0).subtract(from.scale(from.y)) : new Vec3(1, 0, 0).subtract(from.scale(from.x));
        }
        return off <= turn ? to : from.scale(Math.cos(turn)).add(aside.normalize().scale(Math.sin(turn))).normalize();
    }

    private static void turn(FlyingSword body, Vec3 way) {
        body.setYRot((float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90);
        body.setXRot((float) (-Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG));
    }

    // ------------------------------------------------------------------ blows

    /** Touches those it went through in this tick: whom it is after, and the enemies on its way. */
    private void strike(Flown sword, Vec3 from) {
        if (sword.harmless) {
            return;
        }
        Vec3 to = sword.body.position();
        float wide = weapon.pass().wide();
        for (LivingEntity target : owner.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(wide, TALL, wide),
                other -> other.isAlive() && (other == aim.target() || Blows.mayHit(owner, other) && !FlightAim.isSpared(owner, other)))) {
            AABB box = target.getBoundingBox().inflate(wide, TALL, wide);
            Integer last = sword.touched.get(target);
            if (last != null && age - last < weapon.pass().again() || !box.contains(from) && box.clip(from, to).isEmpty() || isHidden(from, target)) {
                continue;
            }
            sword.touched.put(target, age);
            if (!touch(sword, target)) {
                return;
            }
        }
    }

    /** Whether a wall is between them, or the side of a formation that repels. */
    private boolean isHidden(Vec3 from, LivingEntity target) {
        return ShieldProjectileHandler.stop(owner.level(), from, target.getBoundingBox().getCenter()).isPresent() || owner.level().clip(new ClipContext(from, target.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, owner)).getType() != HitResult.Type.MISS;
    }

    /** Tells whether it goes on. */
    private boolean touch(Flown sword, LivingEntity target) {
        float force = weapon.pass().force() * (sword.body.isOfQi() ? effect.share() : 1);
        StrikeProfile pass = new StrikeProfile("strike_1", 1, 1, 1, 1, Pair.of(0f, 0f), 0, 1, 0, 0, weapon.pass().posture(), 0, 0, force, List.of(), Optional.empty());
        Defence.Outcome[] outcome = {null};
        inHand(() -> outcome[0] = Blows.shoot(Fighter.of(owner), new StrikeAction(pass, Signal.NONE, StrikeAction.Hold.NONE, 1, 0).flying(1, 1), target));
        if (outcome[0] == Defence.Outcome.DEFLECTED) {
            fall(sword);
            return false;
        }
        sword.body.passes();
        if (outcome[0] != Defence.Outcome.DODGED && serves != null) {
            serves.run();
            serves = null;
        }
        return true;
    }

    /** One of Qi goes away; the other falls, and those of Qi with it. */
    private void fall(Flown sword) {
        if (sword.body.isOfQi()) {
            sword.body.discard();
            swords.remove(sword);
            return;
        }
        swords.stream().filter(other -> other != sword).forEach(other -> other.body.discard());
        swords.removeIf(other -> other != sword);
        sword.become(FlyingSword.State.FALLS);
        sword.harmless = true;
    }

    /** Does this as if they held it: its damage, its enchantments and its flame are those of a blow of their own, but their arm does not tire. */
    private void inHand(Runnable blow) {
        int selected = owner.getInventory().selected;
        int rested = ((AttackStrengthAccessor) owner).ctdmod$attackStrengthTicker();
        boolean sprints = owner.isSprinting();
        ItemStack held = owner.getMainHandItem();
        LockedSlot lock = (LockedSlot) owner.getInventory();
        weigh(held, false);
        lock.ctdmod$lockSlot(LockedSlot.NONE);
        owner.getInventory().selected = slot;
        ItemStack before = item.copy();
        weigh(item, true);
        owner.setSprinting(false);
        try {
            blow.run();
        } finally {
            weigh(before, false);
            owner.getInventory().selected = selected;
            lock.ctdmod$lockSlot(slot);
            weigh(held, true);
            owner.setSprinting(sprints);
            ((LivingEntityAccessor) owner).ctdmod$setAttackStrengthTicker(rested);
        }
    }

    /** What an item changes in who holds it. */
    private void weigh(ItemStack stack, boolean holds) {
        stack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            var changed = owner.getAttributes().getInstance(attribute);
            if (changed != null) {
                changed.removeModifier(modifier.id());
                if (holds) {
                    changed.addTransientModifier(modifier);
                }
            }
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

        /** Before what they carry falls. */
        @SubscribeEvent(priority = EventPriority.HIGHEST)
        static void onDeath(LivingDeathEvent event) {
            leave(event.getEntity());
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

        /** Nothing takes its place in the hand. */
        @SubscribeEvent
        static void onSwap(LivingSwapItemsEvent.Hands event) {
            if (event.getEntity() instanceof ServerPlayer owner && LockedSlot.isInHand(owner)) {
                event.setCanceled(true);
            }
        }
    }
}
