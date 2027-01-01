package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import java.util.List;

import net.ctd.ctdmod.combat.Blows;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.foe.path.CultivatorPath;
import net.ctd.ctdmod.combat.foe.world.ArrivalRules;
import net.ctd.ctdmod.combat.foe.world.CultivatorArrivals;
import net.ctd.ctdmod.combat.foe.world.Visit;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.style.PlayerStyles;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Whom one meets in the wild, and what they want: see docs/specs/wandering-cultivators.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class WandererGameTests {
    /** Long enough for anyone to have looked around. */
    private static final int LOOKS = 40;

    private static ResourceLocation path(String name) { return ResourceLocation.parse("ctdmod:" + name); }

    private static WanderingCultivator one(GameTestHelper h, double x, double z, String path, boolean hostile) {
        WanderingCultivator one = cultivator(h, x, z, DuelSkill.DISCIPLE, "sword");
        one.take(path(path), hostile);
        return one;
    }

    private static ServerPlayer passer(GameTestHelper h, double x, double z) {
        ServerPlayer p = player(h, x, z, 0, GameType.SURVIVAL);
        unprotected(p);
        return p;
    }

    private static void strike(ServerPlayer p, WanderingCultivator one) { one.hurt(p.damageSources().playerAttack(p), 1); }

    // ------------------------------------------------------------------ whom they attack

    @GameTest(template = "empty")
    public static void theHostileAttackOnSight(GameTestHelper h) {
        ServerPlayer p = passer(h, 4.5, 1.5);
        WanderingCultivator demon = one(h, 4.5, 7.5, "demonic", true);
        h.succeedWhen(() -> check(h, demon.getTarget() == p, "a player in sight, not " + demon.getTarget()));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void thePeacefulOnlyStrikeBack(GameTestHelper h) {
        ServerPlayer p = passer(h, 4.5, 1.5), other = passer(h, 1.5, 1.5);
        List<WanderingCultivator> all = List.of(one(h, 2.5, 7.5, "orthodox", false), one(h, 4.5, 7.5, "hermit", false), one(h, 6.5, 7.5, "unorthodox", false));
        h.runAfterDelay(LOOKS, () -> {
            check(h, all.stream().allMatch(one -> one.getTarget() == null && !Blows.mayHit(one, p)), "they leave everyone alone");
            strike(p, all.getFirst());
        });
        h.runAfterDelay(LOOKS + 10, () -> {
            check(h, all.getFirst().getTarget() == p && Blows.mayHit(all.getFirst(), p), "whoever strikes is struck");
            check(h, !Blows.mayHit(all.getFirst(), other), "not whoever stands by");
            check(h, all.get(1).getTarget() == null && all.get(2).getTarget() == null, "the others do not care");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theyLetGoOfWhoeverIsFar(GameTestHelper h) {
        ServerPlayer p = passer(h, 4.5, 1.5);
        WanderingCultivator one = one(h, 4.5, 7.5, "orthodox", false);
        h.runAfterDelay(5, () -> strike(p, one));
        h.runAfterDelay(15, () -> {
            check(h, one.getTarget() == p, "angry");
            p.setPos(one.getX(), one.getY() + 40, one.getZ());
        });
        h.runAfterDelay(25, () -> {
            check(h, one.getTarget() == null, "gone");
            Vec3 back = h.absoluteVec(new Vec3(4.5, 2, 1.5));
            p.setPos(back.x, back.y, back.z);
        });
        h.runAfterDelay(25 + LOOKS, () -> {
            check(h, one.getTarget() == null, "and forgiven");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void aDiscipleAndTheirElderDefendEachOther(GameTestHelper h) {
        ServerPlayer p = passer(h, 4.5, 1.5);
        WanderingCultivator elder = one(h, 2.5, 7.5, "orthodox", false), disciple = one(h, 4.5, 7.5, "orthodox", false), stranger = one(h, 6.5, 7.5, "orthodox", false);
        disciple.follow(elder);
        h.runAfterDelay(5, () -> strike(p, disciple));
        h.runAfterDelay(20, () -> {
            check(h, disciple.getTarget() == p && elder.getTarget() == p, "both come");
            check(h, stranger.getTarget() == null, "a stranger does not");
            h.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void theOrthodoxAndTheDemonicFight(GameTestHelper h) {
        WanderingCultivator orthodox = one(h, 4.5, 2.5, "orthodox", false), demon = one(h, 4.5, 6.5, "demonic", true);
        WanderingCultivator hermit = one(h, 1.5, 4.5, "hermit", false), other = one(h, 7.5, 4.5, "unorthodox", true);
        h.succeedWhen(() -> {
            check(h, orthodox.getTarget() == demon && demon.getTarget() == orthodox, "they go for each other");
            check(h, orthodox.getHealth() < orthodox.getMaxHealth() || demon.getHealth() < demon.getMaxHealth(), "and draw blood");
            check(h, hermit.getTarget() == null && other.getTarget() == null, "the others stay out of it");
        });
    }

    // ------------------------------------------------------------------ who comes

    @GameTest(template = "empty")
    public static void thePathGivesWhoTheyAre(GameTestHelper h) {
        RandomSource random = RandomSource.create(1);
        int hostile = 0;
        for (var path : CultivatorPath.all(h.getLevel().registryAccess())) {
            int attack = 0;
            java.util.Map<String, Integer> weapons = new java.util.TreeMap<>();
            for (int i = 0; i < 100; i++) {
                WanderingCultivator one = CTDEntities.WANDERING_CULTIVATOR.get().create(h.getLevel());
                one.beBorn(path, DuelSkill.EXPERT, random);
                check(h, one.pathId().equals(path.key().location()) && one.skill() == DuelSkill.EXPERT, "born on their path");
                attack += one.isHostile() ? 1 : 0;
                weapons.merge(net.ctd.ctdmod.combat.style.CombatStyles.of(one.getMainHandItem()).orElseThrow(), 1, Integer::sum);
            }
            switch (path.key().location().getPath()) {
                case "demonic" -> {
                    check(h, attack == 100, "always");
                    check(h, weapons.size() == 2 && weapons.get("scythe") > 60 && weapons.containsKey("daggers"), "the scythe above all, not " + weapons);
                }
                case "unorthodox" -> { hostile = attack; check(h, attack > 30 && attack < 70, "some of them, not " + attack);
                    check(h, weapons.size() == 6 && weapons.get("gauntlets") > 35, "their fists more than the rest, not " + weapons); }
                default -> check(h, attack == 0 && weapons.size() == 6, "never, and with any weapon: " + weapons);
            }
        }
        check(h, hostile > 0, "the unorthodox are there");
        h.succeed();
    }

    /** Out of a hundred masters, experts and disciples of each path: what they wear. */
    @GameTest(template = "empty")
    public static void someHaveFoundArmour(GameTestHelper h) {
        var outfits = h.getLevel().registryAccess().registryOrThrow(net.ctd.ctdmod.core.definition.CTDRegistries.OUTFIT);
        java.util.Map<DuelSkill, Integer> wearers = java.util.Map.of(DuelSkill.DISCIPLE, 25, DuelSkill.EXPERT, 50, DuelSkill.MASTER, 100);
        for (var path : CultivatorPath.all(h.getLevel().registryAccess())) {
            for (DuelSkill skill : DuelSkill.values()) {
                var armour = path.value().armour().get(skill);
                int dressed = 0, best = 0;
                for (int i = 0; i < 100; i++) {
                    dressed += armour.pick((i + 0.5f) / 100, 0).isPresent() ? 1 : 0;
                    ResourceLocation outfit = armour.pick(0, (i + 0.5f) / 100).orElseThrow();
                    check(h, outfits.containsKey(outfit), "there is no " + outfit);
                    best += outfits.get(outfit).drops() < 0.03f ? 1 : 0;
                }
                check(h, dressed == wearers.get(skill), path.key().location() + " " + skill + ": " + dressed);
                check(h, best == (skill == DuelSkill.MASTER ? 5 : 0), "one master out of twenty in the highest rank, not " + best);
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void armourIsKeptAndOnlySeen(GameTestHelper h) {
        WanderingCultivator one = one(h, 4.5, 4.5, "orthodox", false);
        check(h, one.outfit().isEmpty(), "in the clothes of their path");
        one.wear(path("robe_divine"));
        check(h, one.getArmorValue() == 0, "it does not make them harder to beat");
        CompoundTag tag = new CompoundTag();
        one.saveWithoutId(tag);
        WanderingCultivator again = CTDEntities.WANDERING_CULTIVATOR.get().create(h.getLevel());
        again.load(tag);
        check(h, again.outfit().equals(java.util.Optional.of(path("robe_divine"))), "still in it, not " + again.outfit());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theHourTellsThePath(GameTestHelper h) {
        var registries = h.getLevel().registryAccess();
        for (boolean day : new boolean[] {true, false}) {
            java.util.Map<String, Integer> met = new java.util.TreeMap<>();
            for (int i = 0; i < 100; i++) met.merge(CultivatorArrivals.path(registries, day, (i + 0.5f) / 100).key().location().getPath(), 1, Integer::sum);
            check(h, met.equals(day ? java.util.Map.of("orthodox", 50, "unorthodox", 30, "demonic", 10, "hermit", 10)
                    : java.util.Map.of("orthodox", 15, "unorthodox", 30, "demonic", 45, "hermit", 10)), (day ? "by day " : "by night ") + met);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theMasteryTellsTheSkill(GameTestHelper h) {
        ArrivalRules rules = ArrivalRules.of(h.getLevel().registryAccess());
        int[][] expected = {{85, 15, 0}, {60, 35, 5}, {35, 45, 20}, {20, 45, 35}};
        for (MasteryLevel level : MasteryLevel.values()) {
            int[] met = new int[3];
            for (int i = 0; i < 100; i++) met[rules.skill(level, (i + 0.5f) / 100).ordinal()]++;
            check(h, java.util.Arrays.equals(met, expected[level.ordinal()]), level + " meets " + java.util.Arrays.toString(met));
        }
        check(h, DuelSkill.DISCIPLE.better(1) == DuelSkill.EXPERT && DuelSkill.MASTER.better(1) == DuelSkill.MASTER, "a hermit is better, as far as one can be");
        ServerPlayer p = player(h);
        check(h, StyleKnowledge.of(p).best() == MasteryLevel.INITIATE, "nothing known");
        MasteryGameTests.master(p, "spear/dragon", MasteryLevel.MASTER);
        MasteryGameTests.master(p, SWALLOW, MasteryLevel.ADEPT);
        check(h, StyleKnowledge.of(p).best() == MasteryLevel.MASTER, "the best of them counts");
        StyleKnowledge.set(p, PlayerStyles.NONE);
        h.succeed();
    }

    // ------------------------------------------------------------------ where, and for how long

    @GameTest(template = "empty")
    public static void onlyNaturalGroundUnderTheSky(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos ground = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, h.absolutePos(new BlockPos(4, 0, 4))).below();
        BlockPos stands = ground.above();
        level.setBlockAndUpdate(ground, Blocks.GRASS_BLOCK.defaultBlockState());
        check(h, CultivatorArrivals.isPlace(level, stands), "grass under the sky");
        level.setBlockAndUpdate(ground, Blocks.OAK_PLANKS.defaultBlockState());
        check(h, !CultivatorArrivals.isPlace(level, stands), "not a floor");
        level.setBlockAndUpdate(ground, Blocks.GRASS_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(stands, Blocks.WATER.defaultBlockState());
        check(h, !CultivatorArrivals.isPlace(level, stands), "not in water");
        level.setBlockAndUpdate(stands, Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(stands.above(), Blocks.STONE.defaultBlockState());
        check(h, !CultivatorArrivals.isPlace(level, stands), "not without room");
        level.setBlockAndUpdate(stands.above(), Blocks.AIR.defaultBlockState());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void neverMoreThanAFew(GameTestHelper h) {
        ServerPlayer p = player(h);
        ArrivalRules real = ArrivalRules.of(h.getLevel().registryAccess());
        // the other tests are not far
        ArrivalRules near = new ArrivalRules(real.every(), real.chance(), real.nearest(), real.farthest(), real.most(), 6, real.skills(), real.leaves());
        check(h, real.most() == 3 && CultivatorArrivals.hasRoom(p, near), "nobody yet");
        for (int i = 0; i < real.most(); i++) {
            check(h, CultivatorArrivals.hasRoom(p, near), "room for one more than " + i);
            one(h, 2.5 + 2 * i, 4.5, "hermit", false).setNoAi(true);
        }
        check(h, !CultivatorArrivals.hasRoom(p, near), "enough");
        h.succeed();
    }

    /** What the clock of the world told when they were last seen, and last fought. */
    private static WanderingCultivator visitor(GameTestHelper h, long seen, long fought) {
        WanderingCultivator one = one(h, 4.5, 6.5, "hermit", false);
        long now = h.getLevel().getGameTime();
        CompoundTag tag = new CompoundTag(), visit = new CompoundTag();
        visit.putLong("Seen", now - seen);
        visit.putLong("Fought", now - fought);
        tag.put("Visit", visit);
        one.visit(Visit.load(tag));
        one.setNoAi(true);
        return one;
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void visitorsGoAway(GameTestHelper h) {
        ServerPlayer p = player(h);
        WanderingCultivator alone = visitor(h, 6100, 0), bored = visitor(h, 0, 24100), busy = visitor(h, 0, 100), summoned = one(h, 2.5, 6.5, "hermit", false);
        p.moveTo(p.getX(), p.getY(), p.getZ());
        h.runAfterDelay(LOOKS, () -> {
            check(h, alone.isRemoved(), "left alone for too long");
            check(h, !bored.isRemoved(), "not while someone looks");
            check(h, !busy.isRemoved() && !summoned.isRemoved(), "the others stay");
            for (int x = 0; x < 9; x++) for (int y = 2; y < 6; y++) h.setBlock(new BlockPos(x, y, 5), Blocks.STONE);
            Vec3 behind = h.absoluteVec(new Vec3(4.5, 2, 2.5));
            p.setPos(behind.x, behind.y, behind.z);
        });
        h.runAfterDelay(2 * LOOKS, () -> {
            check(h, bored.isRemoved() && !busy.isRemoved(), "gone out of sight");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void whoTheyAreIsKept(GameTestHelper h) {
        WanderingCultivator one = one(h, 4.5, 4.5, "hermit", false);
        one.visit(new Visit(h.getLevel().getGameTime()));
        CompoundTag tag = new CompoundTag();
        one.addAdditionalSaveData(tag);
        WanderingCultivator again = CTDEntities.WANDERING_CULTIVATOR.get().create(h.getLevel());
        again.readAdditionalSaveData(tag);
        check(h, again.pathId().equals(path("hermit")) && !again.isHostile() && tag.contains("Visit"), "the same one");
        for (String key : List.of("Path", "Hostile", "Visit")) tag.remove(key);
        WanderingCultivator old = CTDEntities.WANDERING_CULTIVATOR.get().create(h.getLevel());
        old.readAdditionalSaveData(tag);
        check(h, old.pathId().equals(path("unorthodox")) && old.isHostile(), "those of older worlds go on as before");
        h.succeed();
    }
}
