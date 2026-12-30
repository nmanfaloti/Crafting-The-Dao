package net.ctd.ctdmod.command;

import java.util.Arrays;
import java.util.Collection;
import java.util.function.Consumer;
import java.util.stream.Collectors;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.alchemist.Alchemist;
import net.ctd.ctdmod.alchemy.alchemist.Alchemists;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.core.definition.CTDRecipeTypes;
import net.ctd.ctdmod.herb.Constitution;
import net.ctd.ctdmod.herb.Constitutions;
import net.ctd.ctdmod.toxicity.Toxicity;
import net.ctd.ctdmod.toxicity.ToxicityManager;
import net.ctd.ctdmod.toxicity.ToxicitySettings;
import net.ctd.ctdmod.tribulation.TribulationBlessing;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * Admin commands for the alchemy state of players (toxicity, Qi Deviation, pill effects,
 * Tribulation blessing). Targets default to the player running the command.
 * <ul>
 * <li>{@code /ctd toxicity get [targets]}</li>
 * <li>{@code /ctd toxicity set <value> [targets]} and {@code add <amount> [targets]}</li>
 * <li>{@code /ctd toxicity clear [targets]}: no toxicity, no deviation, no nausea</li>
 * <li>{@code /ctd pills clear [targets]}: removes every pill effect and the Tribulation blessing</li>
 * <li>{@code /ctd constitution get|give <constitution>|clear [targets]}</li>
 * <li>{@code /ctd blessing get|clear [targets]}</li>
 * <li>{@code /ctd alchemist get|level <1-20>|xp <amount>|learn <recipe>|forget <recipe> [targets]}</li>
 * </ul>
 */
@net.neoforged.fml.common.EventBusSubscriber(modid = CTDMod.MODID)
public final class AlchemyAdminCommands {
    private static final int MAX_XP = 1_000_000;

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
                .then(Commands.literal("constitution")
                        .then(targeted(Commands.literal("get"), AlchemyAdminCommands::showConstitutions))
                        .then(Commands.literal("give").then(targeted(Commands.argument("constitution", StringArgumentType.word())
                                .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(
                                        Arrays.stream(Constitution.values()).map(Constitution::getSerializedName), builder)),
                                (ctx, player) -> {
                                    String name = StringArgumentType.getString(ctx, "constitution");
                                    Arrays.stream(Constitution.values()).filter(one -> one.getSerializedName().equals(name))
                                            .forEach(one -> Constitutions.give(player, one));
                                    showConstitutions(ctx, player);
                                })))
                        .then(targeted(Commands.literal("clear"), (ctx, player) -> {
                            Constitutions.clear(player);
                            showConstitutions(ctx, player);
                        })))
                .then(Commands.literal("alchemist")
                        .then(targeted(Commands.literal("get"), AlchemyAdminCommands::showAlchemist))
                        .then(Commands.literal("level").then(targeted(
                                Commands.argument("level", IntegerArgumentType.integer(1, Alchemist.MAX_LEVEL)),
                                (ctx, player) -> {
                                    Alchemists.set(player, Alchemists.of(player)
                                            .withLevel(IntegerArgumentType.getInteger(ctx, "level")));
                                    showAlchemist(ctx, player);
                                })))
                        .then(Commands.literal("xp").then(targeted(
                                Commands.argument("amount", IntegerArgumentType.integer(1, MAX_XP)),
                                (ctx, player) -> {
                                    Alchemists.gain(player, IntegerArgumentType.getInteger(ctx, "amount"));
                                    showAlchemist(ctx, player);
                                })))
                        .then(Commands.literal("learn").then(recipe((ctx, player, id) ->
                                Alchemists.set(player, Alchemists.of(player).with(id)))))
                        .then(Commands.literal("forget").then(recipe((ctx, player, id) ->
                                Alchemists.set(player, Alchemists.of(player).without(id))))))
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

    private interface RecipeAction {
        void run(CommandContext<CommandSourceStack> ctx, ServerPlayer player, ResourceLocation recipe);
    }

    private static ArgumentBuilder<CommandSourceStack, ?> recipe(RecipeAction action) {
        return targeted(Commands.argument("recipe", ResourceLocationArgument.id())
                .suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(ctx.getSource().getServer()
                        .getRecipeManager().getAllRecipesFor(CTDRecipeTypes.ALCHEMY_TYPE.get()).stream()
                        .map(RecipeHolder::id), builder)),
                (ctx, player) -> {
                    action.run(ctx, player, ResourceLocationArgument.getId(ctx, "recipe"));
                    showAlchemist(ctx, player);
                });
    }

    private static void showAlchemist(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        Alchemist alchemist = Alchemists.of(player);
        feedback(ctx, player.getName().getString() + " : alchimiste palier " + alchemist.level()
                + (alchemist.xpToNext() > 0 ? " (" + alchemist.xp() + "/" + alchemist.xpToNext() + " XP)" : "") + ", rang "
                + alchemist.maxRank() + " max, "
                + alchemist.maxPills() + " pilule(s) max, " + alchemist.recipes().size() + " recette(s) connue(s)");
    }

    private static void showConstitutions(CommandContext<CommandSourceStack> ctx, ServerPlayer player) {
        feedback(ctx, player.getName().getString() + " : " + (Constitutions.of(player).isEmpty() ? "aucune constitution"
                : Constitutions.of(player).stream().map(one -> one.displayName().getString()).collect(Collectors.joining(", "))));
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
