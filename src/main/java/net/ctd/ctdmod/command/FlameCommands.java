package net.ctd.ctdmod.command;

import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameSeedItem;
import net.ctd.ctdmod.alchemy.flame.PlayerFlame;
import net.ctd.ctdmod.alchemy.flame.PlayerFlames;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * Admin commands for the flames of the player running them.
 * <ul>
 * <li>{@code /ctd flame give <flame>}: its seed, to absorb</li>
 * <li>{@code /ctd flame tame <flame>|all}: tames it at once</li>
 * <li>{@code /ctd flame clear}: only the Qi Flame is left</li>
 * </ul>
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class FlameCommands {
    private static final DynamicCommandExceptionType UNKNOWN =
            new DynamicCommandExceptionType(id -> Component.literal("Flamme inconnue : " + id));

    private FlameCommands() {
    }

    private interface FlameAction {
        void run(ServerPlayer player, Holder.Reference<AlchemyFlame> flame);
    }

    @SubscribeEvent
    static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ctd").requires(source -> source.hasPermission(2))
                .then(Commands.literal("flame")
                        .then(Commands.literal("give").then(flame((player, flame) ->
                                player.getInventory().placeItemBackInInventory(FlameSeedItem.of(flame.key().location())))))
                        .then(Commands.literal("tame")
                                .then(Commands.literal("all").executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    carried(ctx).forEach(flame -> tame(player, flame));
                                    return 1;
                                }))
                                .then(flame(FlameCommands::tame)))
                        .then(Commands.literal("clear").executes(ctx -> {
                            PlayerFlame.set(ctx.getSource().getPlayerOrException(), PlayerFlames.BEGINNER);
                            return 1;
                        }))));
    }

    private static void tame(ServerPlayer player, Holder.Reference<AlchemyFlame> flame) {
        PlayerFlame.set(player, PlayerFlame.all(player).with(flame.key().location()));
    }

    /** The flames that players can carry. */
    private static java.util.stream.Stream<Holder.Reference<AlchemyFlame>> carried(CommandContext<CommandSourceStack> ctx) {
        return ctx.getSource().registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).holders()
                .filter(flame -> flame.value().carried().isPresent());
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ResourceLocation> flame(FlameAction action) {
        return Commands.argument("flame", ResourceLocationArgument.id())
                .suggests((ctx, builder) -> SharedSuggestionProvider.suggestResource(carried(ctx).map(flame -> flame.key().location()), builder))
                .executes(ctx -> run(ctx, action));
    }

    private static int run(CommandContext<CommandSourceStack> ctx, FlameAction action) throws CommandSyntaxException {
        ResourceLocation id = ResourceLocationArgument.getId(ctx, "flame");
        Holder.Reference<AlchemyFlame> flame = carried(ctx).filter(one -> one.key().location().equals(id)).findFirst()
                .orElseThrow(() -> UNKNOWN.create(id));
        action.run(ctx.getSource().getPlayerOrException(), flame);
        ctx.getSource().sendSuccess(() -> AlchemyFlame.displayName(flame), true);
        return 1;
    }
}
