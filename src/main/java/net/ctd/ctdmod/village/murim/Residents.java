package net.ctd.ctdmod.village.murim;

import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.sect.Sect;
import net.ctd.ctdmod.village.murim.folk.Duty;
import net.ctd.ctdmod.village.murim.folk.Resident;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Leashable;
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
    static void villager(ServerLevelAccessor level, BlockPos at, Optional<Long> village, String cut) {
        Villager one = EntityType.VILLAGER.create(level.getLevel());
        if (one != null) {
            VillageLife.Looks looks = VillageLife.of(level.registryAccess()).looks();
            village.ifPresent(id -> {
                one.setData(CTDAttachments.RESIDENT, Resident.draw(looks, id, Optional.of(at), cut, level.getRandom()));
                one.setBaby(level.getRandom().nextFloat() < looks.children());
            });
            add(level, one, at);
        }
    }

    /** @param rank in the sect: nobody comes if it has none of this name */
    static void member(ServerLevelAccessor level, BlockPos at, ResourceLocation sect, String rank, Optional<Long> village) {
        WanderingCultivator one = CTDEntities.WANDERING_CULTIVATOR.get().create(level.getLevel());
        Optional<Boolean> joined = Sect.all(level.registryAccess()).filter(found -> found.key().location().equals(sect)).findFirst().map(found -> one != null && Sect.enlist(one, found, rank));
        if (joined.orElse(false)) {
            one.setData(CTDAttachments.VILLAGE_POST, at);
            village.ifPresent(id -> {
                one.setData(CTDAttachments.DUTY, new Duty(id, Optional.of(at), Optional.empty()));
                // whatever their path, those who come to their village are welcome
                one.take(one.pathId(), false);
            });
            add(level, one, at);
        }
    }

    /** Tied to the post next to it, if there is one. */
    static void animal(ServerLevelAccessor level, BlockPos at, ResourceLocation kind) {
        Optional<? extends Entity> made = BuiltInRegistries.ENTITY_TYPE.getOptional(kind).map(type -> type.create(level.getLevel()));
        made.filter(one -> !(one instanceof Mob)).ifPresent(one -> {
            one.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextInt(4) * 90, 0);
            level.addFreshEntity(one);
        });
        made.filter(Mob.class::isInstance).map(Mob.class::cast).ifPresent(one -> {
            one.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360, 0);
            one.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null);
            Direction.Plane.HORIZONTAL.stream().map(at::relative).filter(post -> level.getBlockState(post).is(BlockTags.FENCES)).findFirst().ifPresent(post -> tie(one, post));
            one.setPersistenceRequired();
            level.addFreshEntityWithPassengers(one);
        });
    }

    /** The knot cannot be made while the world is: the game makes it when it finds this in what was saved. */
    private static void tie(Mob one, BlockPos post) {
        CompoundTag saved = one.saveWithoutId(new CompoundTag());
        saved.put(Leashable.LEASH_TAG, NbtUtils.writeBlockPos(post));
        one.load(saved);
    }

    private static void add(ServerLevelAccessor level, Mob one, BlockPos at) {
        one.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360, 0);
        if (one instanceof Villager) {
            one.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.STRUCTURE, null);
        }
        one.setPersistenceRequired();
        level.addFreshEntityWithPassengers(one);
    }

    /** Only for those from before they had a duty. The game forgets it each time they are loaded. */
    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof WanderingCultivator one && one.hasData(CTDAttachments.VILLAGE_POST) && !one.hasData(CTDAttachments.DUTY)) {
            one.restrictTo(one.getData(CTDAttachments.VILLAGE_POST), STROLL);
        }
    }
}
