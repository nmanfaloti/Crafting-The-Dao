package net.ctd.ctdmod.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationProgress;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /formation level <1-4>}: sets the player's mastery of formations, for tests. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class FormationCommands {
    private FormationCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("formation")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("level")
                        .then(Commands.argument("level", IntegerArgumentType.integer(1, FormationLevel.values().length))
                                .executes(context -> setLevel(context.getSource(),
                                        IntegerArgumentType.getInteger(context, "level"))))));
    }

    private static int setLevel(CommandSourceStack source, int number)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        FormationLevel level = FormationLevel.values()[number - 1];
        FormationProgress.setLevel(player, level);
        source.sendSuccess(() -> Component.translatable("message.ctdmod.formation.level_set", player.getDisplayName(),
                level.displayName()), true);
        return number;
    }
}
