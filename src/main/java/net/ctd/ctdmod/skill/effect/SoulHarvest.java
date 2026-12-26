package net.ctd.ctdmod.skill.effect;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.skill.SoulBannerItem;
import net.ctd.ctdmod.skill.SoulStore;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/** Monsters leave their soul in the banner of who kills them; whoever dies loses some of theirs. */
@EventBusSubscriber(modid = CTDMod.MODID)
final class SoulHarvest {
    private SoulHarvest() {
    }

    /** Last, once nothing saves them any more. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer bearer) {
            SoulRelease.end(bearer);
            keeper(bearer).ifPresent(keeper -> lose(bearer, keeper));
        } else if (event.getSource().getEntity() instanceof ServerPlayer killer && killer.isAlive() && isMonster(event.getEntity())) {
            keeper(killer).ifPresent(keeper -> take(killer, event.getEntity(), keeper));
        }
    }

    private static java.util.Optional<SoulBanner.Keeper> keeper(ServerPlayer player) {
        return player.registryAccess().lookup(CTDRegistries.SKILL).flatMap(SoulBanner::keeper);
    }

    private static boolean isMonster(LivingEntity dead) {
        return dead instanceof Enemy || dead.getType().getCategory() == MobCategory.MONSTER;
    }

    private static void take(ServerPlayer killer, LivingEntity dead, SoulBanner.Keeper keeper) {
        SoulBannerItem.carried(killer, souls -> souls.count() < keeper.capacity()).ifPresent(banner -> {
            int worth = dead.getType().is(Tags.EntityTypes.BOSSES) ? keeper.boss() : 1;
            SoulBannerItem.store(banner, SoulBannerItem.store(banner).with(BuiltInRegistries.ENTITY_TYPE.getKey(dead.getType()), worth, keeper.capacity()));
            killer.level().addFreshEntity(LooseSoul.of(killer, LooseSoul.State.JOINS, dead.getBoundingBox().getCenter()));
            killer.level().playSound(null, dead.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), killer.getSoundSource(), 1, 1.1f);
        });
    }

    /** All the banners that obey them, not only the first. */
    private static void lose(ServerPlayer bearer, SoulBanner.Keeper keeper) {
        for (int slot = 0; slot < bearer.getInventory().getContainerSize(); slot++) {
            ItemStack stack = bearer.getInventory().getItem(slot);
            if (stack.getItem() instanceof SoulBannerItem && SoulBannerItem.store(stack).obeys(bearer)) {
                SoulStore souls = SoulBannerItem.store(stack);
                SoulBannerItem.store(stack, souls.without(souls.first(Math.round(souls.count() * keeper.lost()))));
            }
        }
    }
}
