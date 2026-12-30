package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;

import java.util.Map;

import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.skill.effect.CultivatorQi;
import net.minecraft.gametest.framework.*;
import net.neoforged.neoforge.gametest.*;

/** What a cultivator has left once someone has drunk it. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class CultivatorQiGameTests {
    private static final float WHOLE = 100;

    @GameTest(template = "empty")
    public static void itEmptiesThenFillsAgain(GameTestHelper h) {
        CultivatorQi.Missing drunk = new CultivatorQi.Missing(WHOLE, 1000);
        long pause = 1000 + CultivationSettings.RESERVE_PAUSE_TICKS;
        check(h, drunk.at(pause, WHOLE) == WHOLE, "nothing comes back at once");
        check(h, Math.abs(drunk.at(pause + CultivationSettings.RESERVE_TICKS_REPOS / 2, WHOLE) - WHOLE / 2) < 0.01f, "then half of it");
        check(h, drunk.at(pause + CultivationSettings.RESERVE_TICKS_REPOS, WHOLE) == 0, "then all of it, as for a player");
        var someone = net.ctd.ctdmod.core.definition.CTDEntities.WANDERING_CULTIVATOR.get().create(h.getLevel());
        Map<DuelSkill, Float> reserves = Map.of(someone.skill(), WHOLE);
        check(h, CultivatorQi.take(someone, 70, reserves) == 70, "what is asked");
        check(h, CultivatorQi.take(someone, 70, reserves) == 30, "what is left");
        check(h, CultivatorQi.take(someone, 70, reserves) == 0, "nothing");
        h.succeed();
    }
}
