package net.ctd.ctdmod.mixin;

import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Gives access to the fire of a furnace and to what it cooks. */
@Mixin(AbstractFurnaceBlockEntity.class)
public interface AbstractFurnaceAccessor {
    /** Ticks before the fire goes out, or 0. */
    @Accessor("litTime")
    int ctdmod$litTime();

    @Accessor("litTime")
    void ctdmod$setLitTime(int ticks);

    /** Ticks already spent on the item, up to the total time. */
    @Accessor("cookingProgress")
    int ctdmod$cookingProgress();

    @Accessor("cookingProgress")
    void ctdmod$setCookingProgress(int ticks);

    @Accessor("cookingTotalTime")
    int ctdmod$cookingTotalTime();
}
