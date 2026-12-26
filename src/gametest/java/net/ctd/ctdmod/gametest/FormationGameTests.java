package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;
import static net.ctd.ctdmod.gametest.FormationScene.*;

import net.ctd.ctdmod.blockentity.formation.FormationCoreEntity;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.*;
import net.ctd.ctdmod.formation.effect.CelestialShieldEffect;
import net.ctd.ctdmod.formation.guest.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;

/** The rules of the formations. Nothing here depends on chance, see {@link FormationScene}. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class FormationGameTests {
    static final BlockPos CORE = new BlockPos(4, 2, 4), INSIDE = new BlockPos(5, 2, 4), INSIDE_TOO = new BlockPos(4, 2, 5);
    /** Two centres whose zones touch. */
    static final BlockPos LEFT = new BlockPos(2, 2, 4), RIGHT = new BlockPos(6, 2, 4);

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void formationNeedsItsFourFlags(GameTestHelper h) {
        play(h, "flags", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, INSIDE);
            FormationRunner runner = s.build(owner, formation("qi_gathering"), CORE, 3, 1).runner();
            BlockPos flag = flags(runner.core(), 3).get(0);
            var there = s.level.getBlockState(flag);
            s.level.setBlockAndUpdate(flag, Blocks.AIR.defaultBlockState());
            runner.toggle(owner);
            check(h, !runner.isActive(), "three flags are not enough");
            s.level.setBlockAndUpdate(flag, there);
            runner.toggle(owner);
            check(h, runner.isActive(), "four are");
            s.ticks(40);
            check(h, runner.isActive(), "it goes on");
            s.level.setBlockAndUpdate(flag, Blocks.AIR.defaultBlockState());
            s.ticks(20);
            check(h, !runner.isActive(), "stops within a second without a flag");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void formationLivesOnCrystals(GameTestHelper h) {
        play(h, "energy", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, INSIDE);
            FormationCoreEntity empty = s.build(owner, formation("qi_gathering"), CORE, 3, 0);
            empty.runner().toggle(owner);
            check(h, !empty.runner().isActive(), "nothing without energy");
            s.clear();
            FormationCoreEntity core = s.build(owner, formation("qi_gathering"), CORE, 3, 1);
            FormationRunner runner = core.runner();
            runner.toggle(owner);
            check(h, runner.isActive() && !core.hasCrystals(), "burns its crystal");
            int full = core.ticksLeft();
            s.ticks(200);
            check(h, core.ticksLeft() < full, "uses energy, " + core.ticksLeft() + " of " + full);
            runner.useEnergy(core.ticksLeft() - 1);
            check(h, runner.isActive(), "goes on to the last drop");
            s.ticks(200);
            check(h, !runner.isActive(), "stops by itself when it has none left");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void formationKnowsItsEnemies(GameTestHelper h) {
        play(h, "friends", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, INSIDE);
            ServerPlayer other = s.player("other", FormationLevel.NOVICE, INSIDE_TOO);
            FormationRunner f = s.run(owner, formation("qi_gathering"), CORE, 3);
            check(h, FormationFriends.isEnemy(f, s.mob(EntityType.HUSK, INSIDE)), "a monster");
            check(h, !FormationFriends.isEnemy(f, s.mob(EntityType.COW, INSIDE)), "not a cow");
            Wolf wolf = s.mob(EntityType.WOLF, INSIDE);
            check(h, !FormationFriends.isEnemy(f, wolf), "not a quiet wolf");
            wolf.setTarget(other);
            check(h, !FormationFriends.isEnemy(f, wolf), "not a wolf that attacks a stranger");
            wolf.setTarget(owner);
            check(h, FormationFriends.isEnemy(f, wolf), "a wolf that attacks a friend");
            wolf.setTarget(null);
            check(h, !FormationFriends.isEnemy(f, wolf), "not any more once it is calm");

            check(h, !FormationFriends.isEnemy(f, owner), "not the owner");
            check(h, FormationFriends.isEnemy(f, other), "a stranger");
            GuestActions.add(owner, other.getGameProfile().getName());
            check(h, !FormationFriends.isEnemy(f, other), "not a guest");
            GuestActions.remove(owner, other.getUUID());
            check(h, !FormationFriends.isEnemy(f, other), "a moment to go away");
            s.ticks(Invitations.GRACE_SECONDS * 20);
            check(h, FormationFriends.isEnemy(f, other), "a stranger again");
            other.setGameMode(GameType.CREATIVE);
            check(h, !FormationFriends.isEnemy(f, other), "nobody in creative");
            other.setGameMode(GameType.SURVIVAL);
            s.level.getServer().setPvpAllowed(false);
            check(h, !FormationFriends.isEnemy(f, other), "no player without PvP");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void swordsOnlyHurtEnemies(GameTestHelper h) {
        play(h, "swords", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, INSIDE);
            Husk husk = s.mob(EntityType.HUSK, INSIDE_TOO);
            Cow cow = s.mob(EntityType.COW, INSIDE_TOO);
            s.run(owner, formation("ten_thousand_swords"), CORE, 3);
            s.ticks(100);
            check(h, husk.getHealth() < husk.getMaxHealth(), "the husk is struck");
            check(h, cow.getHealth() == cow.getMaxHealth(), "the cow is not");
            check(h, owner.getHealth() == owner.getMaxHealth(), "nor the owner");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void shieldAbsorbsLightning(GameTestHelper h) {
        play(h, "shield", s -> {
            // Of a grandmaster, as the others may break at a hit
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, INSIDE);
            float bare = lightning(owner);
            FormationRunner f = s.run(owner, formation("celestial_shield"), CORE, 3);
            float share = ((CelestialShieldEffect) f.effect()).absorptionOf(f);
            float covered = lightning(owner);
            check(h, bare > 0 && share > 0, "lightning hurts " + bare + ", the shield absorbs " + share);
            check(h, Math.abs(covered - bare * (1 - share)) < 0.01, "hurts " + covered + " instead of " + bare + ", absorbing " + share);
        });
    }

    private static float lightning(ServerPlayer p) {
        p.setHealth(p.getMaxHealth());
        p.invulnerableTime = 0;
        p.hurt(p.damageSources().lightningBolt(), 10);
        return p.getMaxHealth() - p.getHealth();
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void runesHelpOrFightEachOther(GameTestHelper h) {
        play(h, "runes", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, INSIDE);
            FormationRunner f = s.run(owner, formation("qi_gathering"), CORE, 3);
            s.runes(f, rune("wood"));
            float alone = strength(f, "wood");
            check(h, alone == 1, "a rune alone works as it is, not " + alone);
            s.runes(f, rune("wood"), rune("fire"));
            check(h, strength(f, "wood") > alone && strength(f, "fire") > alone, "wood nourishes fire " + f.runes().set());
            s.runes(f, rune("wood"), rune("earth"));
            check(h, strength(f, "wood") < alone && strength(f, "earth") < alone, "wood opposes earth " + f.runes().set());
            s.runes(f);
            check(h, f.runes().set().strengths().isEmpty(), "nothing left without runes");
        });
    }

    private static float strength(FormationRunner f, String rune) { return f.runes().set().strengths().getOrDefault(rune(rune), 0f); }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void strangersHardlyBreakIt(GameTestHelper h) {
        play(h, "guard", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, INSIDE);
            ServerPlayer other = s.player("other", FormationLevel.NOVICE, INSIDE_TOO);
            FormationRunner f = s.run(owner, formation("qi_gathering"), CORE, 3);
            BlockPos flag = flags(f.core(), 3).get(0);
            check(h, FormationGuard.slowDown(s.level, flag, owner, 1) == 1, "its owner as usual");
            check(h, FormationGuard.slowDown(s.level, flag, other, 1) < 0.1f, "a stranger slowly");
            f.toggle(other);
            check(h, f.isActive(), "a stranger cannot turn it off");
            f.toggle(owner);
            check(h, !f.isActive(), "its owner can");
            check(h, FormationGuard.slowDown(s.level, flag, other, 1) == 1, "nothing protected once off");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void formationIsSaved(GameTestHelper h) {
        play(h, "saved", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, INSIDE);
            FormationRunner f = s.run(owner, formation("qi_gathering"), CORE, 3);
            s.ticks(20);
            FormationCoreEntity core = (FormationCoreEntity) s.level.getBlockEntity(f.core());
            FormationCoreEntity copy = new FormationCoreEntity(f.core(), core.getBlockState());
            copy.setLevel(s.level);
            copy.loadWithComponents(core.saveWithoutMetadata(s.level.registryAccess()), s.level.registryAccess());
            check(h, copy.runner().isActive() && copy.runner().shape().equals(f.shape()), "still runs, as large");
            check(h, formation("qi_gathering").equals(copy.planKey()) && copy.runner().isOwner(owner.getUUID()), "same plan, same owner");
            check(h, copy.ticksLeft() == core.ticksLeft(), "same energy");
        });
    }

    /** Also those that will be added: they only have to be in the datapack. */
    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void everyFormationRuns(GameTestHelper h) {
        play(h, "every", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, INSIDE);
            for (var key : s.level.registryAccess().registryOrThrow(CTDRegistries.FORMATION).registryKeySet().stream().sorted().toList()) {
                FormationRunner f = s.run(owner, key, CORE, 2); // As large as the smallest of them allows
                s.ticks(40);
                check(h, f.isActive(), key.location() + " goes on");
                f.toggle(owner);
                check(h, !f.isActive(), key.location() + " stops");
                s.clear();
            }
        });
    }

    /** The same for the fusions. */
    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void everyFusionMerges(GameTestHelper h) {
        play(h, "fusion", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, INSIDE);
            ServerPlayer other = s.player("other", FormationLevel.GRANDMASTER, INSIDE);
            for (var fusion : s.level.registryAccess().registryOrThrow(CTDRegistries.FORMATION_FUSION).holders().toList()) {
                var name = fusion.key().location();
                var parts = fusion.value().formations();
                FormationRunner left = s.run(owner, parts.get(0).formation(), LEFT, 1);
                FormationRunner stranger = s.run(other, parts.get(1).formation(), RIGHT, 1);
                s.ticks(20);
                check(h, left.fusion().other().isEmpty(), name + " not with the formation of someone else");
                stranger.toggle(other);
                s.clear();

                left = s.run(owner, parts.get(0).formation(), LEFT, 1);
                FormationRunner right = s.run(owner, parts.get(1).formation(), RIGHT, 1);
                s.ticks(20);
                check(h, left.fusion().other().filter(right::equals).isPresent() && fusion.key().equals(left.fusion().kind()), name + " merges");
                right.toggle(owner);
                check(h, left.fusion().other().isEmpty() && left.isActive(), name + " splits, and the other one goes on");
                s.clear();
            }
        });
    }
}
