package net.ctd.ctdmod.command;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.sect.Sect;
import net.ctd.ctdmod.sect.outfit.Outfit;
import net.ctd.ctdmod.sect.outfit.OutfitItem;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /ctd dev member <sect> <rank>}: a member of a sect comes before the player. {@code /ctd dev outfit <sect> <rank>}: gives what they wear. {@code /ctd dev weapon <sect> <rank>}: gives what they fight with. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class SectDevCommands {
    private static final String SECT = "sect";
    private static final String RANK = "rank";
    private static final int DISTANCE = 6;

    private SectDevCommands() {
    }

    @SubscribeEvent
    static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ctd").requires(source -> source.hasPermission(2)).then(Commands.literal("dev")
                .then(Commands.literal("member").then(whose(SectDevCommands::bring)))
                .then(Commands.literal("outfit").then(whose(SectDevCommands::dress)))
                .then(Commands.literal("weapon").then(whose(SectDevCommands::arm)))));
    }

    private static ArgumentBuilder<CommandSourceStack, ?> whose(Command<CommandSourceStack> what) {
        return Commands.argument(SECT, ResourceLocationArgument.id())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(Sect.all(context.getSource().registryAccess()).map(sect -> sect.key().location().getPath()), builder))
                .then(Commands.argument(RANK, StringArgumentType.word()).suggests(SectDevCommands::ranks).executes(what));
    }

    private static CompletableFuture<Suggestions> ranks(CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        return SharedSuggestionProvider.suggest(sect(context).stream().flatMap(sect -> sect.value().members().keySet().stream()), builder);
    }

    /** By its name alone. */
    private static Optional<Holder.Reference<Sect>> sect(CommandContext<CommandSourceStack> context) {
        String name = ResourceLocationArgument.getId(context, SECT).getPath();
        return Sect.all(context.getSource().registryAccess()).filter(sect -> sect.key().location().getPath().equals(name)).findFirst();
    }

    private static int bring(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        WanderingCultivator one = CTDEntities.WANDERING_CULTIVATOR.get().create(player.serverLevel());
        if (one == null || !sect(context).map(sect -> Sect.enlist(one, sect, StringArgumentType.getString(context, RANK))).orElse(false)) {
            return none(context);
        }
        one.moveTo(player.position().add(Vec3.directionFromRotation(0, player.getYRot()).scale(DISTANCE)));
        one.setYRot(player.getYRot() + 180);
        player.serverLevel().addFreshEntity(one);
        return 1;
    }

    private static int dress(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Optional<Holder.Reference<Outfit>> outfit = sect(context).map(sect -> sect.value().members().get(StringArgumentType.getString(context, RANK)))
                .flatMap(member -> player.registryAccess().registryOrThrow(CTDRegistries.OUTFIT).getHolder(Outfit.key(member.outfit())));
        if (outfit.isEmpty()) {
            return none(context);
        }
        OutfitItem.all(outfit.get()).forEach(player.getInventory()::placeItemBackInInventory);
        return 1;
    }

    private static int arm(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        Optional<Sect.Weapon> weapon = sect(context).map(sect -> sect.value().members().get(StringArgumentType.getString(context, RANK))).flatMap(Sect.Member::weapon);
        weapon.ifPresent(found -> player.getInventory().placeItemBackInInventory(found.item().getDefaultInstance()));
        return weapon.isPresent() ? 1 : none(context);
    }

    private static int none(CommandContext<CommandSourceStack> context) {
        context.getSource().sendFailure(Component.translatable("message.ctdmod.sect.none"));
        return 0;
    }
}
