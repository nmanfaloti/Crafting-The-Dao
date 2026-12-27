package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.CombatQi;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationData;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.data.ReserveQi;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Un joueur simulé ne reçoit pas de ticks : les tests appellent {@link ReserveQi#remplir} eux-mêmes. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class ReserveQiGameTests {

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    private static boolean egal(float a, float b) {
        return Math.abs(a - b) < .05F;
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, int royaume) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.removeData(CTDAttachments.RESERVE_MANQUANTE);
        p.removeData(CTDAttachments.RESERVE_PAUSE);
        CultivationUtil.setNiveau(p, (royaume - 1) * CultivationSettings.PALIERS_PER_TIER + 1);
        return p;
    }

    @GameTest(template = "empty")
    public static void reserveOpensAtQiGathering(GameTestHelper h) {
        ServerPlayer p = player(h, 2);
        check(h, ReserveQi.max(p) == 0, "no reserve before Qi Gathering");
        check(h, !ReserveQi.consommer(p, 1), "nothing to spend before Qi Gathering");
        check(h, !ReserveQi.consommer(p, 0), "no free technique before Qi Gathering");
        CultivationUtil.setNiveau(p, 9);
        check(h, egal(ReserveQi.valeur(p), CultivationSettings.RESERVE_BASE), "opens full: " + ReserveQi.valeur(p));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void reserveIsSpentWithoutLosingCultivation(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        CultivationData before = p.getData(CTDAttachments.CULTIVATION);
        check(h, ReserveQi.consommer(p, 60), "60 of 100 can be spent");
        check(h, egal(ReserveQi.valeur(p), 40), "40 left: " + ReserveQi.valeur(p));
        check(h, !ReserveQi.consommer(p, 41), "41 of 40 is refused");
        check(h, egal(ReserveQi.valeur(p), 40), "a refusal costs nothing: " + ReserveQi.valeur(p));
        check(h, ReserveQi.consommer(p, 40), "the last 40 can be spent");
        check(h, p.getData(CTDAttachments.CULTIVATION).equals(before), "cultivation is untouched");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void aNewRealmAddsAFullShare(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        ReserveQi.consommer(p, 60);
        CultivationUtil.setNiveau(p, 13);
        check(h, egal(ReserveQi.valeur(p), 40 + CultivationSettings.RESERVE_PAR_ROYAUME), "40 + the new share: " + ReserveQi.valeur(p));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void reserveRefillsAndStopsWhenFull(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        float max = ReserveQi.max(p);
        ReserveQi.consommer(p, max);
        for (int i = 0; i < CultivationSettings.RESERVE_PAUSE_TICKS; i++) {
            ReserveQi.remplir(p, false);
        }
        check(h, ReserveQi.valeur(p) == 0, "nothing comes back right after: " + ReserveQi.valeur(p));
        for (int i = 0; i < CultivationSettings.RESERVE_TICKS_REPOS / 2; i++) {
            ReserveQi.remplir(p, false);
        }
        check(h, Math.abs(ReserveQi.valeur(p) - max / 2) < .5F, "half full at half time: " + ReserveQi.valeur(p));
        for (int i = 0; i < CultivationSettings.RESERVE_TICKS_REPOS; i++) {
            ReserveQi.remplir(p, false);
        }
        check(h, ReserveQi.valeur(p) == max, "full, not more: " + ReserveQi.valeur(p));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void meditationRefillsFaster(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        ReserveQi.consommer(p, 100);
        for (int i = 0; i < CultivationSettings.RESERVE_TICKS_MEDITATION / 2; i++) {
            ReserveQi.remplir(p, true);
        }
        check(h, Math.abs(ReserveQi.valeur(p) - 50) < .5F, "half full: " + ReserveQi.valeur(p));
        h.succeed();
    }

    /** What is spent again and again, like the flight of a sword, never comes back meanwhile. */
    @GameTest(template = "empty")
    public static void fightingDrawsOnTheReserveOnly(GameTestHelper h) {
        ServerPlayer p = player(h, 5);
        CultivationData before = p.getData(CTDAttachments.CULTIVATION);
        float max = ReserveQi.max(p);
        for (int second = 0; second < 10; second++) {
            CombatQi.spend(p, .05F);
            for (int i = 0; i < 20; i++) {
                ReserveQi.remplir(p, false);
            }
        }
        check(h, egal(ReserveQi.valeur(p), max / 2), "ten times a twentieth: " + ReserveQi.valeur(p));
        check(h, !CombatQi.canPay(p, .6F) && egal(CombatQi.spend(p, 1), .5F), "pays with what is left");
        check(h, CombatQi.isOverheated(p) && ReserveQi.valeur(p) == 0, "empty");
        check(h, p.getData(CTDAttachments.CULTIVATION).equals(before), "cultivation is untouched");
        ServerPlayer mortal = player(h, 2);
        check(h, CombatQi.canPay(mortal, 1) && CombatQi.spend(mortal, 1) == 1 && !CombatQi.isOverheated(mortal), "free before Qi Gathering");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void losingTheRealmClosesTheReserve(GameTestHelper h) {
        ServerPlayer p = player(h, 3);
        ReserveQi.consommer(p, 80);
        CultivationUtil.resetCultivation(p);
        ReserveQi.remplir(p, false);
        check(h, !p.hasData(CTDAttachments.RESERVE_MANQUANTE), "nothing kept from the old reserve");
        h.succeed();
    }
}
