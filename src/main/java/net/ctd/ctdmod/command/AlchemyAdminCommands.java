package net.ctd.ctdmod.command;

import java.util.Collection;
import java.util.function.Consumer;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.toxicity.Toxicity;
import net.ctd.ctdmod.toxicity.ToxicityManager;
import net.ctd.ctdmod.toxicity.ToxicitySettings;
import net.ctd.ctdmod.tribulation.TribulationBlessing;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;

/**
 * Admin commands for the alchemy state of players (toxicity, Qi Deviation, pill effects,
 * Tribulation blessing). Targets default to the player running the command.
 * <ul>
 * <li>{@code /ctd toxicity get [targets]}</li>
 * <li>{@code /ctd toxicity set <value> [targets]} and {@code add <amount> [targets]}</li>
 * <li>{@code /ctd toxicity clear [targets]}: no toxicity, no deviation, no nausea</li>
 * <li>{@code /ctd pills clear [targets]}: removes every pill effect and the Tribulation blessing</li>
 * <li>{@code /ctd blessing get|clear [targets]}</li>
 * </ul>
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = CTDMod.MODID)
public final class AlchemyAdminCommands {
    private AlchemyAdminCommands() {
    }

    @net.neoforged.bus.api.SubscribeEvent
    public static void onRegisterCommands(net.neoforged.neoforge.event.RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ctd")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("toxicity")
                        .then(targeted(Commands.literal("get"), AlchemyAdminCommands::showToxicity))
                        .then(Commands.literal("set").then(valued("value", (ctx, player, value) ->
                                ToxicityManager.set(player, new Toxicity(clamp(value), false)))))
                        .then(Commands.literal("add").then(valued("amount", (ctx, player, value) ->
                                ToxicityManager.add(player, value))))
                        .then(targeted(Commands.literal("clear"), (ctx, player) -> {
                            ToxicityManager.set(player, Toxicity.NONE);
                            player.removeEffect(MobEffects.CONFUSION);
                            feedback(ctx, "Toxicité retirée : " + player.getName().getString());
                        })))
                .then(Commands.literal("pills")
                        .then(targeted(Commands.literal("clear"), (ctx, player) -> {
                            CTDMobEffects.all().forEach(player::removeEffect);
                            player.removeEffect(MobEffects.INVISIBILITY);
                            TribulationBlessing.consume(player);
                            feedback(ctx, "Effets de pilules retirés : " + player.getName().getString());
                        })))
                .then(Commands.literal("blessing")
                        .then(targeted(Commands.literal("get"), (ctx, player) -> {
                            TribulationBlessing blessing = TribulationBlessing.of(player);
                            feedback(ctx, player.getName().getString() + " : -" + Math.round(blessing.damageReduction() * 100)
                                    + " % de dégâts, " + Math.round(blessing.resistChance() * 100) + " % de résister à chaque éclair");
                        }))
                        .then(targeted(Commands.literal("clear"), (ctx, player) -> {
                            TribulationBlessing.consume(player);
                            feedback(ctx, "Bénédiction de Tribulation retirée : " + player.getName().getString());
                        }))));
    }

    private interface PlayerAction {
        void run(CommandContext<CommandSourceStack> ctx, ServerPlayer player);
    }

    private interface ValueAction {
        void run(CommandContext<CommandSourceStack> ctx, ServerPlayer player, float value);
    }

    /** {@code <node>} on the source player, and {@code <node> <targets>}. */
    private static <T extends ArgumentBuilder<CommandSourceStack, T>> T targeted(T node, PlayerAction action) {
        return node.executes(ctx -> each(ctx, java.util.List.of(ctx.getSource().getPlayerOrException()), p -> action.run(ctx, p)))
                .then(Commands.argument("targets", EntityArgument.players())
                        .executes(ctx -> each(ctx, EntityArgument.getPlayers(ctx, "targets"), p -> action.run(ctx, p))));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> valued(String name, ValueAction action) {
        return targeted(Commands.argument(name, FloatArgumentType.floatArg(-ToxicitySettings.MAX, ToxicitySettings.MAX)),
                (ctx, player) -> {
                    action.run(ctx, player, FloatArgumentType.getFloat(ctx, name));
                    showToxicity(ctx, player);
                });
    }

    private static int each(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> players, Consumer<ServerPlayer> action)
            throws CommandSyntaxException {
        players.forEach(action);
        return players.size();
    }

    private static void showToxicity(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        Toxicity toxicity = ToxicityManager.get(player);
        feedback(ctx, player.getName().getString() + " : toxicité " + Math.round(toxicity.value())
                + (toxicity.deviated() ? " (Qi dévié)" : ""));
    }

    private static float clamp(float value) {
        return Math.max(0, Math.min(ToxicitySettings.MAX, value));
    }

    private static void feedback(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), true);
    }
}
