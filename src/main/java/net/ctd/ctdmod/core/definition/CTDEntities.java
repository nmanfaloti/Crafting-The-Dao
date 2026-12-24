package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.FlameProjectile;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The entities of the mod. */
public final class CTDEntities {
    private static final DeferredRegister<EntityType<?>> DR = DeferredRegister.create(Registries.ENTITY_TYPE, CTDMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<FlameProjectile>> FLAME_PROJECTILE =
            DR.register("flame_projectile", () -> EntityType.Builder.<FlameProjectile>of(FlameProjectile::new, MobCategory.MISC)
                    .sized(0.5f, 0.5f).clientTrackingRange(6).updateInterval(1).setShouldReceiveVelocityUpdates(true)
                    .noSummon().fireImmune().build("flame_projectile"));

    private CTDEntities() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }
}
