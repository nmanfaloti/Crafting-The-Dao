package net.ctd.ctdmod.sect;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Branche la secte sur le jeu : réseau, commandes /ctd secte et avancement à chaque tick. */
public final class SectSetup {
    private static SectTimelapse current;

    private SectSetup() {}

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD)
    public static final class Network {
        @SubscribeEvent
        static void register(RegisterPayloadHandlersEvent event) {
            event.registrar(CTDMod.MODID).playToClient(SectPayload.TYPE, SectPayload.STREAM_CODEC,
                    (payload, context) -> context.enqueueWork(() -> net.ctd.ctdmod.client.sect.SectBeacons.receive(payload)));
        }
    }

    @EventBusSubscriber(modid = CTDMod.MODID)
    public static final class Game {
        @SubscribeEvent
        static void commands(RegisterCommandsEvent event) {
            event.getDispatcher().register(Commands.literal("ctd").requires(s -> s.hasPermission(2)).then(Commands.literal("secte")
                    .then(Commands.literal("centre").executes(c -> center(c, "mont_hua"))
                            .then(Commands.argument("type", StringArgumentType.word())
                                    .suggests((c, b) -> SharedSuggestionProvider.suggest(new String[] {"mont_hua", "lotus_eau"}, b))
                                    .executes(c -> center(c, StringArgumentType.getString(c, "type")))))
                    .then(Commands.literal("timelapse").executes(c -> start(c, 1))
                            .then(Commands.argument("secondes", DoubleArgumentType.doubleArg(.05, 60)).executes(c -> start(c, DoubleArgumentType.getDouble(c, "secondes")))))
                    .then(Commands.literal("pause").executes(c -> with(c, t -> t.pause())))
                    .then(Commands.literal("etat").executes(c -> with(c, t -> t.status())))
                    .then(Commands.literal("declin").executes(c -> with(c, t -> t.decline())))
                    .then(Commands.literal("reperes").executes(c -> with(c, t -> t.toggleMarks())))
                    .then(Commands.literal("effacer").executes(c -> with(c, t -> t.erase())))));
        }

        @SubscribeEvent
        static void tick(ServerTickEvent.Post event) {
            if (current != null && current.tick()) current = null;
        }

        @SubscribeEvent
        static void login(PlayerEvent.PlayerLoggedInEvent event) {
            if (current != null && event.getEntity() instanceof ServerPlayer player) current.show(player);
        }

        @SubscribeEvent
        static void stopping(ServerStoppingEvent event) {
            if (current != null) current.close();
            current = null;
        }
    }

    private interface Action { Component run(SectTimelapse t); }

    private static int with(CommandContext<CommandSourceStack> c, Action action) {
        if (current == null) { c.getSource().sendFailure(Component.literal("Choisis d'abord un centre avec /ctd secte centre")); return 0; }
        Component message = action.run(current);
        c.getSource().sendSuccess(() -> message, true);
        return 1;
    }

    private static int center(CommandContext<CommandSourceStack> c, String type) {
        if (!type.equals("mont_hua") && !type.equals("lotus_eau")) { c.getSource().sendFailure(Component.literal("Secte inconnue : " + type)); return 0; }
        if (current != null && current.hasBuilt()) {
            c.getSource().sendFailure(Component.literal("Une secte existe déjà. Efface-la d'abord avec /ctd secte effacer"));
            return 0;
        }
        if (current != null) current.close();
        current = new SectTimelapse(c.getSource().getLevel(), BlockPos.containing(c.getSource().getPosition()), type);
        c.getSource().sendSuccess(() -> Component.literal("Centre de la secte placé ici. Lance sa croissance avec /ctd secte timelapse"), true);
        return 1;
    }

    private static int start(CommandContext<CommandSourceStack> c, double seconds) {
        return with(c, t -> t.start(seconds));
    }
}
