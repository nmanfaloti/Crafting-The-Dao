package net.ctd.ctdmod.formation.protection;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.effect.ProtectorEffect;
import net.ctd.ctdmod.formation.teleportation.VoidMark;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

/** Links a formation engraved on a Void Stone to a Great Protection. */
final class ProtectionLinker {
    private ProtectionLinker() {
    }

    static void use(FormationRunner protection, GreatProtectionEffect effect, ServerPlayer player, ItemStack stone) {
        if (!protection.checkOwner(player)) {
            return;
        }
        VoidMark mark = stone.get(CTDDataComponents.VOID_MARK.get());
        if (mark == null) {
            tell(player, "blank");
            return;
        }
        Optional<FormationRunner> marked = mark.formation(player.server)
                .filter(formation -> formation.isOwner(player.getUUID()));
        if (marked.isEmpty()) {
            stone.remove(CTDDataComponents.VOID_MARK.get());
            tell(player, "lost");
            return;
        }
        toggleLink(protection, effect, player, stone, marked.get());
    }

    private static void toggleLink(FormationRunner protection, GreatProtectionEffect effect, ServerPlayer player,
            ItemStack stone, FormationRunner linked) {
        ProtectionLinks.removeLost(protection, player.server.getLevel(protection.level().dimension()));
        List<BlockPos> links = ProtectionLinks.of(protection);
        boolean sameLevel = linked.level() == protection.level();
        if (linked.effect() instanceof ProtectorEffect) {
            tell(player, "not_itself");
        } else if (sameLevel && links.contains(linked.core())) {
            ProtectionLinks.remove(protection, linked);
            finish(protection, player, "unlinked", links.size() - 1, effect.maxLinksOf(protection));
        } else if (!sameLevel || !effect.reaches(protection, protection.core(), linked.core())) {
            tell(player, "too_far", effect.rangeOf(protection));
        } else if (links.size() >= effect.maxLinksOf(protection)) {
            tell(player, "full", effect.maxLinksOf(protection));
        } else {
            ProtectionLinks.add(protection, linked);
            stone.consume(1, player);
            finish(protection, player, "linked", links.size() + 1, effect.maxLinksOf(protection));
        }
    }

    private static void finish(FormationRunner protection, ServerPlayer player, String result, Object... args) {
        protection.level().playSound(null, protection.core(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS);
        tell(player, result, args);
    }

    private static void tell(ServerPlayer player, String name, Object... args) {
        FormationRunner.tell(player, Component.translatable("message.ctdmod.formation.protection." + name, args));
    }
}
