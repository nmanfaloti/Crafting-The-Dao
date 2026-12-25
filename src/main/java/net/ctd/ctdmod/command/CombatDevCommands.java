package net.ctd.ctdmod.command;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/** {@code /ctd dev combat}: the first three kinds of weapons, and a training dummy in front of the player, with a lever beside it. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class CombatDevCommands {
    private static final int DISTANCE = 3;
    private static final WeaponRank RANK = WeaponRank.HEAVENLY;

    private CombatDevCommands() {
    }

    @SubscribeEvent
    static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("ctd").requires(source -> source.hasPermission(2))
                .then(Commands.literal("dev").then(Commands.literal("combat").executes(CombatDevCommands::prepare))));
    }

    private static int prepare(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        for (WeaponKind kind : new WeaponKind[] {WeaponKind.SWORD, WeaponKind.SPEAR, WeaponKind.GAUNTLETS}) {
            ForgeWeapons.ALL.stream().map(item -> (SpiritWeaponItem) item.get()).filter(item -> item.kind() == kind && item.rank() == RANK)
                    .findFirst().ifPresent(item -> player.getInventory().add(item.getDefaultInstance()));
        }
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
