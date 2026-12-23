package net.ctd.ctdmod.formation.teleportation;

import java.util.Optional;
import java.util.UUID;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.effect.TeleportationEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Links two Teleportation formations with a Void Stone: engraved on the first one, used up on the second. */
public final class SpatialLinker {
    private SpatialLinker() {
    }

    /** Uses the held stone on a running Teleportation formation. */
    public static void use(FormationRunner formation, ServerPlayer player, ItemStack stone) {
        if (!formation.checkOwner(player)) {
            return;
        }
        VoidMark mark = stone.get(CTDDataComponents.VOID_MARK.get());
        if (mark == null) {
            engrave(formation, player, stone);
        } else {
            link(formation, player, stone, mark);
        }
    }

    private static void engrave(FormationRunner formation, ServerPlayer player, ItemStack stone) {
        VoidMark mark = new VoidMark(positionOf(formation), facing(formation, player), player.getUUID());
        if (stone.getCount() == 1) {
            stone.set(CTDDataComponents.VOID_MARK.get(), mark);
        } else {
            ItemStack engraved = stone.copyWithCount(1);
            engraved.set(CTDDataComponents.VOID_MARK.get(), mark);
            stone.consume(1, player);
            ItemHandlerHelper.giveItemToPlayer(player, engraved);
        }
        finish(formation, player, "engraved");
    }

    private static void link(FormationRunner formation, ServerPlayer player, ItemStack stone, VoidMark mark) {
        GlobalPos here = positionOf(formation);
        if (mark.center().equals(here)) {
            FormationRunner.tell(player, message("same_formation"));
            return;
        }
        Optional<FormationRunner> first = markedFormation(player, mark);
        if (first.isEmpty()) {
            stone.remove(CTDDataComponents.VOID_MARK.get());
            FormationRunner.tell(player, message("first_lost"));
            return;
        }
        UUID frequency = UUID.randomUUID();
        new SpatialLink(frequency, here, mark.facing()).saveTo(first.get());
        new SpatialLink(frequency, mark.center(), facing(formation, player)).saveTo(formation);
        stone.consume(1, player);
        finish(formation, player, "linked");
    }

    /** The formation engraved on the stone, if it is still there and still belongs to the same player. */
    private static Optional<FormationRunner> markedFormation(ServerPlayer player, VoidMark mark) {
        ServerLevel level = player.server.getLevel(mark.center().dimension());
        return level == null ? Optional.empty() : FormationCenter.runnerAt(level, mark.center().pos())
                .filter(first -> first.effect() instanceof TeleportationEffect && first.isOwner(mark.owner()));
    }

    /** The side of the formation where the player stands. */
    private static Direction facing(FormationRunner formation, ServerPlayer player) {
        Vec3 fromCenter = player.position().subtract(formation.shape().core().getBottomCenter());
        return Direction.getNearest(fromCenter.x, 0, fromCenter.z);
    }

    private static GlobalPos positionOf(FormationRunner formation) {
        return GlobalPos.of(formation.level().dimension(), formation.shape().core());
    }

    private static void finish(FormationRunner formation, ServerPlayer player, String result) {
        Level level = formation.level();
        BlockPos pos = formation.shape().core();
        level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1, 1);
        FormationRunner.tell(player, message(result));
    }

    static Component message(String name, Object... args) {
        return Component.translatable("message.ctdmod.teleportation." + name, args);
    }
}
