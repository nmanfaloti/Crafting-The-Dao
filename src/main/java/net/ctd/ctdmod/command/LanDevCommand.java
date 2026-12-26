package net.ctd.ctdmod.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * {@code /ctd dev lan [port]}: opens the world to the games launched from the project, whose accounts are not real ones.
 * With e4mc (launched with {@code runClient}) the world also gets a public address.
 * Exists in development only: the published mod must never let anyone in without checking who they are.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class LanDevCommand {
    private static final String PORT = "port";
    /** Always the same, so that the address stays the same on a local network. */
    private static final int USUAL_PORT = 25570;
    private static final int LOWEST_PORT = 1024;
    private static final int HIGHEST_PORT = 65535;

    private LanDevCommand() {
    }

    @SubscribeEvent
    static void onRegisterCommands(RegisterCommandsEvent event) {
        if (FMLEnvironment.production || event.getCommandSelection() == Commands.CommandSelection.DEDICATED) {
            return;
        }
        event.getDispatcher().register(Commands.literal("ctd").requires(source -> source.hasPermission(2))
                .then(Commands.literal("dev").then(Commands.literal("lan").executes(context -> open(context, USUAL_PORT))
                        .then(Commands.argument(PORT, IntegerArgumentType.integer(LOWEST_PORT, HIGHEST_PORT))
                                .executes(context -> open(context, IntegerArgumentType.getInteger(context, PORT)))))));
    }

    /** A world already open to the network keeps its port: only the check of the accounts goes. */
    private static int open(CommandContext<CommandSourceStack> context, int port) {
        MinecraftServer server = context.getSource().getServer();
        if (!server.isPublished() && !server.publishServer(null, true, port)) {
            context.getSource().sendFailure(Component.translatable("commands.ctdmod.dev.lan.failed", port));
            return 0;
        }
        server.setUsesAuthentication(false);
        context.getSource().sendSuccess(() -> Component.translatable("commands.ctdmod.dev.lan.open", server.getPort()), false);
        return 1;
    }
}
