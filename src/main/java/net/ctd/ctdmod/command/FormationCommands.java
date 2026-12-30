package net.ctd.ctdmod.command;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.formation.FormationKnowledge;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.FormationProgress;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.HashSet;
import java.util.Set;

/** For tests: {@code /ctd formation level <1-4>} sets the player's mastery of formations, {@code learn} and {@code forget}
 * change those they know, one or {@code all}. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class FormationCommands {
    private static final String FORMATION = "formation";

    private FormationCommands() {
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ctd")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("formation")
                .then(Commands.literal("level")
                        .then(Commands.argument("level", IntegerArgumentType.integer(1, FormationLevel.values().length))
                                .executes(context -> setLevel(context.getSource(),
                                        IntegerArgumentType.getInteger(context, "level")))))
                .then(onFormations("learn", true))
                .then(onFormations("forget", false))));
    }

    /** The formation of the command, or all of them. */
    private static LiteralArgumentBuilder<CommandSourceStack> onFormations(String name, boolean learn) {
        return Commands.literal(name)
                .then(Commands.literal("all").executes(context -> change(context.getSource(), learn,
                        formations(context.getSource()).registryKeySet())))
                .then(Commands.argument(FORMATION, ResourceLocationArgument.id())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(
                                formations(context.getSource()).keySet(), builder))
                        .executes(context -> change(context.getSource(), learn, Set.of(ResourceKey.create(
                                CTDRegistries.FORMATION, ResourceLocationArgument.getId(context, FORMATION))))));
    }

    private static Registry<Formation> formations(CommandSourceStack source) {
        return source.registryAccess().registryOrThrow(CTDRegistries.FORMATION);
    }

    /** Returns how many the player then knows. */
    private static int change(CommandSourceStack source, boolean learn, Set<ResourceKey<Formation>> changed)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Registry<Formation> all = formations(source);
        Set<ResourceKey<Formation>> known = new HashSet<>(FormationKnowledge.of(player).found());
        if (learn) {
            changed.stream().filter(all::containsKey).forEach(known::add);
        } else {
            known.removeAll(changed);
        }
        FormationKnowledge.set(player, known);
        int count = FormationKnowledge.of(player).countIn(all);
        source.sendSuccess(() -> Component.translatable("message.ctdmod.formation.known_set", player.getDisplayName(),
                count, all.size()), true);
        return count;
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
