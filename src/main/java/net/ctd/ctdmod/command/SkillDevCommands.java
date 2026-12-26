package net.ctd.ctdmod.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.skill.PlayerSkills;
import net.ctd.ctdmod.skill.SkillKnowledge;
import net.ctd.ctdmod.skill.SkillManualItem;
import net.ctd.ctdmod.skill.Skills;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** To try the skills: {@code /ctd dev skill} gives the manuals, {@code learn <skill>} teaches one, {@code forget} takes all away. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class SkillDevCommands {
    private static final String SKILL = "skill";

    private SkillDevCommands() {
    }

    @SubscribeEvent
    static void onRegister(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ctd").requires(source -> source.hasPermission(2))
                .then(Commands.literal("dev").then(Commands.literal("skill").executes(SkillDevCommands::manuals)
                        .then(Commands.literal("learn").then(Commands.argument(SKILL, ResourceLocationArgument.id())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(Skills.all(context.getSource().registryAccess()), builder))
                                .executes(SkillDevCommands::learn)))
                        .then(Commands.literal("forget").executes(SkillDevCommands::forget)))));
    }

    private static int manuals(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Skills.all(player.registryAccess()).forEach(skill -> player.getInventory().add(SkillManualItem.of(skill)));
        return 1;
    }

    private static int learn(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        ResourceLocation skill = ResourceLocationArgument.getId(context, SKILL);
        if (Skills.get(player.registryAccess(), skill).isEmpty()) {
            return 0;
        }
        SkillKnowledge.set(player, SkillKnowledge.of(player).with(skill));
        context.getSource().sendSuccess(() -> Skills.title(skill), false);
        return 1;
    }

    private static int forget(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        SkillKnowledge.set(context.getSource().getPlayerOrException(), PlayerSkills.NONE);
        return 1;
    }
}
