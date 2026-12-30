package net.ctd.ctdmod.gametest;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.IntStream;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDSeasons;
import net.ctd.ctdmod.cultivation.CultivationGains;
import net.ctd.ctdmod.cultivation.flight.ArtifactFlight;
import net.ctd.ctdmod.cultivation.flight.ArtifactKeeping;
import net.ctd.ctdmod.cultivation.flight.FlyingArtifact;
import net.ctd.ctdmod.cultivation.flight.FlyingMount;
import net.ctd.ctdmod.cultivation.flight.Handling;
import net.ctd.ctdmod.cultivation.flight.RealmFlight;
import net.ctd.ctdmod.cultivation.flight.Steering;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.formation.effect.Grounding;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.skill.PlayerSkills;
import net.ctd.ctdmod.skill.Seal;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillKnowledge;
import net.ctd.ctdmod.tribulation.EpreuveTribulation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A simulated player does not tick: the tests tell that a tick has passed. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class FlightGameTests {
    /** What the game takes for a speed of flight in creative, and how fast it is in blocks per second. */
    private static final float USUAL = 0.05f;
    private static final float CREATIVE = 10.92f;
    private static final float SPENT = 1.25f;
    private static final int SECOND = 20;

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    private static void same(GameTestHelper h, double wanted, double got, String what) {
        check(h, Math.abs(wanted - got) < .02, what + ": " + got + " instead of " + wanted);
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, int realm) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        p.removeData(CTDAttachments.RESERVE_MANQUANTE);
        p.setPos(h.absolutePos(new BlockPos(1, 2, 1)).getCenter());
        p.setOnGround(false);
        p.getInventory().add(new ItemStack(Items.IRON_SWORD));
        CultivationUtil.setNiveau(p, CultivationGains.firstStep(realm));
        return p;
    }

    private static ItemStack sword(ItemGrade grade) {
        return GradedItemStack.createFromStack(CTDItems.FLYING_SWORD.stack(), grade.level()).getStack();
    }

    private static void ticks(ServerPlayer p, int count) {
        for (int i = 0; i < count; i++) {
            // the flight has its own tick in it
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(p));
        }
    }

    private static int swords(ServerPlayer p) {
        return p.getInventory().countItem(CTDItems.FLYING_SWORD.get());
    }

    private static List<FlyingMount> mounts(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(FlyingMount.class, p.getBoundingBox().inflate(6), mount -> !mount.isRemoved());
    }

    /** Puts their first sword before them. */
    private static FlyingMount place(ServerPlayer p) {
        ItemStack stack = p.getInventory().items.stream().filter(one -> one.is(CTDItems.FLYING_SWORD.get())).findFirst().orElseThrow();
        return ArtifactKeeping.place(p, stack, p.position());
    }

    /** A test that ends takes away all that is in its place, even what only flies through it: what goes far goes above. */
    private static void overTheOthers(ServerPlayer p) {
        p.setPos(p.position().add(0, 40, 0));
    }

    /** Stone, and the mount just above it. */
    private static void nearGround(GameTestHelper h, FlyingMount mount) {
        floor(h);
        mount.setPos(mount.getX(), h.absolutePos(new BlockPos(1, 1, 1)).getY() + .1, mount.getZ());
    }

    private static void floor(GameTestHelper h) {
        BlockPos.betweenClosed(0, 0, 0, 2, 0, 2).forEach(at -> h.setBlock(at, Blocks.STONE));
    }

    /** Someone in the air on a sword. */
    private static ServerPlayer rider(GameTestHelper h, int realm, ItemGrade grade) {
        ServerPlayer p = player(h, realm);
        p.getInventory().add(sword(grade));
        ArtifactFlight.toggle(p);
        check(h, ArtifactFlight.isRiding(p) && swords(p) == 0, "on the sword, that left the inventory");
        return p;
    }

    private static double speed(ServerPlayer p, float usual) {
        return RealmFlight.speed(p, usual) / USUAL * CREATIVE;
    }

    @GameTest(template = "empty")
    public static void speedDependsOnGradeAndRealm(GameTestHelper h) {
        double[][] wanted = {{8, 11, 15, 20}, {10.56, 14.52, 19.8, 26.4}, {14.4, 19.8, 27, 36}};
        int[] realms = {4, 8, 14};
        for (int i = 0; i < realms.length; i++) {
            ServerPlayer p = player(h, realms[i]);
            for (ItemGrade grade : ItemGrade.values()) {
                ItemStack sword = sword(grade);
                same(h, wanted[i][grade.level() - 1], FlyingArtifact.of(p.registryAccess(), sword).orElseThrow().speed(sword, p), grade + " at realm " + realms[i]);
            }
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ how it is steered

    /** A divine sword at realm 8, told what to do for some ticks. */
    private static final class Pilot {
        private final Handling handling;
        private final double fastest;
        private final float turn;
        private final Steering steering = new Steering(0);
        private Vec3 now = Vec3.ZERO;

        private Pilot(GameTestHelper h, ItemGrade grade) {
            ServerPlayer p = player(h, 8);
            ItemStack sword = sword(grade);
            FlyingArtifact artifact = FlyingArtifact.of(p.registryAccess(), sword).orElseThrow();
            handling = artifact.handling();
            fastest = artifact.speed(sword, p) / SECOND;
            turn = handling.turn().get(grade) / SECOND;
        }

        private Pilot fly(int ticks, float yaw, float pitch, float ahead) {
            for (int i = 0; i < ticks; i++) {
                now = steering.next(handling, now, fastest, turn, new Steering.Wish(yaw, pitch, ahead, 0, 0));
            }
            return this;
        }

        private double share() {
            return now.length() / fastest;
        }
    }

    @GameTest(template = "empty")
    public static void swordComesRoundAtItsOwnPace(GameTestHelper h) {
        float before = 0;
        for (ItemGrade grade : ItemGrade.values()) {
            Pilot pilot = new Pilot(h, grade);
            pilot.fly(100, 0, 0, 1);
            float heading = pilot.steering.heading();
            for (int i = 0; i < 10; i++) {
                pilot.fly(1, 170, 0, 1);
                check(h, pilot.steering.heading() - heading <= pilot.turn + 1.0e-3, grade + " turned faster than it can");
                heading = pilot.steering.heading();
            }
            check(h, heading > before, grade + " turns more than the grade below: " + heading);
            before = heading;
            pilot.fly(100, 170, 0, 1);
            check(h, Math.abs(pilot.steering.heading() - 170) < 1, grade + " ends where its rider looks: " + pilot.steering.heading());
            check(h, pilot.now.normalize().dot(Vec3.directionFromRotation(0, 170)) > .999, grade + " goes where it points");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void speedComesAndGoes(GameTestHelper h) {
        Pilot pilot = new Pilot(h, ItemGrade.DIVINE);
        double soon = pilot.fly(10, 0, 0, 1).share();
        check(h, soon > .3 && soon < .7, "it takes its time to go fast: " + soon);
        same(h, 1, pilot.fly(120, 0, 5, 1).share(), "its whole speed, straight");
        same(h, 0, pilot.now.y, "level, looking almost ahead");
        for (int i = 1; i <= 40; i++) {
            pilot.fly(1, 11 * i, 0, 1);
        }
        double turned = pilot.share();
        check(h, turned > .5 && turned < .75, "a tight turn slows it down: " + turned);
        pilot.fly(120, 0, 0, 1);
        double slides = pilot.fly(20, 0, 0, 0).share();
        pilot.fly(120, 0, 0, 1);
        double braked = pilot.fly(20, 0, 0, -1).share();
        check(h, slides > .25 && braked < .12, "it slides, and brakes: " + slides + ", " + braked);
        pilot.fly(100, 0, 0, -1);
        check(h, pilot.now.z < 0, "then goes backwards");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void divesFastAndClimbsSlowly(GameTestHelper h) {
        Pilot dives = new Pilot(h, ItemGrade.DIVINE).fly(200, 0, 45, 1);
        check(h, dives.share() > 1.2 && dives.now.y < -.5 * dives.fastest, "diving: " + dives.share());
        Pilot climbs = new Pilot(h, ItemGrade.DIVINE).fly(200, 0, -45, 1);
        check(h, climbs.share() < .9 && climbs.now.y > .4 * climbs.fastest, "climbing: " + climbs.share());
        same(h, 0, new Pilot(h, ItemGrade.DIVINE).fly(60, 0, 60, 0).now.y, "looking down without going ahead");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void realmFlightIsFastAndFree(GameTestHelper h) {
        ServerPlayer low = player(h, 7);
        ticks(low, 1);
        check(h, !low.mayFly(), "no flight before realm 8");
        ServerPlayer p = player(h, 8);
        ticks(p, 1);
        check(h, p.mayFly() && !p.getAbilities().flying, "may fly at realm 8, once they jump twice");
        p.getAbilities().flying = true;
        float qi = ReserveQi.valeur(p);
        ticks(p, 3 * SECOND);
        check(h, ReserveQi.valeur(p) >= qi, "it costs nothing");
        check(h, Fighter.canFight(p), "and one can fight");
        same(h, CREATIVE, speed(p, USUAL), "speed at realm 8");
        same(h, 2 * CREATIVE, speed(p, 2 * USUAL), "sprinting");
        CultivationUtil.setNiveau(p, CultivationGains.firstStep(14));
        same(h, 1.3 * CREATIVE, speed(p, USUAL), "speed at realm 14");
        CultivationUtil.setNiveau(p, CultivationGains.firstStep(7));
        ticks(p, 1);
        check(h, !p.getAbilities().flying && !p.mayFly(), "comes down in a realm too low");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nobodyFliesDuringATribulation(GameTestHelper h) {
        ServerPlayer p = player(h, 8);
        ticks(p, 1);
        p.getAbilities().flying = true;
        EpreuveTribulation.commencer(p, 9);
        // its own lightning would be told to a client that is not there
        RealmFlight.update(p);
        check(h, !p.getAbilities().flying && !p.mayFly(), "comes down");
        ServerPlayer rider = player(h, 5);
        rider.getInventory().add(sword(ItemGrade.MORTAL));
        EpreuveTribulation.commencer(rider, 6);
        ArtifactFlight.toggle(rider);
        check(h, !ArtifactFlight.isRiding(rider) && swords(rider) == 1, "nor takes off");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void creativeKeepsItsOwnFlight(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        p.setGameMode(GameType.CREATIVE);
        p.getAbilities().flying = true;
        ticks(p, 2);
        check(h, p.mayFly() && p.getAbilities().flying, "still flies");
        same(h, CREATIVE, speed(p, USUAL), "at the usual speed");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void whoMayRide(GameTestHelper h) {
        ServerPlayer low = player(h, 3);
        low.getInventory().add(sword(ItemGrade.DIVINE));
        ArtifactFlight.toggle(low);
        check(h, !ArtifactFlight.isRiding(low) && swords(low) == 1, "refused under realm 4, and not placed for nothing");
        check(h, !ArtifactFlight.ride(low, place(low)), "one may place it, not ride it");
        ServerPlayer bare = player(h, 4);
        ArtifactFlight.toggle(bare);
        check(h, !ArtifactFlight.isRiding(bare), "refused without an artifact");
        ServerPlayer empty = player(h, 4);
        empty.getInventory().add(sword(ItemGrade.MORTAL));
        empty.setData(CTDAttachments.RESERVE_MANQUANTE, ReserveQi.max(empty));
        ArtifactFlight.toggle(empty);
        check(h, !ArtifactFlight.isRiding(empty), "refused without Qi");
        ServerPlayer sealed = player(h, 4);
        sealed.getInventory().add(sword(ItemGrade.MORTAL));
        Seal.put(sealed, 100);
        ArtifactFlight.toggle(sealed);
        check(h, !ArtifactFlight.isRiding(sealed), "refused while sealed");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theBestArtifactIsTaken(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        for (ItemGrade grade : List.of(ItemGrade.EARTHLY, ItemGrade.HEAVENLY, ItemGrade.MORTAL)) {
            p.getInventory().add(sword(grade));
        }
        ArtifactFlight.toggle(p);
        check(h, p.getVehicle() instanceof FlyingMount mount && GradedItemStack.getGradeFromStack(mount.artifact()) == ItemGrade.HEAVENLY.level(), "the heavenly one");
        check(h, swords(p) == 2, "the others stay");
        ArtifactFlight.toggle(p);
        check(h, !p.isPassenger() && swords(p) == 3 && mounts(p).isEmpty(), "down, and put away");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void placedRiddenAndTakenBack(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        ItemStack named = sword(ItemGrade.EARTHLY);
        named.set(DataComponents.CUSTOM_NAME, Component.literal("Vent"));
        p.getInventory().add(named.copy());
        FlyingMount mount = place(p);
        check(h, swords(p) == 0 && mounts(p).size() == 1, "in the world, and no more in the inventory");
        ServerPlayer thief = player(h, 14);
        mount.interact(thief, InteractionHand.MAIN_HAND);
        thief.setShiftKeyDown(true);
        mount.interact(thief, InteractionHand.MAIN_HAND);
        check(h, !thief.isPassenger() && swords(thief) == 0 && !mount.isRemoved(), "of no use to someone else");
        check(h, !mount.hurt(p.damageSources().genericKill(), 1000) && !mount.isRemoved(), "unbreakable");
        mount.interact(p, InteractionHand.MAIN_HAND);
        check(h, p.getVehicle() == mount, "ridden by its owner");
        p.stopRiding();
        check(h, !mount.isRemoved() && swords(p) == 0, "it stays where they left it");
        p.setShiftKeyDown(true);
        mount.interact(p, InteractionHand.MAIN_HAND);
        check(h, mount.isRemoved() && p.getInventory().contains(one -> ItemStack.matches(one, named)), "back, with its grade and its name");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyOneIsPlaced(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        p.getInventory().add(sword(ItemGrade.MORTAL));
        FlyingMount first = place(p);
        p.getInventory().add(sword(ItemGrade.DIVINE));
        place(p);
        check(h, first.isRemoved() && mounts(p).size() == 1, "one in the world");
        check(h, swords(p) == 1 && p.getInventory().contains(sword(ItemGrade.MORTAL)), "the first one is back");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aFullInventoryDropsIt(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        p.getInventory().add(sword(ItemGrade.MORTAL));
        place(p);
        for (int i = 0; i < p.getInventory().items.size(); i++) {
            p.getInventory().items.set(i, new ItemStack(Items.STONE, 64));
        }
        p.getInventory().offhand.set(0, new ItemStack(Items.STONE, 64));
        ArtifactFlight.store(p);
        List<ItemEntity> dropped = p.serverLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(4), item -> item.getItem().is(CTDItems.FLYING_SWORD.get()));
        check(h, dropped.size() == 1 && ArtifactKeeping.placed(p).isEmpty(), "at their feet");
        dropped.forEach(ItemEntity::discard);
        h.succeed();
    }

    /** The place where it was is as good as not loaded: the likeness there is not known any more. */
    @GameTest(template = "empty")
    public static void calledFromAnotherWorld(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        overTheOthers(p);
        p.getInventory().add(sword(ItemGrade.HEAVENLY));
        FlyingMount old = place(p);
        old.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        ArtifactFlight.toggle(p);
        FlyingMount called = p.serverLevel().getEntity(ArtifactKeeping.placed(p).orElseThrow().mount()) instanceof FlyingMount mount ? mount : null;
        check(h, called != null && called != old, "another one comes");
        // the old place is loaded again
        CompoundTag saved = old.saveWithoutId(new CompoundTag());
        FlyingMount ghost = CTDEntities.FLYING_MOUNT.get().create(p.serverLevel());
        ghost.load(saved);
        p.serverLevel().addFreshEntity(ghost);
        h.runAfterDelay(8, () -> {
            check(h, ghost.isRemoved(), "the old one goes away: never two");
            check(h, !called.isRemoved(), "the new one is still coming: " + called.getRemovalReason() + " at " + called.distanceTo(p));
        });
        h.runAfterDelay(10, () -> {
            called.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
            ArtifactFlight.store(p);
            check(h, swords(p) == 1 && ArtifactKeeping.placed(p).isEmpty(), "straight in the inventory");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void itFliesBackToItsOwner(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        p.getInventory().add(sword(ItemGrade.MORTAL));
        FlyingMount mount = ArtifactKeeping.place(p, p.getInventory().items.stream().filter(one -> one.is(CTDItems.FLYING_SWORD.get())).findFirst().orElseThrow(), p.position().add(0, 30, 0));
        p.setOnGround(true);
        ArtifactFlight.toggle(p);
        h.succeedWhen(() -> check(h, !mount.isRemoved() && mount.distanceTo(p) < 3 && flatDistance(mount, p) > 1, "beside them"));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void calledInTheAirItTakesThemOnIt(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        FlyingMount mount = calledFromAside(p);
        h.succeedWhen(() -> check(h, p.getVehicle() == mount, "it comes under their feet"));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void itCatchesSomeoneWhoFalls(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        FlyingMount mount = calledFromAside(p);
        Vec3 fall = new Vec3(0, -1.5, 0);
        h.onEachTick(() -> {
            if (!p.isPassenger()) {
                p.setKnownMovement(fall);
                p.setPos(p.position().add(fall));
            }
        });
        h.runAfterDelay(20, () -> {
            check(h, p.getVehicle() == mount, "caught within a second");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void itDoesNotTakeWhoMayNotRide(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        FlyingMount mount = calledFromAside(p);
        h.runAfterDelay(40, () -> {
            check(h, !p.isPassenger() && !mount.isRemoved() && flatDistance(mount, p) < .01 && mount.getY() < p.getY(), "it came, but not for them to ride");
            h.succeed();
        });
    }

    /** Someone in the air, and their sword that comes from a few blocks away, still over the place of the test: time may not pass yet around it. */
    private static FlyingMount calledFromAside(ServerPlayer p) {
        overTheOthers(p);
        p.getInventory().add(sword(ItemGrade.MORTAL));
        FlyingMount mount = place(p);
        mount.setPos(p.position().add(4, 9, 4));
        ArtifactFlight.toggle(p);
        return mount;
    }

    private static double flatDistance(Entity one, Entity other) {
        return one.position().subtract(other.position()).horizontalDistance();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void leftInTheAirItComesDown(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        p.getInventory().add(sword(ItemGrade.MORTAL));
        FlyingMount mount = place(p);
        floor(h);
        double ground = h.absolutePos(new BlockPos(1, 1, 1)).getY();
        mount.setPos(mount.position().add(0, 4, 0));
        h.succeedWhen(() -> check(h, mount.getY() < ground + .25 && mount.getY() >= ground && mount.getDeltaMovement().y == 0, "just above the ground: " + (mount.getY() - ground)));
    }

    @GameTest(template = "empty")
    public static void qiIsSpentUntilNothingIsLeft(GameTestHelper h) {
        ServerPlayer p = rider(h, 4, ItemGrade.MORTAL);
        // the reserve does not fill just after something was spent
        ReserveQi.consommer(p, 1);
        p.setData(CTDAttachments.RESERVE_MANQUANTE, ReserveQi.max(p) - 2 * SPENT);
        ticks(p, SECOND);
        same(h, SPENT, ReserveQi.valeur(p), "left after a second");
        p.setData(CTDAttachments.RESERVE_MANQUANTE, ReserveQi.max(p));
        ticks(p, SECOND);
        // the ground is near: the way down is short
        FlyingMount mount = (FlyingMount) p.getVehicle();
        if (mount != null) {
            nearGround(h, mount);
            ticks(p, 1);
        }
        check(h, !p.isPassenger(), "put down on the ground without Qi");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void whoLeavesInTheAirIsUnhurt(GameTestHelper h) {
        ServerPlayer p = rider(h, 4, ItemGrade.MORTAL);
        p.stopRiding();
        p.setOnGround(false);
        ticks(p, 1);
        check(h, p.hasEffect(MobEffects.SLOW_FALLING), "comes down slowly");
        float life = p.getHealth();
        p.causeFallDamage(40, 1, p.damageSources().fall());
        check(h, p.getHealth() == life, "and unhurt");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void anEnemyThrowsTheRiderDown(GameTestHelper h) {
        ServerPlayer sealed = rider(h, 4, ItemGrade.MORTAL);
        Seal.put(sealed, 100);
        ticks(sealed, 1);
        check(h, !sealed.isPassenger() && !sealed.hasEffect(MobEffects.SLOW_FALLING), "sealed, one falls");
        ServerPlayer broken = rider(h, 4, ItemGrade.MORTAL);
        Fighter.of(broken).breakFor(40);
        ticks(broken, 2);
        check(h, !broken.isPassenger() && Fighter.of(broken).isBroken(), "and with a broken posture, that stays so");
        check(h, ArtifactKeeping.placed(broken).isPresent(), "the artifact stays theirs");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aFormationHoldsItDown(GameTestHelper h) {
        ServerPlayer p = rider(h, 4, ItemGrade.MORTAL);
        FlyingMount mount = (FlyingMount) p.getVehicle();
        nearGround(h, mount);
        new Grounding().tick(List.of(p));
        ticks(p, 1);
        check(h, !p.isPassenger(), "nobody stays on it there");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void onlySkillsOnAnArtifact(GameTestHelper h) {
        ServerPlayer p = rider(h, 8, ItemGrade.MORTAL);
        ResourceLocation palm = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "hundred_pace_palm");
        SkillKnowledge.set(p, new PlayerSkills(Map.of(palm, 0), List.of(Optional.of(palm))));
        check(h, !Fighter.canFight(p) && ArtifactFlight.refusesFight(p), "no blow");
        check(h, SkillCaster.of(p).refusal(0).isEmpty(), "a skill can be cast: " + SkillCaster.of(p).refusal(0));
        check(h, SkillCaster.of(p).cast(0, 0) && SkillCaster.of(p).isCasting(), "and is");
        ticks(p, 3);
        check(h, SkillCaster.of(p).isCasting() && ArtifactFlight.isRiding(p), "it goes on, and so does the flight");
        Minecart cart = EntityType.MINECART.create(p.serverLevel());
        cart.setPos(p.position());
        p.serverLevel().addFreshEntity(cart);
        SkillCaster.of(p).finish();
        p.startRiding(cart, true);
        check(h, SkillCaster.of(p).refusal(0).isPresent(), "not on another mount");
        cart.discard();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aSkillThatMovesTakesTheArtifactAlong(GameTestHelper h) {
        ServerPlayer p = rider(h, 8, ItemGrade.MORTAL);
        Vec3 to = p.position().add(0, 1, 1);
        p.connection.teleport(to.x, to.y, to.z, 0, 0);
        ArtifactFlight.carry(p);
        check(h, ArtifactFlight.isRiding(p), "still on it");
        same(h, 0, p.getVehicle().position().add(0, FlyingMount.HEIGHT, 0).distanceTo(to), "under their feet");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void itIsKeptWhenTheyDie(GameTestHelper h) {
        ServerPlayer p = player(h, 4);
        p.getInventory().add(sword(ItemGrade.HEAVENLY));
        place(p);
        ServerPlayer back = player(h, 4);
        NeoForge.EVENT_BUS.post(new PlayerEvent.Clone(back, p, true));
        check(h, ArtifactKeeping.placed(back).isPresent(), "still theirs");
        h.succeed();
    }

    private static ItemStack craft(GameTestHelper h, ItemStack... grid) {
        CraftingInput input = CraftingInput.of(3, 3, List.of(grid));
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel())
                .map(recipe -> recipe.value().assemble(input, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    /** @param places nine letters: C for a crystal of that grade, S for the sword under it, X for the rare thing */
    private static ItemStack craft(GameTestHelper h, String places, ItemGrade crystal, ItemStack sword, ItemStack rare) {
        return craft(h, IntStream.range(0, 9).mapToObj(i -> switch (places.charAt(i)) {
            case 'C' -> CTDItems.SPIRIT_CRYSTAL.get().ofGrade(crystal);
            case 'S' -> sword.copy();
            case 'X' -> rare.copy();
            default -> ItemStack.EMPTY;
        }).toArray(ItemStack[]::new));
    }

    @GameTest(template = "empty")
    public static void eachGradeIsMadeFromTheOneUnder(GameTestHelper h) {
        ItemStack mortal = craft(h, "CXC S CXC", ItemGrade.MORTAL, new ItemStack(Items.IRON_SWORD), new ItemStack(Items.FEATHER));
        ItemStack earthly = craft(h, " C CSC C ", ItemGrade.EARTHLY, mortal, ItemStack.EMPTY);
        ItemStack heavenly = craft(h, "CXC S C C", ItemGrade.HEAVENLY, earthly, CTDItems.VOID_STONE.stack());
        ItemStack divine = craft(h, "CXC S C C", ItemGrade.DIVINE, heavenly, CTDSeasons.STAR_SHARD.stack());
        List<ItemStack> made = List.of(mortal, earthly, heavenly, divine);
        for (ItemGrade grade : ItemGrade.values()) {
            check(h, ItemStack.matches(made.get(grade.level() - 1), sword(grade)), "the " + grade + " one");
        }
        check(h, craft(h, " C CSC C ", ItemGrade.EARTHLY, sword(ItemGrade.HEAVENLY), ItemStack.EMPTY).isEmpty(), "no grade can be skipped or lost");
        h.succeed();
    }
}
