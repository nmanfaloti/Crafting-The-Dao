package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.cultivation.BodyGains;
import net.ctd.ctdmod.cultivation.BodyRecovery;
import net.ctd.ctdmod.cultivation.CultivationGains;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.tribulation.EpreuveTribulation;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** A simulated player does not tick: the tests call what a tick would. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class BodyGainsGameTests {
    private static final int LAST = CultivationTier.values().length * CultivationSettings.PALIERS_PER_TIER;

    private static void same(GameTestHelper h, double wanted, double got, String what) {
        if (Math.abs(wanted - got) > .01) {
            h.fail(what + ": " + got + " instead of " + wanted);
        }
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, int step) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.removeData(CTDAttachments.RESERVE_MANQUANTE);
        rise(p, step);
        return p;
    }

    private static void rise(ServerPlayer p, int step) {
        CultivationUtil.setNiveau(p, step);
        BodyGains.update(p);
    }

    @GameTest(template = "empty")
    public static void everyRealmGivesWhatItPromises(GameTestHelper h) {
        double[] life = {20, 24, 28, 34, 40, 46, 54, 62, 70, 80, 90, 100, 110, 120};
        ServerPlayer p = player(h, 1);
        double fist = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double walk = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        for (int realm = 1; realm <= life.length; realm++) {
            rise(p, CultivationGains.firstStep(realm));
            same(h, life[realm - 1], p.getMaxHealth(), "life at realm " + realm);
            same(h, fist * (1 + .05 * (realm - 1)), p.getAttributeValue(Attributes.ATTACK_DAMAGE), "blows at realm " + realm);
            same(h, 1 + .02 * (realm - 1), p.getAttributeValue(Attributes.MOVEMENT_SPEED) / walk, "walk at realm " + realm);
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void everyStepCounts(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        for (int step = 2; step <= LAST; step++) {
            float life = p.getMaxHealth();
            rise(p, step);
            if (p.getMaxHealth() <= life) {
                h.fail("no life gained at step " + step);
            }
        }
        same(h, 127.5, p.getMaxHealth(), "life at the last step");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void gainedLifeComesFilledAndLostLifeGoes(GameTestHelper h) {
        ServerPlayer p = player(h, 1);
        p.setHealth(5);
        rise(p, CultivationGains.firstStep(4));
        same(h, 34, p.getMaxHealth(), "whole life");
        same(h, 19, p.getHealth(), "5, and the 14 gained");
        BodyGains.update(p);
        same(h, 19, p.getHealth(), "nothing more the second time");
        p.setHealth(34);
        CultivationUtil.resetCultivation(p);
        BodyGains.update(p);
        same(h, 20, p.getMaxHealth(), "a mortal again");
        same(h, 20, p.getHealth(), "never above the whole");
        h.succeed();
    }

    /** The player is another one each time. */
    @GameTest(template = "empty")
    public static void theBodyOutlivesDeathTravelAndLeaving(GameTestHelper h) {
        int step = CultivationGains.firstStep(8);
        ServerPlayer p = player(h, step);
        p.setHealth(50);

        ServerPlayer back = player(h, 1);
        CompoundTag saved = p.saveWithoutId(new CompoundTag());
        back.load(saved);
        BodyGains.update(back);
        same(h, 50, back.getHealth(), "life after leaving and coming back");

        ServerPlayer traveller = fresh(h);
        traveller.restoreFrom(p, true);
        BodyGains.update(traveller);
        same(h, 62, traveller.getMaxHealth(), "whole life after the End");
        same(h, 50, traveller.getHealth(), "life after the End");

        ServerPlayer reborn = fresh(h);
        reborn.restoreFrom(p, false);
        CultivationUtil.setNiveau(reborn, step);
        BodyGains.update(reborn);
        same(h, 62, reborn.getMaxHealth(), "whole life after death");
        same(h, 62, reborn.getHealth(), "reborn unhurt");
        h.succeed();
    }

    /** The game gives the one who comes back the number of the one who died. */
    @GameTest(template = "empty")
    public static void theGainsComeBackAfterARealDeath(GameTestHelper h) {
        ServerPlayer p = player(h, CultivationGains.firstStep(8));
        double fist = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double walk = p.getAttributeValue(Attributes.MOVEMENT_SPEED);
        p.setHealth(0);
        ServerPlayer reborn = h.getLevel().getServer().getPlayerList().respawn(p, false, Entity.RemovalReason.KILLED);
        BodyGains.update(reborn);
        same(h, 62, reborn.getMaxHealth(), "whole life");
        same(h, 62, reborn.getHealth(), "reborn unhurt");
        same(h, fist, reborn.getAttributeValue(Attributes.ATTACK_DAMAGE), "blows");
        same(h, walk, reborn.getAttributeValue(Attributes.MOVEMENT_SPEED), "walk");
        h.succeed();
    }

    @SuppressWarnings("removal")
    private static ServerPlayer fresh(GameTestHelper h) {
        return h.makeMockServerPlayerInLevel();
    }

    @GameTest(template = "empty")
    public static void theReserveGrowsAtEveryStep(GameTestHelper h) {
        int open = CultivationGains.firstStep(3);
        same(h, 0, ReserveQi.max(open - 1), "closed");
        same(h, 100, ReserveQi.max(open), "opens");
        same(h, 106.25, ReserveQi.max(open + 1), "a quarter of a realm");
        same(h, 125, ReserveQi.max(open + 4), "a realm");
        same(h, 393.75, ReserveQi.max(LAST), "the last step");
        same(h, 393.75, ReserveQi.max(LAST + 4), "nothing beyond it");
        h.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 260)
    public static void woundsCloseAwayFromFightsOnly(GameTestHelper h) {
        ServerPlayer mortal = player(h, 1);
        mortal.setHealth(10);
        BodyRecovery.recover(mortal);
        same(h, 10, mortal.getHealth(), "nothing for a mortal");

        ServerPlayer calm = player(h, CultivationGains.firstStep(12));
        calm.setHealth(10);
        BodyRecovery.recover(calm);
        same(h, 10.5, calm.getHealth(), "a second of peace");

        ServerPlayer hit = player(h, CultivationGains.firstStep(12));
        // the only blow that reaches whoever has just appeared
        hit.hurt(hit.damageSources().genericKill(), 40);
        float left = hit.getHealth();
        if (left >= hit.getMaxHealth()) {
            h.fail("the blow did nothing");
        }
        BodyRecovery.recover(hit);
        same(h, left, hit.getHealth(), "right after a blow");
        int calmTicks = CultivationGains.of(h.getLevel().registryAccess()).recovery().calm();
        h.runAfterDelay(calmTicks + 1, () -> {
            BodyRecovery.recover(hit);
            same(h, left + .5, hit.getHealth(), "once calm");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theTrialIsAsHardAsBefore(GameTestHelper h) {
        ServerPlayer p = player(h, CultivationGains.firstStep(10));
        same(h, EpreuveTribulation.degatsTotaux(10) / 20, EpreuveTribulation.degatsPour(p, 10) / p.getMaxHealth(), "share of the life");
        h.succeed();
    }
}
