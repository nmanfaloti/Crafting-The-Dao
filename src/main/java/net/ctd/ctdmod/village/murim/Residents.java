package net.ctd.ctdmod.village.murim;

import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.sect.Sect;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.ServerLevelAccessor;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** Who lives in the villages. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Residents {
    /** The mark, in a building, of someone who lives there. */
    static final String VILLAGER = "villager";
    /** How far from the dojo its members stroll. */
    private static final int STROLL = 20;

    private Residents() {
    }

    /** They find their trade by themselves, at what there is to work with. */
    static void villager(ServerLevelAccessor level, BlockPos at) {
        Villager one = EntityType.VILLAGER.create(level.getLevel());
        if (one != null) {
            add(level, one, at);
        }
    }

    /** @param rank in the sect: nobody comes if it has none of this name */
    static void member(ServerLevelAccessor level, BlockPos at, ResourceLocation sect, String rank) {
        WanderingCultivator one = CTDEntities.WANDERING_CULTIVATOR.get().create(level.getLevel());
        Optional<Boolean> joined = Sect.all(level.registryAccess()).filter(found -> found.key().location().equals(sect)).findFirst().map(found -> one != null && Sect.enlist(one, found, rank));
        if (joined.orElse(false)) {
            one.setData(CTDAttachments.VILLAGE_POST, at);
            add(level, one, at);
        }
    }

    private static void add(ServerLevelAccessor level, Mob one, BlockPos at) {
        one.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360, 0);
        if (one instanceof Villager) {
            one.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null);
        }
        one.setPersistenceRequired();
        level.addFreshEntityWithPassengers(one);
    }

    /** The game forgets it each time they are loaded. */
    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof WanderingCultivator one && one.hasData(CTDAttachments.VILLAGE_POST)) {
            one.restrictTo(one.getData(CTDAttachments.VILLAGE_POST), STROLL);
        }
    }
}
