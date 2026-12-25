package net.ctd.ctdmod.command;

import java.util.stream.Stream;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.PlayerStyles;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
import net.ctd.ctdmod.combat.style.StyleManualItem;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /ctd dev combat}: the first three kinds of weapons, the manuals of the styles, and a training dummy in front of the player, with a lever beside it. {@code /ctd dev style <style>}: learns a style. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class CombatDevCommands {
    private static final int DISTANCE = 3;
    private static final String STYLE = "style";
    private static final WeaponRank RANK = WeaponRank.HEAVENLY;

    private CombatDevCommands() {
    }

    @SubscribeEvent
    static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ctd").requires(source -> source.hasPermission(2))
                .then(Commands.literal("dev").then(Commands.literal("combat").executes(CombatDevCommands::prepare))
                        .then(Commands.literal("style").then(Commands.argument(STYLE, StringArgumentType.greedyString())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(styles(context), builder)).executes(CombatDevCommands::learn)))));
    }

    /** All the styles, the plain ones too. */
    private static Stream<String> styles(CommandContext<CommandSourceStack> context) {
        return context.getSource().registryAccess().registryOrThrow(CTDRegistries.COMBAT_STYLE).keySet().stream().map(ResourceLocation::getPath);
    }

    /** Learns a style and takes it. */
    private static int learn(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String style = StringArgumentType.getString(context, STYLE);
        if (styles(context).noneMatch(style::equals)) {
            return 0;
        }
        PlayerStyles known = StyleKnowledge.of(player);
        StyleKnowledge.set(player, CombatStyles.weapon(style).equals(style) ? known.using(style) : known.with(style));
        context.getSource().sendSuccess(() -> CombatStyles.title(style), false);
        return 1;
    }

    private static int prepare(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        for (WeaponKind kind : new WeaponKind[] {WeaponKind.SWORD, WeaponKind.SPEAR, WeaponKind.GAUNTLETS}) {
            ForgeWeapons.ALL.stream().map(item -> (SpiritWeaponItem) item.get()).filter(item -> item.kind() == kind && item.rank() == RANK)
                    .findFirst().ifPresent(item -> player.getInventory().add(item.getDefaultInstance()));
        }
        CombatStyles.learnable(player.registryAccess()).forEach(style -> player.getInventory().add(StyleManualItem.of(style)));
        BlockPos pos = player.blockPosition().relative(player.getDirection(), DISTANCE);
        if (!player.level().getBlockState(pos).canBeReplaced()) {
            return 0;
        }
        player.level().setBlockAndUpdate(pos, CTDBlocks.TRAINING_DUMMY.block().defaultBlockState());
        BlockPos beside = pos.relative(player.getDirection().getClockWise());
        BlockState lever = Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, AttachFace.FLOOR).setValue(LeverBlock.FACING, player.getDirection());
        if (player.level().getBlockState(beside).canBeReplaced() && lever.canSurvive(player.level(), beside)) {
            player.level().setBlockAndUpdate(beside, lever);
        }
        return 1;
    }
}
