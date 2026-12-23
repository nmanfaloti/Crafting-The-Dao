package net.ctd.ctdmod.recipe;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The completion effects of the mod. */
public final class CompletionEffects {
    public static final DeferredRegister<CompletionEffect> DR =
            DeferredRegister.create(CTDRegistries.COMPLETION_EFFECT_KEY, CTDMod.MODID);

    /** Purely visual lightning: no damage and no fire. */
    public static final DeferredHolder<CompletionEffect, CompletionEffect> LIGHTNING = DR.register("lightning",
            () -> (level, pos) -> {
                LightningBolt lightning = EntityType.LIGHTNING_BOLT.create(level);
                if (lightning != null) {
                    lightning.moveTo(Vec3.atBottomCenterOf(pos));
                    lightning.setVisualOnly(true);
                    level.addFreshEntity(lightning);
                }
            });

    private CompletionEffects() {
    }

    public static void register(IEventBus modEventBus) {
        DR.register(modEventBus);
    }
}
