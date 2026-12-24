package net.ctd.ctdmod.formation.protection;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationRunner;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/** The formations linked to a Great Protection, by their centres. Saved with it, and also known on the client. */
final class ProtectionLinks {
    private static final String TAG = "Links";
    /** Ticks between two looks at the linked formations. */
    private static final int CHECK_INTERVAL = 20;

    private ProtectionLinks() {
    }

    static List<BlockPos> of(ActiveFormation protection) {
        return Arrays.stream(protection.effectData().getLongArray(TAG)).mapToObj(BlockPos::of).toList();
    }

    private static void save(ActiveFormation protection, List<BlockPos> links) {
        CompoundTag data = protection.effectData().copy();
        data.putLongArray(TAG, links.stream().map(BlockPos::asLong).toList());
        protection.setEffectData(data);
    }

    static void add(ActiveFormation protection, FormationRunner linked) {
        List<BlockPos> links = new ArrayList<>(of(protection));
        links.add(linked.core());
        save(protection, links);
        linked.protector().linkTo(protection.shape().core());
    }

    static void remove(ActiveFormation protection, FormationRunner linked) {
        save(protection, of(protection).stream().filter(link -> !link.equals(linked.core())).toList());
        linked.protector().linkTo(null);
    }

    /** Forgets the formations that were broken, or linked to another one since. */
    static void removeLost(ActiveFormation protection, ServerLevel level) {
        if (level.getGameTime() % CHECK_INTERVAL != 0) {
            return;
        }
        BlockPos core = protection.shape().core();
        List<BlockPos> links = of(protection);
        List<BlockPos> kept = links.stream().filter(link -> !level.isLoaded(link) || isKept(level, link, core))
                .toList();
        if (kept.size() < links.size()) {
            save(protection, kept);
        }
    }

    private static boolean isKept(ServerLevel level, BlockPos link, BlockPos core) {
        Optional<FormationRunner> linked = FormationCenter.runnerAt(level, link);
        return linked.isPresent() && linked.get().protector().isLinkedTo(core);
    }
}
