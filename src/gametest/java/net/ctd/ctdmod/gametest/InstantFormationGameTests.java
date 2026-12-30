package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;
import static net.ctd.ctdmod.gametest.FormationScene.formation;
import static net.ctd.ctdmod.gametest.FormationScene.play;
import static net.ctd.ctdmod.gametest.SkillGameTests.qi;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationGuard;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationProgress;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.brief.BriefCenter;
import net.ctd.ctdmod.formation.brief.BriefFormations;
import net.ctd.ctdmod.skill.PlayerSkills;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.SkillKnowledge;
import net.ctd.ctdmod.skill.Skills;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** The formation drawn in the air: which ones, what it costs, how long it acts, and that it leaves nothing behind. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class InstantFormationGameTests {
    /** As the other tests of formations: they share a place, so they never run together. */
    private static final String BATCH = "formations";
    static final ResourceLocation SKILL = ResourceLocation.fromNamespaceAndPath("ctdmod", "instant_formation");
    /** First level of the fifth realm. */
    static final int FIFTH = 17;
    /** Of its JSON. */
    static final int STRIKE = 12, LENGTH = 19, LASTS = 160, LONGER = 20;
    static final float ALL = SkillGameTests.ALL;
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);
    private static final BlockPos BESIDE = new BlockPos(6, 2, 4);
    private static final Set<String> USELESS = Set.of("teleportation", "great_protection", "spirit_source", "phantom_wall", "storage", "eternal_spring", "time_river", "qi_gathering");

    static ServerPlayer caster(FormationScene s, String role, FormationLevel mastery) {
        ServerPlayer p = s.player(role, mastery, CENTER);
        qi(p, ALL, FIFTH);
        SkillKnowledge.set(p, new PlayerSkills(Map.of(SKILL, 0), List.of(Optional.of(SKILL))));
        return p;
    }

    static SkillEffect effect(ServerPlayer p) { return Skills.get(p.registryAccess(), SKILL).orElseThrow().effect(); }
    static void choose(ServerPlayer p, String name) { effect(p).choose(p, formation(name).location()); }
    static void ticks(ServerPlayer p, int n) { for (int i = 0; i < n; i++) SkillCaster.of(p).tick(); }

    /** Time passes for the formation that was drawn. */
    static void act(FormationScene s, ServerPlayer p, int n) {
        for (int i = 0; i < n; i++) {
            s.ticks(1);
            BriefFormations.of(p).ifPresent(BriefCenter::serverTick);
        }
    }

    static FormationRunner draw(GameTestHelper h, ServerPlayer p) {
        check(h, SkillCaster.of(p).cast(0, 0), "cast: " + SkillCaster.of(p).refusal(0) + SkillCaster.of(p).obstacle(0));
        ticks(p, LENGTH);
        FormationRunner runner = BriefFormations.of(p).map(BriefCenter::runner).orElse(null);
        check(h, runner != null && runner.isActive() && !SkillCaster.of(p).isCasting(), "it acts");
        return runner;
    }

    static boolean isPaid(ServerPlayer p, float share) { return Math.abs(qi(p) - ALL * (1 - share)) < 1; }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = BATCH)
    public static void itActsForAWhileAndLeavesNothing(GameTestHelper h) {
        play(h, "instant", s -> {
            ServerPlayer p = caster(s, "caster", FormationLevel.GRANDMASTER);
            choose(p, "celestial_shield");
            BlockPos core = s.at(CENTER);
            check(h, SkillCaster.of(p).cast(0, 0) && isPaid(p, 0.15f), "a novice one: " + qi(p));
            ticks(p, STRIKE - 1);
            check(h, BriefFormations.of(p).isPresent() && FormationManager.in(s.level).isEmpty(), "it is only being drawn");
            ticks(p, 1);
            FormationRunner runner = BriefFormations.of(p).orElseThrow().runner();
            check(h, runner.isActive() && FormationManager.in(s.level).contains(runner) && FormationCenter.runnerAt(s.level, core).orElse(null) == runner, "it acts");
            check(h, runner.ownerLevel() == FormationLevel.NOVICE, "at the lowest level, whatever theirs is");
            check(h, s.level.getBlockState(core).isAir() && s.level.getBlockEntity(core) == null, "no block");
            check(h, FormationGuard.protecting(s.level, core.below()).isEmpty(), "it protects no block");
            check(h, SkillKnowledge.of(p).uses(SKILL) == 1, "it served");
            ticks(p, LENGTH);
            act(s, p, LASTS - 1);
            check(h, runner.isActive(), "to the end");
            act(s, p, 1);
            check(h, !runner.isActive() && BriefFormations.of(p).isEmpty() && FormationManager.in(s.level).isEmpty() && FormationCenter.runnerAt(s.level, core).isEmpty(), "nothing is left");
            check(h, FormationProgress.levelOf(p) == FormationLevel.GRANDMASTER, "their mastery is theirs");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = BATCH)
    public static void everyFormationOfAFightCanBeDrawn(GameTestHelper h) {
        play(h, "drawn", s -> {
            ServerPlayer p = caster(s, "caster", FormationLevel.GRANDMASTER);
            s.mob(EntityType.HUSK, BESIDE);
            Map<FormationLevel, Float> costs = Map.of(FormationLevel.NOVICE, 0.15f, FormationLevel.INTERMEDIATE, 0.2f, FormationLevel.ADVANCED, 0.25f, FormationLevel.GRANDMASTER, 0.4f);
            var all = p.registryAccess().registryOrThrow(CTDRegistries.FORMATION);
            Set<ResourceLocation> wanted = all.keySet().stream().filter(id -> !USELESS.contains(id.getPath())).collect(Collectors.toSet());
            List<ResourceLocation> choices = effect(p).choices(p);
            check(h, Set.copyOf(choices).equals(wanted) && choices.size() == wanted.size(), "those of a fight: " + choices);
            for (ResourceLocation id : choices) {
                Formation formation = all.getOrThrow(ResourceKey.create(CTDRegistries.FORMATION, id));
                p.setHealth(p.getMaxHealth());
                qi(p, ALL, FIFTH);
                effect(p).choose(p, id);
                check(h, SkillCaster.of(p).cast(0, 0) && isPaid(p, costs.get(formation.minLevel())), id + " costs " + qi(p) + ", " + SkillCaster.of(p).refusal(0));
                ticks(p, LENGTH);
                FormationRunner runner = BriefFormations.of(p).orElseThrow().runner();
                check(h, runner.isActive() && runner.ownerLevel() == formation.minLevel(), id + " acts");
                double edge = runner.shape().reach();
                check(h, edge >= 4 && edge < 5, id + " goes four blocks far: " + edge);
                act(s, p, LASTS);
                check(h, !runner.isActive() && BriefFormations.of(p).isEmpty(), id + " ends");
            }
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = BATCH)
    public static void onlyThoseTheyKnow(GameTestHelper h) {
        play(h, "known", s -> {
            ServerPlayer p = caster(s, "caster", FormationLevel.NOVICE);
            List<ResourceLocation> choices = effect(p).choices(p);
            check(h, choices.contains(formation("nine_thunders").location()) && !choices.contains(formation("blood_sacrifice").location())
                    && !choices.contains(formation("immortal_extermination").location()), "a novice: " + choices);
            check(h, effect(p).choice(p).equals(Optional.of(choices.getFirst())), "the first one, before they choose");
            choose(p, "nine_thunders");
            check(h, effect(p).choice(p).equals(Optional.of(formation("nine_thunders").location())), "the one they chose");
            choose(p, "immortal_extermination");
            check(h, effect(p).choice(p).equals(Optional.of(choices.getFirst())), "not one they do not know");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = BATCH)
    public static void itHurtsTheirEnemiesOnly(GameTestHelper h) {
        play(h, "sharp", s -> {
            ServerPlayer p = caster(s, "caster", FormationLevel.NOVICE);
            Husk husk = s.mob(EntityType.HUSK, BESIDE);
            choose(p, "ten_thousand_swords");
            draw(h, p);
            act(s, p, 100);
            check(h, husk.getHealth() < husk.getMaxHealth(), "the husk is struck");
            check(h, p.getHealth() == p.getMaxHealth(), "not the caster");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = BATCH)
    public static void notOverTheFormationOfAnother(GameTestHelper h) {
        play(h, "taken", s -> {
            ServerPlayer p = caster(s, "caster", FormationLevel.ADVANCED);
            ServerPlayer other = s.player("other", FormationLevel.ADVANCED, BESIDE);
            BlockPos far = new BlockPos(11, 2, 4);
            s.run(other, formation("qi_gathering"), far, 3);
            choose(p, "celestial_shield");
            check(h, SkillCaster.of(p).refusal(0).equals(Optional.of(SkillCaster.Refusal.OBSTACLE)) && !SkillCaster.of(p).cast(0, 0) && isPaid(p, 0), "refused, for nothing");
            s.clear();
            FormationRunner own = s.run(p, formation("qi_gathering"), far, 3);
            draw(h, p);
            check(h, own.isActive(), "their own does not mind");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = BATCH)
    public static void oneAtATimeAndNoneOfTheDead(GameTestHelper h) {
        play(h, "single", s -> {
            ServerPlayer p = caster(s, "caster", FormationLevel.NOVICE);
            choose(p, "celestial_shield");
            FormationRunner first = draw(h, p);
            FormationRunner second = draw(h, p);
            check(h, !first.isActive() && second.isActive() && FormationManager.in(s.level).size() == 1, "the new one ends the old one");
            check(h, SkillCaster.of(p).cast(0, 0), "a third");
            ticks(p, 3);
            SkillCaster.of(p).finish();
            check(h, BriefFormations.of(p).isEmpty() && !second.isActive(), "what is not drawn to the end is lost");
            FormationRunner last = draw(h, p);
            p.die(p.damageSources().generic());
            check(h, !last.isActive() && BriefFormations.of(p).isEmpty(), "it ends with its caster");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = BATCH)
    public static void masteryMakesItLongerAndLarger(GameTestHelper h) {
        play(h, "larger", s -> {
            ServerPlayer p = caster(s, "caster", FormationLevel.NOVICE);
            choose(p, "gravity_domain");
            int[] uses = {0, 25, 75, 175, 350};
            int[] blocks = {4, 4, 5, 5, 6};
            for (int rank = 1; rank <= uses.length; rank++) {
                SkillKnowledge.set(p, new PlayerSkills(Map.of(SKILL, uses[rank - 1]), List.of(Optional.of(SKILL))));
                qi(p, ALL, FIFTH);
                FormationRunner runner = draw(h, p);
                check(h, (int) runner.shape().reach() == blocks[rank - 1], "rank " + rank + " goes " + runner.shape().reach());
                act(s, p, LASTS + LONGER * (rank - 1) - 1);
                check(h, runner.isActive(), "rank " + rank + " still acts");
                act(s, p, 1);
                check(h, !runner.isActive(), "rank " + rank + " ends");
            }
        });
    }
}
