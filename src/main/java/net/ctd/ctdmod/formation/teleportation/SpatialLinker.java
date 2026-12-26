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

    /** Uses the held stone on a Teleportation formation, running or not. */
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

    /** Engraves a formation, running or not, on the held stone, so that another one can be linked to it. */
    public static void engrave(FormationRunner formation, ServerPlayer player, ItemStack stone) {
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
        Optional<FormationRunner> first = mark.formation(player.server)
                .filter(marked -> marked.effect() instanceof TeleportationEffect);
        if (first.isEmpty()) {
            stone.remove(CTDDataComponents.VOID_MARK.get());
            FormationRunner.tell(player, message("first_lost"));
            return;
        }
        SpatialLinks firstLinks = SpatialLinks.of(first.get()).withoutLinkTo(here);
        SpatialLinks links = SpatialLinks.of(formation).withoutLinkTo(mark.center());
        int firstPlaces = TeleportationEffect.placesOf(first.get());
        int places = TeleportationEffect.placesOf(formation);
        if (!links.hasRoom(places) || !firstLinks.hasRoom(firstPlaces)) {
            FormationRunner.tell(player, message(links.hasRoom(places) ? "no_place_first" : "no_place"));
            return;
        }
        UUID frequency = UUID.randomUUID();
        firstLinks.with(new SpatialLink(frequency, here, mark.facing()), firstPlaces).saveTo(first.get());
        links.with(new SpatialLink(frequency, mark.center(), facing(formation, player)), places).saveTo(formation);
        stone.consume(1, player);
        finish(formation, player, "linked");
    }

    /** Takes a link away from its two formations. Loads the other one if needed. */
    public static void unlink(FormationRunner formation, SpatialLink link) {
        SpatialLinks.of(formation).without(link.frequency()).saveTo(formation);
        Optional.ofNullable(formation.level().getServer().getLevel(link.other().dimension()))
                .flatMap(level -> FormationCenter.runnerAt(level, link.other().pos()))
                .filter(other -> SpatialLinks.of(other).find(link.frequency()).isPresent())
                .ifPresent(other -> SpatialLinks.of(other).without(link.frequency()).saveTo(other));
    }

    public static void rename(FormationRunner formation, SpatialLink link, String name) {
        SpatialLinks.of(formation).changing(link.frequency(), renamed -> renamed.named(name)).saveTo(formation);
    }

    /** The side of the formation where the player stands. */
    private static Direction facing(FormationRunner formation, ServerPlayer player) {
        Vec3 fromCenter = player.position().subtract(formation.core().getBottomCenter());
        return Direction.getNearest(fromCenter.x, 0, fromCenter.z);
    }

    private static GlobalPos positionOf(FormationRunner formation) {
        return GlobalPos.of(formation.level().dimension(), formation.core());
    }

    private static void finish(FormationRunner formation, ServerPlayer player, String result) {
        Level level = formation.level();
        BlockPos pos = formation.core();
        level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1, 1);
        FormationRunner.tell(player, message(result));
    }

    static Component message(String name, Object... args) {
        return Component.translatable("message.ctdmod.teleportation." + name, args);
    }
}
