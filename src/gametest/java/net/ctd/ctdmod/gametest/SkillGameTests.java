package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import java.util.*;
import java.util.concurrent.TimeUnit;

import com.mojang.serialization.JsonOps;

import net.ctd.ctdmod.combat.*;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.*;
import net.ctd.ctdmod.skill.*;
import net.ctd.ctdmod.skill.SkillCaster.Refusal;
import net.ctd.ctdmod.skill.effect.InnerCores;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;

/** The skills: learning, casting, getting better, and the fist that bursts from within. Nothing here is drawn at random. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class SkillGameTests {
    static final ResourceLocation FIST = ResourceLocation.fromNamespaceAndPath("ctdmod", "inner_fist");
    static final ResourceLocation OTHER = ResourceLocation.fromNamespaceAndPath("ctdmod", "gone");
    static final float ALL = 10000;
    /** How far from its caster a test may put someone, in blocks. */
    private static final int AROUND = 20;
    /** First levels of the second and third realms. */
    static final int REFINING = 5, GATHERING = 9;
    /** Of its JSON. */
    static final int STRIKE = 6, LENGTH = 13, DELAY = 20;
    static final float BURST = 8;

    static Skill fist(GameTestHelper h) { return Skills.get(h.getLevel().registryAccess(), FIST).orElseThrow(); }

    /** Bare hands, someone who knows the fist and has it in the first slot. */
    static ServerPlayer caster(GameTestHelper h) {
        ServerPlayer p = player(h);
        loadAround(h, p.blockPosition());
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        Fighter.of(p).tick(true);
        qi(p, ALL, GATHERING);
        SkillKnowledge.set(p, PlayerSkills.NONE.with(FIST));
        return p;
    }

    /**
     * Waits for the world where a test may put someone. The game only loads what is under the structure, and finds nobody in the
     * rest: whether a test goes that far depends on where its chunks begin.
     */
    static void loadAround(GameTestHelper h, BlockPos at) {
        ServerLevel level = h.getLevel();
        List<ChunkPos> around = ChunkPos.rangeClosed(new ChunkPos(at.offset(-AROUND, 0, -AROUND)), new ChunkPos(at.offset(AROUND, 0, AROUND))).toList();
        around.forEach(chunk -> level.setChunkForced(chunk.x, chunk.z, true));
        long end = System.nanoTime() + TimeUnit.MINUTES.toNanos(1);
        while (!around.stream().allMatch(chunk -> level.isPositionEntityTicking(chunk.getWorldPosition()))) {
            check(h, System.nanoTime() < end, "chunks are loading");
            if (!level.getChunkSource().pollTask()) {
                Thread.onSpinWait();
            }
        }
    }

    /** What is left in the reserve, out of ALL: their Qi of cultivation has nothing to do with it. */
    static void qi(ServerPlayer p, float left, int level) {
        p.setData(net.ctd.ctdmod.data.CTDAttachments.CULTIVATION, new net.ctd.ctdmod.data.CultivationData(500, 1000, level));
        p.setData(net.ctd.ctdmod.data.CTDAttachments.RESERVE_MANQUANTE, net.ctd.ctdmod.data.ReserveQi.max(p) * (1 - left / ALL));
    }

    static float qi(ServerPlayer p) {
        float missing = p.getData(net.ctd.ctdmod.data.CTDAttachments.RESERVE_MANQUANTE);
        return missing == 0 ? ALL : ALL * (1 - missing / net.ctd.ctdmod.data.ReserveQi.max(p));
    }

    static void ticks(SkillCaster c, int n) { for (int i = 0; i < n; i++) c.tick(); }

    static void strike(GameTestHelper h, ServerPlayer p) {
        SkillCaster c = SkillCaster.of(p);
        check(h, c.cast(0, 0), "cast: " + c.refusal(0));
        ticks(c, STRIKE);
    }

    static ServerPlayer enemy(GameTestHelper h) {
        ServerPlayer p = player(h, 4.5, 6.5, 180, GameType.SURVIVAL);
        unprotected(p);
        return p;
    }

    static boolean near(float a, float b) { return Math.abs(a - b) < 0.01f; }

    @GameTest(template = "empty")
    public static void castingCostsQiAndTellsWhyNot(GameTestHelper h) {
        ServerPlayer p = caster(h);
        SkillCaster c = SkillCaster.of(p);
        check(h, c.cast(0, 0) && near(qi(p), ALL * 0.94f), "six hundredths of all the Qi: " + qi(p));
        check(h, c.refusal(0).equals(Optional.of(Refusal.BUSY)) && !c.cast(0, 0), "one at a time");
        ticks(c, LENGTH);
        check(h, !c.isCasting() && c.cast(0, 0), "no rest after it");
        ticks(c, LENGTH);
        check(h, c.refusal(1).equals(Optional.of(Refusal.EMPTY)) && c.refusal(-1).equals(Optional.of(Refusal.EMPTY)), "nothing there");
        qi(p, 500, GATHERING);
        check(h, c.refusal(0).equals(Optional.of(Refusal.QI)) && !c.cast(0, 0) && near(qi(p), 500), "not enough Qi costs nothing");
        qi(p, ALL, REFINING);
        check(h, c.refusal(0).equals(Optional.of(Refusal.REALM)) && !c.cast(0, 0) && qi(p) == ALL, "a realm too low");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void anEarlyPressIsKept(GameTestHelper h) {
        ServerPlayer p = caster(h);
        SkillCaster c = SkillCaster.of(p);
        c.ask(0, 0);
        ticks(c, LENGTH - 2);
        c.ask(0, 0);
        ticks(c, 2);
        check(h, c.isCasting() && near(qi(p), ALL * 0.88f), "the second one follows");
        ticks(c, LENGTH);
        c.ask(0, 0);
        c.ask(0, 0);
        ticks(c, LENGTH + 1);
        check(h, !c.isCasting() && near(qi(p), ALL * 0.82f), "one that comes far too early is forgotten");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theCoreBurstsAfterAMoment(GameTestHelper h) {
        ServerPlayer p = caster(h);
        Husk husk = mob(h, EntityType.HUSK, p, 0, 2);
        Husk behind = mob(h, EntityType.HUSK, p, 0, -2);
        float whole = husk.getHealth();
        SkillCaster c = SkillCaster.of(p);
        c.cast(0, 0);
        ticks(c, STRIKE - 1);
        check(h, husk.getHealth() == whole && !InnerCores.isIn(husk), "not before the palm lands");
        ticks(c, 1);
        float touched = husk.getHealth();
        check(h, touched < whole && touched >= whole - 2 && InnerCores.isIn(husk), "the palm, then the core");
        check(h, !InnerCores.isIn(behind) && behind.getHealth() == whole, "only ahead");
        check(h, SkillKnowledge.of(p).uses(FIST) == 1, "it served");
        h.runAfterDelay(DELAY - 3, () -> check(h, InnerCores.isIn(husk) && husk.getHealth() == touched, "it waits"));
        h.runAfterDelay(DELAY + 2, () -> {
            check(h, !InnerCores.isIn(husk) && near(husk.getHealth(), touched - BURST), "through the armour: " + husk.getHealth());
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aSecondPalmOnlyStartsTheTimeAgain(GameTestHelper h) {
        ServerPlayer p = caster(h);
        Husk husk = mob(h, EntityType.HUSK, p, 0, 2);
        strike(h, p);
        h.runAfterDelay(10, () -> {
            husk.moveTo(p.getX(), p.getY(), p.getZ() + 2);
            ticks(SkillCaster.of(p), LENGTH);
            strike(h, p);
            float touched = husk.getHealth();
            h.runAfterDelay(14, () -> check(h, husk.getHealth() == touched, "the first core is gone"));
            h.runAfterDelay(DELAY + 2, () -> {
                check(h, near(husk.getHealth(), touched - BURST), "one burst: " + husk.getHealth());
                h.succeed();
            });
        });
    }

    @GameTest(template = "empty")
    public static void theCoreGoesThroughAGuard(GameTestHelper h) {
        ServerPlayer p = caster(h);
        ServerPlayer other = enemy(h);
        Fighter f = Fighter.of(other);
        f.press(CombatInput.GUARD);
        CombatGameTests.ticks(f, 20);
        strike(h, p);
        check(h, InnerCores.isIn(other) && f.holdsGuard(), "guarded, but touched");
        float before = other.getHealth();
        float posture = f.posture().value();
        h.runAfterDelay(DELAY + 2, () -> {
            check(h, near(other.getHealth(), before - BURST / 2), "half of it for a player: " + (before - other.getHealth()));
            check(h, f.posture().value() < posture, "and their posture");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aDeflectedPalmLeavesNothing(GameTestHelper h) {
        ServerPlayer p = caster(h);
        ServerPlayer other = enemy(h);
        float before = other.getHealth();
        SkillCaster c = SkillCaster.of(p);
        c.cast(0, 0);
        ticks(c, STRIKE - 1);
        Fighter.of(other).press(CombatInput.GUARD);
        ticks(c, 1);
        check(h, !InnerCores.isIn(other) && other.getHealth() == before, "deflected");
        check(h, SkillKnowledge.of(p).uses(FIST) == 0, "it did not serve");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aDeadBodyBurstsAroundIt(GameTestHelper h) {
        ServerPlayer p = caster(h);
        Husk husk = mob(h, EntityType.HUSK, p, 0, 2);
        Husk beside = mob(h, EntityType.HUSK, p, 1.2, 2.6);
        Husk far = mob(h, EntityType.HUSK, p, 0, 6);
        strike(h, p);
        float whole = beside.getHealth();
        husk.kill();
        h.runAfterDelay(3, () -> {
            check(h, near(beside.getHealth(), whole - BURST / 2), "half of it beside: " + beside.getHealth());
            check(h, far.getHealth() == whole, "not far");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aWallStopsThePalm(GameTestHelper h) {
        ServerPlayer p = caster(h);
        Husk husk = mob(h, EntityType.HUSK, p, 0, 2);
        BlockPos wall = p.blockPosition().south();
        for (int x = -1; x <= 1; x++) for (int y = 0; y <= 2; y++) h.getLevel().setBlockAndUpdate(wall.offset(x, y, 0), Blocks.STONE.defaultBlockState());
        strike(h, p);
        check(h, !InnerCores.isIn(husk) && husk.getHealth() == husk.getMaxHealth(), "behind a wall");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nothingElseWithAWeaponMeanwhile(GameTestHelper h) {
        ServerPlayer p = caster(h);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        Fighter f = Fighter.of(p);
        f.tick(true);
        SkillCaster c = SkillCaster.of(p);
        click(f);
        check(h, c.refusal(0).equals(Optional.of(Refusal.BUSY)) && qi(p) == ALL, "not during a blow");
        CombatGameTests.ticks(f, 40);
        Husk husk = mob(h, EntityType.HUSK, p, 0, 2);
        c.cast(0, 0);
        for (int i = 0; i < STRIKE; i++) { f.tick(true); c.tick(); }
        check(h, InnerCores.isIn(husk) && f.action() != null && !f.action().yields(CombatInput.STRIKE), "the sword waits");
        for (int i = 0; i <= LENGTH - STRIKE; i++) { c.tick(); f.tick(true); }
        check(h, !c.isCasting() && f.action() == null, "then it is free");
        c.cast(0, 0);
        Husk late = mob(h, EntityType.HUSK, p, 0, 1.5);
        f.breakFor(40);
        ticks(c, STRIKE);
        check(h, !c.isCasting() && !InnerCores.isIn(late) && near(qi(p), ALL * 0.88f), "broken: the skill and its Qi are lost");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void masteryMakesItCheaperAndStronger(GameTestHelper h) {
        ServerPlayer p = caster(h);
        Skill skill = fist(h);
        PlayerSkills almost = new PlayerSkills(Map.of(FIST, 24), List.of(Optional.of(FIST)));
        SkillKnowledge.set(p, almost);
        check(h, SkillKnowledge.rank(p, FIST, skill) == 1, "first rank");
        SkillCaster c = SkillCaster.of(p);
        strike(h, p);
        ticks(c, LENGTH);
        check(h, SkillKnowledge.of(p).uses(FIST) == 24, "a blow in the air teaches nothing");
        Husk husk = mob(h, EntityType.HUSK, p, 0, 2);
        strike(h, p);
        ticks(c, LENGTH);
        check(h, SkillKnowledge.rank(p, FIST, skill) == 2 && near(skill.cost(2), 0.06f * 0.92f), "second rank");
        qi(p, ALL, GATHERING);
        strike(h, p);
        check(h, near(qi(p), ALL * (1 - 0.0552f)), "cheaper: " + qi(p));
        float touched = husk.getHealth();
        check(h, skill.mastery().rank(1_000_000) == 5 && skill.mastery().ranks() == 5, "five ranks");
        h.runAfterDelay(DELAY + 2, () -> {
            check(h, near(husk.getHealth(), touched - BURST * 1.1f), "stronger: " + (touched - husk.getHealth()));
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void skillsAreKeptAndPlaced(GameTestHelper h) {
        PlayerSkills one = PlayerSkills.NONE.with(FIST);
        check(h, one.at(0).equals(Optional.of(FIST)) && one.slots().size() == PlayerSkills.SLOTS, "learned, and at hand");
        check(h, one.equip(0, 1, Optional.of(OTHER)).equals(one) && one.equip(0, 7, Optional.of(FIST)).equals(one), "unknown skill, unknown slot");
        PlayerSkills two = one.with(OTHER);
        PlayerSkills swapped = two.equip(0, 1, Optional.of(FIST));
        check(h, swapped.at(1).equals(Optional.of(FIST)) && swapped.at(0).equals(Optional.of(OTHER)), "they change places");
        check(h, swapped.equip(0, 1, Optional.empty()).at(1).isEmpty() && swapped.knows(FIST), "emptied, still known");
        var saved = PlayerSkills.CODEC.encodeStart(JsonOps.INSTANCE, swapped).getOrThrow();
        check(h, PlayerSkills.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow().equals(swapped), "saved");
        ServerPlayer p = caster(h);
        SkillKnowledge.set(p, swapped);
        check(h, SkillCaster.of(p).refusal(0).equals(Optional.of(Refusal.EMPTY)) && SkillKnowledge.of(p).knows(OTHER), "one that no longer exists");
        ServerPlayer again = player(h);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.PlayerEvent.Clone(again, p, true));
        check(h, SkillKnowledge.of(again).equals(swapped), "kept at death");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aManualTeachesOnce(GameTestHelper h) {
        ServerPlayer p = caster(h);
        SkillKnowledge.set(p, PlayerSkills.NONE);
        ItemStack manual = SkillManualItem.of(FIST).copyWithCount(1);
        qi(p, ALL, REFINING);
        manual.finishUsingItem(h.getLevel(), p);
        check(h, manual.getCount() == 1 && !SkillKnowledge.of(p).knows(FIST), "a realm too low keeps it");
        qi(p, ALL, GATHERING);
        manual.finishUsingItem(h.getLevel(), p);
        check(h, manual.isEmpty() && SkillKnowledge.of(p).knows(FIST), "read");
        ItemStack second = SkillManualItem.of(FIST);
        second.finishUsingItem(h.getLevel(), p);
        check(h, second.getCount() == 1, "known already");
        h.succeed();
    }

    /** The code strikes when the hand does, and lets go when the body does. */
    @GameTest(template = "empty")
    public static void gesturesStrikeWhenTheCodeDoes(GameTestHelper h) {
        h.getLevel().registryAccess().registryOrThrow(CTDRegistries.SKILL).forEach(skill -> {
            for (SkillGesture gesture : skill.again().stream().collect(java.util.stream.Collectors.toCollection(() -> new ArrayList<>(List.of(skill.gesture()))))) {
                var json = movement(h, SkillGesture.STYLE, gesture.movement());
                // those without a blow are told by their feet
                float cut = json.get("cut_to").getAsFloat();
                check(h, cut == 0 || Math.abs(cut * 20 - gesture.strike()) < 0.5f, gesture.movement() + " strikes");
                // what follows the first movement lasts as long as it has to
                float over = gesture.length() - json.get("rest").getAsFloat() * 20;
                check(h, gesture.flourish().isPresent() ? over > -0.5f : Math.abs(over) < 0.5f, gesture.movement() + " ends");
            }
        });
        movement(h, SkillGesture.STYLE, "stance");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void eachSetHasItsOwnSkills(GameTestHelper h) {
        ResourceLocation step = ResourceLocation.fromNamespaceAndPath("ctdmod", "lightning_step");
        PlayerSkills skills = PlayerSkills.NONE.with(FIST).with(step).equip(1, 2, Optional.of(FIST));
        check(h, skills.set() == 0 && skills.at(0).equals(Optional.of(FIST)) && skills.at(1).equals(Optional.of(step)), "the first set does not change");
        PlayerSkills second = skills.use(1);
        check(h, second.at(2).equals(Optional.of(FIST)) && second.at(0).isEmpty(), "the same skill in another place");
        check(h, second.equip(1, 0, Optional.of(FIST)).at(2).isEmpty(), "only once in a set");
        check(h, skills.isEmpty(2) && !skills.isEmpty(1), "an empty set");
        check(h, skills.use(3).equals(skills) && skills.use(-1).equals(skills) && skills.equip(3, 0, Optional.of(FIST)).equals(skills), "there is no such set");
        PlayerSkills read = PlayerSkills.CODEC.parse(JsonOps.INSTANCE, PlayerSkills.CODEC.encodeStart(JsonOps.INSTANCE, second).getOrThrow()).getOrThrow();
        check(h, read.equals(second), "kept in the save: " + read);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void anOldSaveGivesTheFirstSet(GameTestHelper h) {
        var old = com.google.gson.JsonParser.parseString("{\"learned\":{\"ctdmod:inner_fist\":30},\"slots\":[\"\",\"ctdmod:inner_fist\",\"\"]}");
        PlayerSkills read = PlayerSkills.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow();
        check(h, read.set() == 0 && read.at(1).equals(Optional.of(FIST)) && read.at(0).isEmpty() && read.uses(FIST) == 30, "nothing is lost: " + read);
        check(h, read.isEmpty(1) && read.isEmpty(2), "the others are empty");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aSetChangesOnceASecond(GameTestHelper h) {
        ServerPlayer p = caster(h);
        SkillCaster c = SkillCaster.of(p);
        check(h, !c.changeSet(0) && !c.changeSet(3), "nothing to change");
        check(h, c.cast(0, 0) && c.changeSet(1) && c.isCasting(), "the skill under way goes on");
        check(h, c.refusal(0).equals(Optional.of(Refusal.EMPTY)), "nothing is in the second set");
        ticks(c, SkillCaster.SET_DELAY / 2);
        check(h, !c.changeSet(0) && SkillKnowledge.of(p).set() == 1, "too early");
        ticks(c, SkillCaster.SET_DELAY / 2);
        check(h, c.changeSet(0) && c.cast(0, 0), "a second later");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void anEarlyPressDoesNotCastFromTheOtherSet(GameTestHelper h) {
        ServerPlayer p = caster(h);
        SkillKnowledge.set(p, SkillKnowledge.of(p).equip(1, 0, Optional.of(FIST)));
        SkillCaster c = SkillCaster.of(p);
        c.ask(0, 0);
        ticks(c, LENGTH - 2);
        c.ask(0, 0);
        c.changeSet(1);
        ticks(c, 4);
        check(h, !c.isCasting() && near(qi(p), ALL * 0.94f), "the press is forgotten with its set");
        h.succeed();
    }
}
