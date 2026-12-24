package net.ctd.ctdmod.core.definition;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.extermination.GateSword;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The entities of the mod. */
public final class CTDEntities {
    public static final DeferredRegister<EntityType<?>> DR =
            DeferredRegister.create(Registries.ENTITY_TYPE, CTDMod.MODID);

    /** Only lives while its formation runs, which makes it again when needed. */
    public static final DeferredHolder<EntityType<?>, EntityType<GateSword>> GATE_SWORD = DR.register("gate_sword",
            () -> EntityType.Builder.<GateSword>of(GateSword::new, MobCategory.MISC)
                    .sized(GateSword.WIDTH, GateSword.LENGTH).noSave().noSummon().fireImmune()
                    .updateInterval(Integer.MAX_VALUE).build(CTDMod.MODID + ":gate_sword"));

    private CTDEntities() {
    }
}
