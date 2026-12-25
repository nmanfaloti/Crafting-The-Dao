package net.ctd.ctdmod.formation.breach;

import java.util.Comparator;
import java.util.Optional;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationGuard;
import net.ctd.ctdmod.formation.FormationProgress;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.QiPrice;
import net.ctd.ctdmod.formation.effect.OwnerAlert;
import net.ctd.ctdmod.formation.effect.ProtectorEffect;
import net.ctd.ctdmod.minigame.MiniGameManager;
import net.ctd.ctdmod.minigame.MiniGameSession;
import net.ctd.ctdmod.multiblock.MultiblockInsight;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** How an enemy opens a formation: looks for its {@link FormationEye} in the corners, then wins a mini-game. */
public final class FormationBreach {
    static final String MESSAGE = "message.ctdmod.formation.breach.";

    private FormationBreach() {
    }

    /** Right-click on a corner. Works on both sides. */
    public static InteractionResult useCorner(Level level, BlockPos corner, Player player) {
        Optional<FormationRunner> formation = player.getMainHandItem().isEmpty()
                ? strongestAgainst(player, level, corner) : Optional.empty();
        if (formation.isEmpty()) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer enemy) {
            probe(formation.get(), corner, enemy);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** The running formation with the most power that has this corner and does not know the player. */
    private static Optional<FormationRunner> strongestAgainst(Player player, Level level, BlockPos corner) {
        return FormationGuard.protecting(level, corner).stream()
                .filter(formation -> formation.shape().corners().contains(corner)
                        && FormationFriends.isStranger(formation, player))
                .max(Comparator.comparing(ActiveFormation::powerLevel))
                .flatMap(formation -> formation instanceof FormationRunner runner ? Optional.of(runner)
                        : Optional.empty());
    }

    private static void probe(FormationRunner formation, BlockPos corner, ServerPlayer enemy) {
        if (!FormationFriends.isEnemy(formation, enemy)) {
            tell(enemy, "no_pvp");
            return;
        }
        if (formation.eye().isAttempted() || MiniGameManager.isPlaying(enemy)) {
            tell(enemy, "busy");
            return;
        }
        BreachRules rules = BreachRules.of(formation.level());
        QiPrice price = QiPrice.fixed(enemy, rules.probeQi());
        if (!price.isPayable()) {
            price.refuse();
            return;
        }
        price.pay();
        OwnerAlert.tellProbe(formation, enemy);
        formation.level().playSound(null, corner, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1f, 0.7f);
        BlockPos eye = formation.eye().in(formation.shape(), enemy.getRandom());
        if (corner.equals(eye)) {
            start(formation, corner, enemy, rules);
        } else {
            tell(enemy, "direction", MultiblockInsight.directionName(eye.subtract(corner)));
        }
    }

    private static void start(FormationRunner formation, BlockPos corner, ServerPlayer enemy, BreachRules rules) {
        int linked = formation.effect() instanceof ProtectorEffect effect ? effect.linkedTo(formation).size() : 0;
        BreachDifficulty difficulty = rules.difficulty(formation.powerLevel(), FormationProgress.levelOf(enemy),
                linked);
        BreachGame game = new BreachGame(difficulty, rules.mistakes(), rules.elements().size(), RandomSource.create());
        MiniGameSession session = MiniGameManager.start(enemy, game,
                new BreachAttempt(formation, corner, enemy, rules, difficulty.damage()));
        if (session != null) {
            formation.eye().startAttempt(session);
        }
    }

    static void tell(ServerPlayer player, String key, Object... args) {
        FormationRunner.tell(player, Component.translatable(MESSAGE + key, args));
    }
}
