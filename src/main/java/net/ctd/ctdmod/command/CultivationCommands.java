package net.ctd.ctdmod.command;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.tribulation.EpreuveTribulation;
import net.ctd.ctdmod.tribulation.Transition;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Commandes liées au système de cultivation.
 * <p>
 * Fournit notamment : {@code /ctd cultivation add_qi <amount>}.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class CultivationCommands {

    private CultivationCommands() {
        // Classe utilitaire : pas d'instanciation.
    }

    /**
     * Enregistre les commandes de cultivation lors du rechargement des commandes.
     *
     * @param event évènement de registre des commandes
     */
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> cultivation = Commands.literal("cultivation")
            .then(Commands.literal("add_qi")
                .then(Commands.argument("amount", FloatArgumentType.floatArg())
                    .executes(ctx -> {
                        CommandSourceStack source = ctx.getSource();
                        ServerPlayer player = source.getPlayer();
                        if (player == null) {
                            source.sendFailure(Component.literal("Cette commande doit être exécutée par un joueur."));
                            return 0;
                        }

                        float amount = FloatArgumentType.getFloat(ctx, "amount");
                        CultivationUtil.modifyQi(player, amount);

                        source.sendSuccess(
                            () -> Component.literal("Ajout de " + amount + " Qi au joueur " + player.getName().getString()),
                            true
                        );
                        return 1;
                    })
                )
            )
            .then(Commands.literal("use_reserve")
                .then(Commands.argument("amount", FloatArgumentType.floatArg(0))
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        if (!ReserveQi.consommer(player, FloatArgumentType.getFloat(ctx, "amount"))) {
                            ctx.getSource().sendFailure(Component.literal("Réserve de Qi insuffisante : "
                                + (int) ReserveQi.valeur(player) + " / " + (int) ReserveQi.max(player)));
                            return 0;
                        }
                        ctx.getSource().sendSuccess(() -> Component.literal("Réserve de Qi : "
                            + (int) ReserveQi.valeur(player) + " / " + (int) ReserveQi.max(player)), false);
                        return 1;
                    })
                )
            )
            .then(Commands.literal("tribulation")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    EpreuveTribulation.commencer(player);
                    ctx.getSource().sendSuccess(
                        () -> Component.literal("Tribulation céleste lancée pour " + player.getName().getString()),
                        true
                    );
                    return 1;
                })
            )
            .then(Commands.literal("transition")
                .then(Commands.argument("royaume", IntegerArgumentType.integer(2, 14))
                    .executes(ctx -> {
                        Transition.jouer(ctx.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(ctx, "royaume"), 0);
                        return 1;
                    })
                )
            )
            .then(Commands.literal("realm")
                .then(Commands.argument("royaume", IntegerArgumentType.integer(1, 14))
                    .executes(ctx -> {
                        ServerPlayer player = ctx.getSource().getPlayerOrException();
                        int realm = IntegerArgumentType.getInteger(ctx, "royaume");
                        CultivationUtil.setNiveau(player, (realm - 1) * CultivationSettings.PALIERS_PER_TIER + 1);
                        ctx.getSource().sendSuccess(
                            () -> Component.literal("Royaume " + realm + " donné à " + player.getName().getString()),
                            true
                        );
                        return 1;
                    })
                )
            )
            .then(Commands.literal("reset")
                .executes(ctx -> {
                    CommandSourceStack source = ctx.getSource();
                    ServerPlayer player = source.getPlayer();
                    if (player == null) {
                        source.sendFailure(Component.literal("Cette commande doit être exécutée par un joueur."));
                        return 0;
                    }

                    CultivationUtil.resetCultivation(player);

                    source.sendSuccess(
                        () -> Component.literal("Cultivation réinitialisée pour " + player.getName().getString()),
                        true
                    );
                    return 1;
                })
            );

        event.getDispatcher().register(Commands.literal("ctd").requires(source -> source.hasPermission(2)).then(cultivation));
    }
}

