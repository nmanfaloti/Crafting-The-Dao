package net.ctd.ctdmod.mixin;

import java.util.UUID;

import javax.annotation.Nullable;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Changes the target of a shulker bullet. Without one, it falls. */
@Mixin(ShulkerBullet.class)
public interface ShulkerBulletAccessor {
    @Accessor("finalTarget")
    void ctdmod$setFinalTarget(@Nullable Entity target);

    @Accessor("targetId")
    void ctdmod$setTargetId(@Nullable UUID targetId);
}
