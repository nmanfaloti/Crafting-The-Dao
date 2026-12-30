package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;
import static net.ctd.ctdmod.gametest.CombatGameTests.mob;
import static net.ctd.ctdmod.gametest.CombatGameTests.player;
import static net.ctd.ctdmod.gametest.CombatGameTests.unprotected;
import static net.ctd.ctdmod.gametest.SkillGameTests.caster;
import static net.ctd.ctdmod.gametest.SkillGameTests.loadAround;
import static net.ctd.ctdmod.gametest.SkillGameTests.qi;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.ctd.ctdmod.alchemy.flame.Grip;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.skill.PlayerSkills;
import net.ctd.ctdmod.skill.Resistance;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillKnowledge;
import net.ctd.ctdmod.skill.effect.SleeveHolds;
import net.ctd.ctdmod.skill.effect.SleeveKeep;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The sleeve that holds a sky: whom it takes, how they come out, and above all that nobody and nothing is ever lost in it. Each test has a floor of its own, in the sky. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class UniverseSleeveGameTests {
    private static final String BATCH = "universe_sleeve";
    static final ResourceLocation SLEEVE = ResourceLocation.fromNamespaceAndPath("ctdmod", "universe_sleeve");
    /** First level of the sixth realm. */
    static final int SIXTH = 21;
    /** Of its JSON. */
    static final int STRIKE = 5, LENGTH = 22, OPENS = 4, OPEN_LENGTH = 11, KEEPS = 6000, STUN = 20, STAY = 60, RESIST = 100;
    static final float ALL = SkillGameTests.ALL;

    /** Someone on a floor of stone 9 wide and 13 long, who looks along it. */
    static ServerPlayer onFloor(GameTestHelper h, int floor) {
        ServerPlayer p = caster(h);
        SkillGameTests.qi(p, ALL, SIXTH);
        SkillKnowledge.set(p, new PlayerSkills(Map.of(SLEEVE, 0), List.of(Optional.of(SLEEVE))));
        BlockPos start = h.absolutePos(new BlockPos(4, 150 + 9 * floor, 4));
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 8; z++) h.getLevel().setBlockAndUpdate(start.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        stand(p, start.getBottomCenter());
        unprotected(p);
        return p;
    }

    static void stand(ServerPlayer p, Vec3 at) {
        p.moveTo(at.x, at.y, at.z, 0, 0);
        p.setYHeadRot(0);
        p.setOnGround(true);
    }

    static ServerPlayer enemy(GameTestHelper h, ServerPlayer p, double x, double z) {
        ServerPlayer other = player(h, 4.5, 6.5, 180, GameType.SURVIVAL);
        stand(other, p.position().add(x, 0, z));
        unprotected(other);
        return other;
    }

    static Zombie weak(GameTestHelper h, ServerPlayer p, double x, double z) {
        Zombie zombie = mob(h, EntityType.ZOMBIE, p, x, z);
        zombie.setHealth(5);
        return zombie;
    }

    static void ticks(ServerPlayer p, int n) { for (int i = 0; i < n; i++) SkillCaster.of(p).tick(); }

    /** The whole gesture, that swallows or that opens. */
    static void use(GameTestHelper h, ServerPlayer p) {
        check(h, SkillCaster.of(p).cast(0, 0), "cast: " + SkillCaster.of(p).refusal(0));
        ticks(p, LENGTH);
        check(h, !SkillCaster.of(p).isCasting(), "it ends");
    }

    static boolean isFull(ServerPlayer p) { return p.hasData(CTDAttachments.SLEEVE_FULL); }
    static boolean isKept(ServerPlayer p) { return isFull(p) && p.hasData(CTDAttachments.SLEEVE); }

    /** Those with this name around a place: there must never be two. */
    static List<? extends LivingEntity> named(ServerLevel level, Vec3 around, UUID id) {
        return level.getEntitiesOfClass(LivingEntity.class, net.minecraft.world.phys.AABB.ofSize(around, 24, 16, 24), e -> e.getUUID().equals(id));
    }

    static LivingEntity only(GameTestHelper h, ServerLevel level, Vec3 around, UUID id, String what) {
        List<? extends LivingEntity> all = named(level, around, id);
        check(h, all.size() == 1 && all.getFirst().isAlive(), what + ": " + all.size() + " of them");
        check(h, level.noBlockCollision(all.getFirst(), all.getFirst().getBoundingBox()), what + ": in a block");
        return all.getFirst();
    }

    static ServerPlayer full(GameTestHelper h, int floor) {
        ServerPlayer p = onFloor(h, floor);
        weak(h, p, 0, 2);
        use(h, p);
        check(h, isKept(p), "it is in");
        return p;
    }

    static UUID inside(ServerPlayer p) { return p.getData(CTDAttachments.SLEEVE).body().getUUID("UUID"); }

    /** What the game writes of a player, read again. */
    static ServerPlayer saved(GameTestHelper h, ServerPlayer p) {
        CompoundTag all = p.saveWithoutId(new CompoundTag());
        ServerPlayer again = player(h);
        again.load(all);
        // out of the way of the caster
        again.moveTo(again.getX() + 48, again.getY(), again.getZ());
        return again;
    }

    // ------------------------------------------------------------------ in and out

    @GameTest(template = "empty", batch = BATCH)
    public static void aWeakMonsterComesOutAsItWas(GameTestHelper h) {
        ServerPlayer p = onFloor(h, 0);
        Zombie zombie = weak(h, p, 0, 3);
        zombie.setCustomName(Component.literal("Bob"));
        zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        zombie.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 5000, 1));
        UUID id = zombie.getUUID();
        Zombie farther = weak(h, p, 0, 3.8);
        Zombie behind = weak(h, p, 0, -2);
        check(h, SkillCaster.of(p).cast(0, 0) && Math.abs(qi(p) - ALL * 0.88f) < 1, "twelve hundredths: " + qi(p));
        ticks(p, STRIKE - 1);
        check(h, zombie.isAlive() && !zombie.isRemoved() && !isFull(p), "not before it opens");
        ticks(p, 1);
        check(h, zombie.isRemoved() && isKept(p) && !farther.isRemoved() && !behind.isRemoved(), "only the nearest one ahead");
        check(h, SkillKnowledge.of(p).uses(SLEEVE) == 1, "it served");
        ticks(p, LENGTH - STRIKE);
        farther.discard();
        float before = qi(p);
        check(h, SkillCaster.of(p).cast(0, 0) && qi(p) == before, "it opens for nothing");
        ticks(p, OPENS - 1);
        check(h, isKept(p), "not yet");
        ticks(p, 1);
        check(h, !isFull(p) && !p.hasData(CTDAttachments.SLEEVE), "empty");
        LivingEntity out = only(h, p.serverLevel(), p.position(), id, "out");
        check(h, out.position().distanceTo(p.position().add(0, 0, 3)) < 0.1, "where they look: " + out.position().subtract(p.position()));
        check(h, out.getHealth() == 5 && out.getName().getString().equals("Bob") && out.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET)
                && out.hasEffect(MobEffects.DAMAGE_RESISTANCE), "life, name, equipment and effects");
        check(h, Grip.isStunned(out), "stunned");
        check(h, SkillKnowledge.of(p).uses(SLEEVE) == 1, "coming out teaches nothing");
        h.runAfterDelay(STUN + 5, () -> {
            check(h, !Grip.isStunned(out), "for a second");
            h.succeed();
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void whoIsTooHealthyResistsAndTheQiIsLost(GameTestHelper h) {
        ServerPlayer p = onFloor(h, 1);
        Zombie zombie = weak(h, p, 0, 2);
        zombie.setHealth(6);
        use(h, p);
        check(h, !zombie.isRemoved() && !isFull(p) && Math.abs(qi(p) - ALL * 0.88f) < 1, "three tenths are too much, and it costs");
        check(h, SkillKnowledge.of(p).uses(SLEEVE) == 0, "it did not serve");
        SkillKnowledge.set(p, new PlayerSkills(Map.of(SLEEVE, 25), List.of(Optional.of(SLEEVE))));
        SkillGameTests.qi(p, ALL, SIXTH);
        use(h, p);
        check(h, isKept(p) && Math.abs(qi(p) - ALL * (1 - 0.12f * 0.92f)) < 1, "the second rank takes a little more, for less: " + qi(p));
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aBrokenPostureIsEnough(GameTestHelper h) {
        ServerPlayer p = onFloor(h, 2);
        WanderingCultivator foe = cultivator(h, p, DuelSkill.EXPERT);
        use(h, p);
        check(h, !foe.isRemoved() && !isFull(p), "whole, they resist");
        foe.setHealth(foe.getMaxHealth());
        Fighter.of(foe).losePosture(1000);
        check(h, Fighter.of(foe).isBroken(), "broken");
        use(h, p);
        check(h, foe.isRemoved() && isKept(p), "they are taken");
        h.succeed();
    }

    static WanderingCultivator cultivator(GameTestHelper h, ServerPlayer p, DuelSkill skill) {
        WanderingCultivator foe = mob(h, CTDEntities.WANDERING_CULTIVATOR.get(), p, 0, 2);
        foe.become(skill, "sword");
        return foe;
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void itNeverTakesThose(GameTestHelper h) {
        ServerPlayer p = onFloor(h, 3);
        List<java.util.function.Supplier<LivingEntity>> all = List.of(
                () -> mob(h, EntityType.WITHER, p, 0, 3),
                () -> cultivator(h, p, DuelSkill.MASTER),
                () -> { Zombie z = weak(h, p, 0, 2); mob(h, EntityType.CHICKEN, p, 0, 2).startRiding(z, true); return z; },
                () -> { Zombie z = weak(h, p, 0, 2); z.startRiding(mob(h, EntityType.CHICKEN, p, 0, 2), true); return z; },
                () -> mob(h, CTDEntities.BLOOD_WARRIOR.get(), p, 0, 2),
                () -> { var slime = mob(h, EntityType.SLIME, p, 0, 3); slime.setSize(7, true); return slime; });
        for (int i = 0; i < all.size(); i++) {
            LivingEntity foe = all.get(i).get();
            foe.setHealth(0.5f);
            p.setLastHurtMob(foe);
            SkillGameTests.qi(p, ALL, SIXTH);
            use(h, p);
            check(h, !foe.isRemoved() && !isFull(p) && qi(p) < ALL, "number " + i);
            if (foe.getVehicle() != null) foe.getVehicle().discard();
            foe.getPassengers().forEach(Entity::discard);
            foe.discard();
        }
        LivingEntity cow = mob(h, EntityType.COW, p, 0, 2);
        cow.setHealth(1);
        use(h, p);
        check(h, !cow.isRemoved() && !isFull(p), "cattle is spared");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void whatIsOutOfReachIsNotTaken(GameTestHelper h) {
        ServerPlayer p = onFloor(h, 4);
        Zombie far = weak(h, p, 0, 4.6);
        use(h, p);
        check(h, !far.isRemoved(), "four blocks");
        far.moveTo(p.getX(), p.getY(), p.getZ() + 3);
        for (int y = 0; y < 3; y++) h.getLevel().setBlockAndUpdate(p.blockPosition().offset(0, y, 1), Blocks.STONE.defaultBlockState());
        use(h, p);
        check(h, !far.isRemoved(), "a wall");
        h.succeed();
    }

    // ------------------------------------------------------------------ coming out is refused

    @GameTest(template = "empty", batch = BATCH)
    public static void withoutRoomItStaysIn(GameTestHelper h) {
        ServerPlayer p = full(h, 5);
        UUID id = inside(p);
        for (int y = 0; y < 3; y++) for (int x = -1; x <= 1; x++) h.getLevel().setBlockAndUpdate(p.blockPosition().offset(x, y, 1), Blocks.STONE.defaultBlockState());
        // the head in a corner: the caster fits, a wide creature would not
        p.setXRot(-90);
        h.getLevel().setBlockAndUpdate(p.blockPosition().above(2), Blocks.STONE.defaultBlockState());
        use(h, p);
        check(h, isKept(p) && named(p.serverLevel(), p.position(), id).isEmpty(), "still in");
        p.setXRot(0);
        for (int y = 0; y < 3; y++) h.getLevel().setBlockAndUpdate(p.blockPosition().offset(0, y, 1), Blocks.AIR.defaultBlockState());
        for (int y = 0; y < 3; y++) for (int x = -1; x <= 1; x += 2) h.getLevel().setBlockAndUpdate(p.blockPosition().offset(x, y, 1), Blocks.AIR.defaultBlockState());
        use(h, p);
        only(h, p.serverLevel(), p.position(), id, "with some room");
        check(h, !isFull(p), "empty");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void notInTheFormationOfSomeoneElse(GameTestHelper h) {
        FormationScene.play(h, "sleeve", scene -> {
            ServerPlayer owner = scene.player("owner", FormationLevel.GRANDMASTER, new BlockPos(1, 2, 1));
            ServerPlayer p = scene.player("caster", FormationLevel.GRANDMASTER, new BlockPos(4, 2, 2));
            SkillGameTests.qi(p, ALL, SIXTH);
            SkillKnowledge.set(p, new PlayerSkills(Map.of(SLEEVE, 0), List.of(Optional.of(SLEEVE))));
            p.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            p.setYRot(0);
            p.setOnGround(true);
            Zombie zombie = scene.mob(EntityType.ZOMBIE, new BlockPos(4, 2, 4));
            zombie.setHealth(5);
            UUID id = zombie.getUUID();
            use(h, p);
            check(h, isKept(p), "in");
            var formation = scene.run(owner, FormationScene.formation("qi_gathering"), new BlockPos(4, 2, 7), 3);
            use(h, p);
            check(h, isKept(p) && named(p.serverLevel(), p.position(), id).isEmpty(), "refused, still in");
            formation.deactivate();
            use(h, p);
            only(h, p.serverLevel(), p.position(), id, "once it is off").discard();
        });
    }

    // ------------------------------------------------------------------ nothing is ever lost

    @GameTest(template = "empty", batch = BATCH)
    public static void itComesOutAfterFiveMinutes(GameTestHelper h) {
        ServerPlayer p = full(h, 6);
        UUID id = inside(p);
        long left = p.getData(CTDAttachments.SLEEVE).until() - h.getLevel().getGameTime();
        check(h, left == KEEPS, "five minutes: " + left);
        p.setData(CTDAttachments.SLEEVE, new SleeveKeep(p.getData(CTDAttachments.SLEEVE).body(), h.getLevel().getGameTime() + 3));
        p.doTick();
        check(h, isKept(p), "not yet");
        h.runAfterDelay(6, () -> {
            tickUntilOut(p);
            only(h, p.serverLevel(), p.position(), id, "by itself");
            check(h, !isFull(p), "empty");
            h.succeed();
        });
    }

    /** The one of the tests is not ticked by the game. */
    static void tickUntilOut(ServerPlayer p) {
        p.setData(CTDAttachments.SLEEVE, new SleeveKeep(p.getData(CTDAttachments.SLEEVE).body(), p.level().getGameTime()));
        p.doTick();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void whenTheCasterLeavesTheGame(GameTestHelper h) {
        ServerPlayer p = full(h, 7);
        UUID id = inside(p);
        Vec3 at = p.position();
        h.getLevel().getServer().getPlayerList().remove(p);
        only(h, h.getLevel(), at, id, "out before they are saved");
        ServerPlayer again = saved(h, p);
        check(h, !again.hasData(CTDAttachments.SLEEVE), "nothing is saved with them: never two");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void whenTheCasterDies(GameTestHelper h) {
        ServerPlayer p = full(h, 8);
        UUID id = inside(p);
        Vec3 at = p.position();
        p.kill();
        check(h, p.isDeadOrDying() && !isFull(p), "dead");
        only(h, h.getLevel(), at, id, "on the spot");
        ServerPlayer again = h.getLevel().getServer().getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
        check(h, !again.hasData(CTDAttachments.SLEEVE) && !isFull(again), "nothing left");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void whenTheCasterChangesDimension(GameTestHelper h) {
        ServerPlayer p = full(h, 9);
        UUID id = inside(p);
        Vec3 at = p.position();
        ServerLevel nether = h.getLevel().getServer().getLevel(Level.NETHER);
        check(h, nether != null, "there is one");
        p.changeDimension(new DimensionTransition(nether, new Vec3(8.5, 100, 8.5), Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING));
        check(h, p.level() == nether && !isFull(p), "they are gone");
        only(h, h.getLevel(), at, id, "where they were");
        check(h, named(nether, p.position(), id).isEmpty(), "and not there");
        h.getLevel().getServer().getPlayerList().remove(p);
        h.succeed();
    }

    /** Alone: it opens the sleeves of everyone. */
    @GameTest(template = "empty", batch = "sleeve_stop")
    public static void whenTheServerStops(GameTestHelper h) {
        ServerPlayer p = full(h, 10);
        UUID id = inside(p);
        stop(h);
        only(h, h.getLevel(), p.position(), id, "before the world is saved");
        check(h, !saved(h, p).hasData(CTDAttachments.SLEEVE), "nothing with them");
        ServerPlayer other = enemy(h, p, 0, 2);
        other.setHealth(2);
        named(h.getLevel(), p.position(), id).forEach(Entity::discard);
        use(h, p);
        check(h, SleeveHolds.isIn(other), "a player in");
        stop(h);
        check(h, !SleeveHolds.isIn(other) && !isFull(p) && !Grip.isStunned(other), "and out");
        h.succeed();
    }

    /** What the game tells only once it stops for good. */
    static void stop(GameTestHelper h) {
        try {
            var handler = Class.forName(SleeveHolds.class.getName() + "$Events").getDeclaredMethod("onStop", ServerStoppingEvent.class);
            handler.setAccessible(true);
            handler.invoke(null, new ServerStoppingEvent(h.getLevel().getServer()));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void withNoRoomAtAllItIsSavedWithThem(GameTestHelper h) {
        ServerPlayer p = full(h, 11);
        UUID id = inside(p);
        Vec3 at = p.position();
        // under the world, where nothing can be put
        p.moveTo(at.x, h.getLevel().getMinBuildHeight() - 40, at.z);
        p.kill();
        check(h, p.isDeadOrDying() && p.hasData(CTDAttachments.SLEEVE), "it did not fall with them");
        ServerPlayer again = h.getLevel().getServer().getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
        check(h, isKept(again) && inside(again).equals(id), "they still have it");
        ServerPlayer read = saved(h, again);
        check(h, read.hasData(CTDAttachments.SLEEVE) && inside(read).equals(id), "also once saved");
        stand(again, at);
        use(h, again);
        only(h, h.getLevel(), at, id, "out at last");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void farFromWhereItWasTaken(GameTestHelper h) {
        ServerPlayer p = full(h, 12);
        UUID id = inside(p);
        BlockPos far = p.blockPosition().offset(400, 0, 0);
        loadAround(h, far);
        for (int x = -4; x <= 4; x++) for (int z = -4; z <= 5; z++) h.getLevel().setBlockAndUpdate(far.offset(x, -1, z), Blocks.STONE.defaultBlockState());
        stand(p, far.getBottomCenter());
        use(h, p);
        only(h, h.getLevel(), p.position(), id, "with who holds it").discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void whenItsModIsGone(GameTestHelper h) {
        ServerPlayer p = full(h, 13);
        CompoundTag body = p.getData(CTDAttachments.SLEEVE).body().copy();
        body.putString("id", "gone_mod:gone_beast");
        p.setData(CTDAttachments.SLEEVE, new SleeveKeep(body, h.getLevel().getGameTime() + KEEPS));
        ServerPlayer read = saved(h, p);
        check(h, read.getData(CTDAttachments.SLEEVE).body().getString("id").equals("gone_mod:gone_beast"), "still read and written");
        use(h, p);
        check(h, !isFull(p) && !p.hasData(CTDAttachments.SLEEVE), "it disappears, the sleeve serves again");
        weak(h, p, 0, 2);
        use(h, p);
        check(h, isKept(p), "again");
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void whenTheSkillIsGone(GameTestHelper h) {
        ServerPlayer p = full(h, 14);
        UUID id = inside(p);
        comesBack(p);
        check(h, isKept(p) && p.getData(CTDAttachments.SLEEVE).until() <= h.getLevel().getGameTime() + KEEPS, "with the skill it stays");
        SkillKnowledge.set(p, PlayerSkills.NONE.with(SkillGameTests.OTHER));
        comesBack(p);
        only(h, h.getLevel(), p.position(), id, "without it, out as they come back");
        check(h, !isFull(p), "empty");
        h.succeed();
    }

    static void comesBack(ServerPlayer p) { net.neoforged.neoforge.event.EventHooks.firePlayerRespawnEvent(p, false); }

    @GameTest(template = "empty", batch = BATCH)
    public static void neverTwoAfterACrash(GameTestHelper h) {
        ServerPlayer p = onFloor(h, 15);
        Zombie zombie = weak(h, p, 0, 2);
        UUID id = zombie.getUUID();
        CompoundTag body = new CompoundTag();
        zombie.save(body);
        // the world was saved with it, and they were too
        p.setData(CTDAttachments.SLEEVE, new SleeveKeep(body, h.getLevel().getGameTime() + KEEPS));
        p.setData(CTDAttachments.SLEEVE_FULL, true);
        use(h, p);
        check(h, only(h, h.getLevel(), p.position(), id, "one") == zombie && !isFull(p), "the one of the world");
        h.succeed();
    }

    // ------------------------------------------------------------------ players

    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aPlayerStaysThreeSeconds(GameTestHelper h) {
        ServerPlayer p = onFloor(h, 16);
        ServerPlayer other = enemy(h, p, 0, 2);
        Vec3 own = other.position();
        use(h, p);
        check(h, !SleeveHolds.isIn(other), "whole, they resist");
        check(h, !Resistance.resists(other), "and nothing protects them for that");
        other.setHealth(2);
        use(h, p);
        check(h, SleeveHolds.isIn(other) && isFull(p) && !p.hasData(CTDAttachments.SLEEVE), "in");
        check(h, other.position().equals(own) && !other.isRemoved(), "their body does not leave its place");
        check(h, Grip.isStunned(other) && SkillCaster.of(other).refusal(0).isPresent(), "they do nothing");
        check(h, !other.hurt(other.damageSources().playerAttack(p), 50) && other.getHealth() == 2, "nothing touches them");
        Zombie zombie = mob(h, EntityType.ZOMBIE, other, 0, 2);
        zombie.setTarget(other);
        check(h, zombie.getTarget() == null, "nobody goes for them");
        other.removeAllEffects();
        other.doTick();
        check(h, Grip.isStunned(other), "nothing wakes them");
        zombie.discard();
        stand(p, p.position().add(0, 0, -3));
        h.runAfterDelay(STAY - 10, () -> {
            p.doTick();
            check(h, SleeveHolds.isIn(other), "still in");
        });
        h.runAfterDelay(STAY + 2, () -> {
            p.doTick();
            check(h, !SleeveHolds.isIn(other) && !isFull(p) && !Grip.isStunned(other), "out");
            check(h, other.distanceTo(p) < 3 && h.getLevel().noBlockCollision(other, other.getBoundingBox()), "near the caster: " + other.distanceTo(p));
            check(h, Resistance.resists(other), "they resist");
            stand(other, p.position().add(0, 0, 2));
            use(h, p);
            check(h, !SleeveHolds.isIn(other) && !isFull(p), "not again at once");
        });
        h.runAfterDelay(STAY + RESIST + 4, () -> {
            check(h, !Resistance.resists(other), "for five seconds");
            use(h, p);
            check(h, SleeveHolds.isIn(other), "then again");
            use(h, p);
            check(h, !SleeveHolds.isIn(other) && !isFull(p), "their owner may let them out before");
            h.succeed();
        });
    }

    /** What may happen to who swallowed a player. */
    private interface Trouble {
        void happens(ServerPlayer caster, ServerPlayer other);
    }

    private static void whateverHappens(GameTestHelper h, int floor, boolean isOut, Trouble trouble) {
        ServerPlayer p = onFloor(h, floor);
        ServerPlayer other = enemy(h, p, 0, 2);
        Vec3 own = other.position();
        other.setHealth(2);
        use(h, p);
        check(h, SleeveHolds.isIn(other), "in");
        trouble.happens(p, other);
        check(h, !SleeveHolds.isIn(other) && !isFull(p) && !Grip.isStunned(other), "free, both of them");
        if (isOut) {
            check(h, !other.isRemoved() && other.isAlive() && other.level() == h.getLevel() && other.position().distanceTo(own) < 8
                    && h.getLevel().noBlockCollision(other, other.getBoundingBox()), "whole: " + other.position());
        }
        if (!p.isRemoved() && p.isAlive()) {
            weak(h, p, 1, 1);
            if (p.level() == h.getLevel()) {
                SkillGameTests.qi(p, ALL, SIXTH);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPlayerWhenTheCasterLeaves(GameTestHelper h) { whateverHappens(h, 17, true, (p, other) -> h.getLevel().getServer().getPlayerList().remove(p)); }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPlayerWhenTheCasterDies(GameTestHelper h) { whateverHappens(h, 0, true, (p, other) -> p.kill()); }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPlayerWhenTheCasterChangesDimension(GameTestHelper h) { whateverHappens(h, 1, true, (p, other) -> away(h, p)); }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPlayerWhoLeaves(GameTestHelper h) {
        whateverHappens(h, 2, false, (p, other) -> {
            Vec3 own = other.position();
            h.getLevel().getServer().getPlayerList().remove(other);
            check(h, other.position().equals(own), "saved where they were");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPlayerWhoDies(GameTestHelper h) { whateverHappens(h, 3, false, (p, other) -> { other.kill(); check(h, other.isDeadOrDying(), "it can still end them"); }); }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPlayerWhoChangesDimension(GameTestHelper h) {
        whateverHappens(h, 4, false, (p, other) -> {
            away(h, other);
            check(h, other.level().dimension() == Level.NETHER && !other.isRemoved(), "there");
        });
    }

    @GameTest(template = "empty", batch = BATCH)
    public static void aPlayerWithNoRoomNearTheCaster(GameTestHelper h) {
        whateverHappens(h, 5, true, (p, other) -> {
            Vec3 own = other.position();
            p.moveTo(p.getX(), h.getLevel().getMinBuildHeight() - 40, p.getZ());
            p.kill();
            check(h, other.position().equals(own), "where they never left");
        });
    }

    static void away(GameTestHelper h, ServerPlayer p) {
        p.changeDimension(new DimensionTransition(h.getLevel().getServer().getLevel(Level.NETHER), new Vec3(8.5, 100, 8.5), Vec3.ZERO, 0, 0, DimensionTransition.DO_NOTHING));
    }
}
