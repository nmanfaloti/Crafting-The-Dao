package net.ctd.ctdmod.formation.fusion;

import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.List;

/** Merges the running formations that can be. Only looked for when one of them starts or becomes free. */
final class Fusions {
    private Fusions() {
    }

    /** Merges a formation with the first one that can be, among those that already run. */
    static void findFor(FormationRunner formation, ServerLevel level) {
        List<Holder.Reference<FormationFusion>> possible = FormationFusion.with(level.registryAccess(),
                formation.planKey()).toList();
        if (possible.isEmpty()) {
            return;
        }
        for (var running : FormationManager.in(level)) {
            if (running instanceof FormationRunner other && canMerge(formation, other)) {
                for (Holder.Reference<FormationFusion> fusion : possible) {
                    if (fusion.value().other(formation.planKey()).filter(other.planKey()::equals).isPresent()) {
                        merge(formation, other, fusion, level);
                        return;
                    }
                }
            }
        }
    }

    private static boolean canMerge(FormationRunner formation, FormationRunner other) {
        return other != formation && formation.owner() != null && formation.owner().equals(other.owner())
                && other.fusion().canMerge() && formation.shape().touches(other.shape());
    }

    private static void merge(FormationRunner formation, FormationRunner other,
            Holder.Reference<FormationFusion> kind, ServerLevel level) {
        ResourceKey<FormationFusion> key = kind.key();
        boolean known = formation.fusion().knows(other, key);
        // A centre that was broken and put again knows nothing
        CompoundTag data = known && other.fusion().knows(formation, key) ? formation.fusion().data()
                : new CompoundTag();
        Fusion fusion = new Fusion(formation, other, key, kind.value());
        formation.fusion().merge(fusion, key, level.getGameTime(), data);
        other.fusion().merge(fusion, key, level.getGameTime(), data);
        if (known) {
            return;
        }
        FormationFusion.discover(key, formation);
        level.playSound(null, formation.core(), SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1, 0.8f);
        level.playSound(null, other.core(), SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1, 0.8f);
        formation.onlineOwner().ifPresent(owner -> FormationRunner.tell(owner, Component.translatable(
                "message.ctdmod.formation.fusion", FormationFusion.displayName(key))));
    }
}
