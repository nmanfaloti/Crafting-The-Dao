package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;

import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;

import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.mastery.Deed;
import net.ctd.ctdmod.combat.mastery.Deeds;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.mastery.MasteryRules;
import net.ctd.ctdmod.combat.mastery.StyleMastery;
import net.ctd.ctdmod.combat.mastery.StyleProgress;
import net.ctd.ctdmod.combat.style.CombatStyle;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.PlayerStyles;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** What comes of being faithful to a style: see docs/specs/combat-mastery.md. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class MasteryGameTests {
    /** Gives a style, and makes someone this good at it. */
    static void master(ServerPlayer p, String style, MasteryLevel level) {
        int points = MasteryRules.of(p.registryAccess()).asks(level);
        StyleKnowledge.set(p, StyleKnowledge.of(p).with(style).with(style, new StyleProgress(level, points)));
    }

    /** Someone who fights in this style, with this level and these points. */
    private static ServerPlayer adept(GameTestHelper h, String style, MasteryLevel level, int points) {
        ServerPlayer p = player(h);
        unprotected(p);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("ctdmod:mortal_" + CombatStyles.weapon(style)))));
        StyleKnowledge.set(p, StyleKnowledge.of(p).with(style).with(style, new StyleProgress(level, points)));
        ticks(Fighter.of(p), 1);
        check(h, Fighter.of(p).style().equals(style), "the style is " + Fighter.of(p).style());
        return p;
    }

    private static StyleProgress progress(ServerPlayer p) { return StyleKnowledge.of(p).progress(Fighter.of(p).style()); }

    private static void passes(ServerPlayer p, int ticks) { for (int i = 0; i < ticks; i++) StyleMastery.tick(p); }

    private static void tell(ServerPlayer p, Deed deed, LivingEntity other, int times) {
        for (int i = 0; i < times; i++) { Deeds.tell(p, deed, other, new Object()); passes(p, 1); }
    }

    private static WanderingCultivator foe(GameTestHelper h, double x, DuelSkill skill) {
        WanderingCultivator foe = cultivator(h, x, 7.5, skill, "sword");
        foe.setNoAi(true);
        return foe;
    }

    // ------------------------------------------------------------------ the points

    @GameTest(template = "empty")
    public static void deedsGivePoints(GameTestHelper h) {
        ServerPlayer p = adept(h, SWALLOW, MasteryLevel.INITIATE, 0);
        Husk husk = mob(h, EntityType.HUSK, p, 0, 2);
        tell(p, Deed.BREAK, husk, 1);
        check(h, progress(p).points() == 6, "a broken posture, not " + progress(p).points());
        tell(p, Deed.BREAK, husk, 1);
        check(h, progress(p).points() == 9, "half for the same again, not " + progress(p).points());
        tell(p, Deed.DEFLECT, husk, 1);
        tell(p, Deed.DODGE, husk, 1);
        tell(p, Deed.COUNTER, husk, 1);
        check(h, progress(p).points() == 21, "three others, not " + progress(p).points());
        tell(p, Deed.BREAK, husk, 1);
        check(h, progress(p).points() == 27, "whole again once three others were done, not " + progress(p).points());
        for (int i = 0; i < 10; i++) { tell(p, Deed.BREAK, husk, 1); tell(p, Deed.DEFLECT, husk, 1); }
        check(h, progress(p).points() == 40, "one enemy gives no more, not " + progress(p).points());
        tell(p, Deed.DEFEAT, husk, 1);
        check(h, progress(p).points() == 42, "but for their fall, not " + progress(p).points());
        WanderingCultivator master = foe(h, 4.5, DuelSkill.MASTER), disciple = foe(h, 6.5, DuelSkill.DISCIPLE);
        tell(p, Deed.DEFEAT, master, 1);
        tell(p, Deed.DEFEAT, disciple, 1);
        check(h, progress(p).points() == 117, "cultivators are worth what they are, not " + progress(p).points());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void someGiveNothing(GameTestHelper h) {
        ServerPlayer p = adept(h, SWALLOW, MasteryLevel.INITIATE, 0), friend = player(h);
        tell(p, Deed.BREAK, friend, 3);
        tell(p, Deed.DEFEAT, friend, 1);
        tell(p, Deed.BREAK, mob(h, EntityType.PIG, p, 0, 2), 1);
        check(h, progress(p).points() == 0, "nothing from friends and beasts");
        StyleKnowledge.set(p, StyleKnowledge.of(p).using("sword"));
        ticks(Fighter.of(p), 1);
        tell(p, Deed.BREAK, mob(h, EntityType.HUSK, p, 0, 2), 1);
        check(h, StyleKnowledge.of(p).made().get("sword") == null && StyleKnowledge.of(p).progress(SWALLOW).points() == 0, "nothing without a style");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void whatOnlyTakesBlowsTeachesTheBeginning(GameTestHelper h) {
        ServerPlayer p = adept(h, SWALLOW, MasteryLevel.INITIATE, 298);
        WanderingCultivator bag = foe(h, 4.5, DuelSkill.MASTER), other = foe(h, 6.5, DuelSkill.MASTER);
        bag.makeIdle();
        other.makeIdle();
        tell(p, Deed.BREAK, bag, 1);
        check(h, progress(p).equals(new StyleProgress(MasteryLevel.ADEPT, 300)), "as far as adept, not " + progress(p));
        tell(p, Deed.BREAK, other, 1);
        check(h, progress(p).points() == 300, "and no further");
        ServerPlayer trying = adept(h, SWALLOW, MasteryLevel.ADEPT, 1200);
        tell(trying, Deed.DODGE, bag, 5);
        check(h, progress(trying).level() == MasteryLevel.ADEPT, "nor for a trial");
        h.succeed();
    }

    /** The same through a true fight: a blow that kills. */
    @GameTest(template = "empty")
    public static void aTrueFallCounts(GameTestHelper h) {
        ServerPlayer p = adept(h, SWALLOW, MasteryLevel.INITIATE, 0);
        Husk husk = mob(h, EntityType.HUSK, p, 0, 2);
        husk.setHealth(1);
        Fighter f = Fighter.of(p);
        click(f);
        ticks(f, f.rules().strikes().getFirst().to());
        check(h, husk.isDeadOrDying() && progress(p).points() == 2, "one enemy: " + progress(p).points());
        h.succeed();
    }

    /** The posture told broken, and the execution after it. */
    @GameTest(template = "empty")
    public static void aTrueExecutionCounts(GameTestHelper h) {
        ServerPlayer p = adept(h, SWALLOW, MasteryLevel.INITIATE, 0);
        WanderingCultivator foe = foe(h, 4.5, DuelSkill.MASTER);
        foe.moveTo(p.getX(), p.getY(), p.getZ() + 2, 180, 0);
        Fighter f = Fighter.of(p), him = Fighter.of(foe);
        him.tick(true);
        him.posture().set(1);
        click(f);
        ticks(f, f.rules().strikes().getFirst().to());
        check(h, progress(p).points() == 6, "the broken posture: " + progress(p).points());
        ticks(f, 30);
        click(f);
        ticks(f, 30);
        check(h, progress(p).points() == 12, "then the execution: " + progress(p).points());
        foe.discard();
        h.succeed();
    }

    // ------------------------------------------------------------------ what the levels open

    @GameTest(template = "empty")
    public static void theSecretWaitsForMasters(GameTestHelper h) {
        ServerPlayer p = adept(h, SWALLOW, MasteryLevel.ADEPT, 1199);
        qi(p, 500, 60);
        Fighter f = Fighter.of(p);
        CombatStyle rules = f.rules();
        check(h, !f.press(CombatInput.SECRET) && f.action() == null, "not yet");
        check(h, qi(p) == 500 && f.tired(rules.secret().orElseThrow()) == 0, "and nothing is spent");
        master(p, SWALLOW, MasteryLevel.MASTER);
        check(h, f.press(CombatInput.SECRET), "a master may");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void adeptsRestLess(GameTestHelper h) {
        ServerPlayer p = adept(h, SWALLOW, MasteryLevel.INITIATE, 0);
        CombatStyle rules = Fighter.of(p).rules();
        var technique = rules.technique().orElseThrow();
        var secret = rules.secret().orElseThrow();
        check(h, StyleMastery.rest(p, SWALLOW, rules, technique) == technique.rest(), "whole at first");
        master(p, SWALLOW, MasteryLevel.ADEPT);
        check(h, StyleMastery.rest(p, SWALLOW, rules, technique) == Math.round(technique.rest() * 0.8f), "a fifth sooner");
        check(h, StyleMastery.rest(p, SWALLOW, rules, secret) == secret.rest(), "the secret one as before");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyStyleHasItsMastery(GameTestHelper h) {
        ServerPlayer p = player(h);
        for (String style : CombatStyles.learnable(p.registryAccess()).toList()) {
            CombatStyle rules = CombatStyles.get(p.registryAccess(), style);
            check(h, rules.mastery().trials().keySet().equals(java.util.Set.of(MasteryLevel.MASTER, MasteryLevel.UNITY)), "two trials for " + style);
            check(h, rules.mastery().secret().isPresent() && !rules.mastery().secret().equals(rules.secret()), "a stronger secret for " + style);
            master(p, style, MasteryLevel.MASTER);
            check(h, StyleMastery.secret(p, style, rules).equals(rules.secret()), "a master has the usual one of " + style);
            master(p, style, MasteryLevel.UNITY);
            check(h, StyleMastery.secret(p, style, rules).equals(rules.mastery().secret()), "and later the other of " + style);
        }
        h.succeed();
    }

    /** Every stronger secret can be done to its end. */
    @GameTest(template = "empty")
    public static void theStrongerSecretsAreDone(GameTestHelper h) {
        for (String style : List.of(SWALLOW, "spear/dragon", "gauntlets/extremes", "katana/lightning", "scythe/harvest", "daggers/claws", "bow/moon")) {
            ServerPlayer p = adept(h, style, MasteryLevel.UNITY, 3000);
            Fighter f = Fighter.of(p);
            check(h, f.press(CombatInput.SECRET), "it starts: " + style);
            f.press(CombatInput.RELEASE);
            for (int i = 0; i < 200 && f.action() != null; i++) { p.setOnGround(true); ticks(f, 1); }
            check(h, f.action() == null, "it ends: " + style);
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ the trials

    /** What is done during a trial, in front of a master and four husks. */
    @FunctionalInterface
    private interface Fight { void go(ServerPlayer p, WanderingCultivator master, List<Husk> husks); }

    /** Tells whether the trial was won; the bar is full, or not, when it starts. */
    private static boolean wins(GameTestHelper h, String style, MasteryLevel from, Fight fight) {
        MasteryLevel next = from.next();
        ServerPlayer p = adept(h, style, from, 0);
        StyleKnowledge.set(p, StyleKnowledge.of(p).with(style, new StyleProgress(from, MasteryRules.of(p.registryAccess()).asks(next))));
        WanderingCultivator master = foe(h, 4.5, DuelSkill.MASTER);
        List<Husk> husks = List.of(mob(h, EntityType.HUSK, p, -1, 2), mob(h, EntityType.HUSK, p, 0, 2), mob(h, EntityType.HUSK, p, 1, 2), mob(h, EntityType.HUSK, p, 2, 2));
        fight.go(p, master, husks);
        passes(p, 2);
        boolean won = progress(p).level() == next;
        check(h, won || progress(p).level() == from, "one level at a time");
        master.discard();
        husks.forEach(Husk::discard);
        return won;
    }

    private static void trial(GameTestHelper h, String style, MasteryLevel from, Fight good, Fight bad) {
        check(h, wins(h, style, from, good), style + " after " + from + " is won");
        check(h, !wins(h, style, from, bad), style + " after " + from + " is lost");
    }

    /** One blow that touches this many. */
    private static void sweep(ServerPlayer p, List<Husk> husks, int many) {
        Object blow = new Object();
        husks.stream().limit(many).forEach(husk -> Deeds.tell(p, Deed.LAND, husk, blow));
        passes(p, 1);
    }

    @GameTest(template = "empty")
    public static void theTrialsOfMasters(GameTestHelper h) {
        MasteryLevel from = MasteryLevel.ADEPT;
        trial(h, SWALLOW, from, (p, m, all) -> tell(p, Deed.DODGE, all.getFirst(), 3),
                (p, m, all) -> { tell(p, Deed.DODGE, all.getFirst(), 2); tell(p, Deed.WOUNDED, m, 1); tell(p, Deed.DODGE, all.getFirst(), 2); });
        trial(h, "spear/dragon", from, (p, m, all) -> { for (Husk husk : all.subList(0, 3)) { tell(p, Deed.SLAM, husk, 1); passes(p, 700); } },
                (p, m, all) -> { for (Husk husk : all) { tell(p, Deed.SLAM, husk, 1); passes(p, 1300); } });
        trial(h, "gauntlets/extremes", from, (p, m, all) -> { for (Husk husk : all.subList(0, 3)) { tell(p, Deed.BREAK, husk, 1); passes(p, 400); } },
                (p, m, all) -> { for (Husk husk : all) { tell(p, Deed.BREAK, husk, 1); passes(p, 700); } });
        trial(h, "katana/lightning", from, (p, m, all) -> tell(p, Deed.COUNTER, m, 3),
                (p, m, all) -> { tell(p, Deed.COUNTER, m, 2); tell(p, Deed.WOUNDED, m, 1); tell(p, Deed.COUNTER, m, 1); });
        trial(h, "scythe/harvest", from, (p, m, all) -> { for (int i = 0; i < 3; i++) sweep(p, all, 4); },
                (p, m, all) -> { for (int i = 0; i < 6; i++) sweep(p, all, 3); });
        trial(h, "daggers/claws", from, (p, m, all) -> tell(p, Deed.LAND, m, 20),
                (p, m, all) -> { tell(p, Deed.LAND, m, 19); tell(p, Deed.WOUNDED, m, 1); tell(p, Deed.LAND, m, 19); });
        trial(h, "bow/moon", from, (p, m, all) -> { m.setPos(p.getX(), p.getY(), p.getZ() + 13); tell(p, Deed.ARROW, m, 8); },
                (p, m, all) -> { tell(p, Deed.ARROW, m, 8); m.setPos(p.getX(), p.getY(), p.getZ() + 13); tell(p, Deed.ARROW, m, 7); tell(p, Deed.MISS, null, 1); tell(p, Deed.ARROW, m, 7); });
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void theTrialsOfUnity(GameTestHelper h) {
        MasteryLevel from = MasteryLevel.MASTER;
        trial(h, SWALLOW, from, (p, m, all) -> { tell(p, Deed.LAND, m, 5); tell(p, Deed.DEFEAT, m, 1); },
                (p, m, all) -> { tell(p, Deed.LAND, m, 5); tell(p, Deed.GUARD, null, 1); tell(p, Deed.DEFEAT, m, 1); });
        trial(h, "spear/dragon", from, (p, m, all) -> { tell(p, Deed.SLAM, m, 3); tell(p, Deed.DEFEAT, m, 1); },
                (p, m, all) -> { tell(p, Deed.SLAM, m, 2); tell(p, Deed.DEFEAT, m, 1); });
        trial(h, "gauntlets/extremes", from, (p, m, all) -> { tell(p, Deed.LAND, m, 5); tell(p, Deed.DEFEAT, m, 1); },
                (p, m, all) -> { tell(p, Deed.LAND, m, 5); tell(p, Deed.EVADE, null, 1); tell(p, Deed.DEFEAT, m, 1); });
        trial(h, "katana/lightning", from, (p, m, all) -> { tell(p, Deed.LAND, m, 5); passes(p, 1700); Deeds.tell(p, Deed.EXECUTE, m); tell(p, Deed.DEFEAT, m, 1); },
                (p, m, all) -> { Deeds.tell(p, Deed.EXECUTE, m); passes(p, 20); tell(p, Deed.DEFEAT, m, 1); });
        trial(h, "scythe/harvest", from, (p, m, all) -> {
            WanderingCultivator one = foe(h, 2.5, DuelSkill.DISCIPLE), two = foe(h, 6.5, DuelSkill.DISCIPLE);
            for (WanderingCultivator each : List.of(one, two, m)) tell(p, Deed.LAND, each, 1);
            tell(p, Deed.DEFEAT, m, 1);
            one.discard();
            two.discard();
        }, (p, m, all) -> { all.forEach(husk -> tell(p, Deed.LAND, husk, 1)); tell(p, Deed.LAND, m, 1); tell(p, Deed.DEFEAT, m, 1); });
        trial(h, "daggers/claws", from, (p, m, all) -> { tell(p, Deed.BREAK, m, 2); tell(p, Deed.EXECUTE, m, 1); tell(p, Deed.DEFEAT, m, 1); },
                (p, m, all) -> { tell(p, Deed.BREAK, m, 2); tell(p, Deed.DEFEAT, m, 1); });
        trial(h, "bow/moon", from, (p, m, all) -> { tell(p, Deed.ARROW, m, 5); tell(p, Deed.DEFEAT, m, 1); },
                (p, m, all) -> { tell(p, Deed.ARROW, m, 5); tell(p, Deed.WOUNDED, m, 1); tell(p, Deed.DEFEAT, m, 1); });
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aTrialNeedsAFullBar(GameTestHelper h) {
        ServerPlayer p = adept(h, SWALLOW, MasteryLevel.ADEPT, 300);
        Husk husk = mob(h, EntityType.HUSK, p, 0, 2);
        check(h, StyleMastery.trial(p, SWALLOW).isEmpty(), "not open");
        tell(p, Deed.DODGE, husk, 6);
        check(h, progress(p).level() == MasteryLevel.ADEPT, "nothing is won yet");
        ServerPlayer expert = adept(h, SWALLOW, MasteryLevel.ADEPT, 3500);
        tell(expert, Deed.DODGE, husk, 3);
        check(h, progress(expert).level() == MasteryLevel.MASTER && progress(expert).points() >= 3500, "the points beyond wait, and one trial is one level");
        check(h, StyleMastery.trial(expert, SWALLOW).isPresent(), "the next one is open at once");
        h.succeed();
    }

    // ------------------------------------------------------------------ the commands

    private static void command(ServerPlayer p, String command) { p.getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4).withSuppressedOutput(), "ctd dev " + command); }

    @GameTest(template = "empty")
    public static void commandsTeachAndForget(GameTestHelper h) {
        ServerPlayer p = player(h);
        List<String> all = CombatStyles.learnable(p.registryAccess()).toList();
        command(p, "style all");
        check(h, StyleKnowledge.of(p).learned().containsAll(all), "all are learned");
        command(p, "mastery all master");
        check(h, all.stream().allMatch(style -> StyleMastery.level(p, style) == MasteryLevel.MASTER), "and mastered");
        command(p, "style " + SWALLOW);                                  // the one they fight with: all of them share the sword
        command(p, "forget " + SWALLOW);
        PlayerStyles left = StyleKnowledge.of(p);
        check(h, !left.knows(SWALLOW) && left.of("sword").equals("sword") && left.progress(SWALLOW).equals(StyleProgress.NONE), "one is forgotten, with its mastery");
        check(h, left.learned().size() == all.size() - 1, "and only that one");
        command(p, "forget nothing");
        check(h, StyleKnowledge.of(p).equals(left), "an unknown name changes nothing");
        command(p, "forget all");
        check(h, StyleKnowledge.of(p).equals(PlayerStyles.NONE), "nothing is left");
        command(p, "style " + SWALLOW);
        command(p, "style sword");
        check(h, StyleKnowledge.of(p).knows(SWALLOW) && StyleKnowledge.of(p).of("sword").equals("sword"), "plain fight, the style still known");
        h.succeed();
    }

    // ------------------------------------------------------------------ what is kept

    @GameTest(template = "empty")
    public static void masteryIsKept(GameTestHelper h) {
        PlayerStyles styles = PlayerStyles.NONE.with(SWALLOW).with(SWALLOW, new StyleProgress(MasteryLevel.ADEPT, 740));
        var saved = PlayerStyles.CODEC.encodeStart(JsonOps.INSTANCE, styles).getOrThrow();
        check(h, PlayerStyles.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow().equals(styles), "saved and read again");
        JsonObject old = saved.getAsJsonObject().deepCopy();
        old.remove("mastery");
        check(h, PlayerStyles.CODEC.parse(JsonOps.INSTANCE, old).getOrThrow().equals(new PlayerStyles(styles.learned(), styles.chosen(), Map.of())), "older worlds are read");
        ServerPlayer p = player(h), again = player(h);
        StyleKnowledge.set(p, styles);
        again.restoreFrom(p, false);
        net.neoforged.neoforge.event.EventHooks.onPlayerClone(again, p, true);
        check(h, StyleKnowledge.of(again).progress(SWALLOW).points() == 740, "kept after death");
        check(h, StyleKnowledge.of(again).using("sword").with("spear/dragon").progress(SWALLOW).points() == 740, "and through other choices");
        h.succeed();
    }
}
