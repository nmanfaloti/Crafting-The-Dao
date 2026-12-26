package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;

import java.util.*;

import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.breach.*;
import net.ctd.ctdmod.minigame.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.util.*;
import net.neoforged.neoforge.gametest.*;

/** The mini-game to breach a formation. The seals always come from the same number, so nothing depends on chance. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class BreachGameTests {
    private static final long SEED = 7;
    private static final int TEN_MINUTES = 12_000;
    private static final UUID PLAYER = new UUID(0, 1);

    private static BreachGame game(GameTestHelper h, FormationLevel level) {
        BreachRules rules = BreachRules.of(h.getLevel());
        return new BreachGame(rules.levels().get(level), rules.mistakes(), rules.elements().size(), RandomSource.create(SEED));
    }

    private static void press(BreachGame game) { game.onInput(PLAYER, MiniGameInput.press(MiniGameInput.PRIMARY, 0)); }

    private static boolean isIn(SealView now, SealView.Ring ring, SealView.Opening opening) {
        float away = Mth.positiveModulo(now.spark() - ring.angle() - opening.place() + 0.5f, 1f) - 0.5f;
        return Math.abs(away) < now.opening() / 3;
    }

    @GameTest(template = "empty")
    public static void breachHasNoTimeLimit(GameTestHelper h) {
        for (FormationLevel level : FormationLevel.values()) {
            BreachGame game = game(h, level);
            for (int i = 0; i < TEN_MINUTES; i++) check(h, game.tick() == MiniGameStatus.RUNNING, level + " ends at " + i);
        }
        h.succeed();
    }

    /** Someone who only follows the light, and remembers the elements. */
    @GameTest(template = "empty")
    public static void breachIsWonThroughTheTrueOpenings(GameTestHelper h) {
        for (FormationLevel level : FormationLevel.values()) {
            BreachGame game = game(h, level);
            game.state().rings().forEach(ring -> check(h, ring.openings().stream().filter(SealView.Opening::isTrue).count() == 1, "one true opening"));
            int kinds = BreachRules.of(h.getLevel()).elements().size(), shown = -1;
            List<Integer> seen = new ArrayList<>();
            MiniGameStatus status = MiniGameStatus.RUNNING;
            for (int i = 0; i < TEN_MINUTES && status == MiniGameStatus.RUNNING; i++) {
                SealView now = game.state();
                if (!now.isInMiddle()) {
                    SealView.Ring ring = now.rings().get(now.crossed());
                    if (ring.openings().stream().anyMatch(one -> one.isTrue() && isIn(now, ring, one))) press(game);
                } else if (now.memory().showing()) {
                    if (now.memory().shown() >= 0 && now.memory().shown() != shown) seen.add(now.memory().shown());
                    shown = now.memory().shown();
                } else if (now.memory().found() < seen.size() && BreachGame.elementAt(now.spark() - now.wheel(), kinds) == seen.get(now.memory().found())) {
                    press(game);
                }
                status = game.tick();
            }
            check(h, status == MiniGameStatus.COMPLETED && game.state().mistakes() == 0, level + ": " + status + ", " + game.state().mistakes() + " mistakes");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void breachIsLostByThreeMistakes(GameTestHelper h) {
        BreachGame game = game(h, FormationLevel.GRANDMASTER);
        MiniGameStatus status = MiniGameStatus.RUNNING;
        int falseOnes = 0;
        for (int i = 0; i < TEN_MINUTES && status == MiniGameStatus.RUNNING; i++) {
            SealView now = game.state();
            SealView.Ring ring = now.rings().getFirst();
            if (ring.openings().stream().anyMatch(one -> !one.isTrue() && isIn(now, ring, one))) {
                press(game);
                check(h, game.state().lastMove() == SealView.Move.FALSE_OPENING, "a dark opening is a trap");
                falseOnes++;
            }
            status = game.tick();
        }
        check(h, status == MiniGameStatus.FAILED && falseOnes == 3, status + " after " + falseOnes);
        h.succeed();
    }
}
