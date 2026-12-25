package net.ctd.ctdmod.mixin;

import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.ctd.ctdmod.formation.trap.Confinement;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The prisoners of a formation also collide with its walls. */
@Mixin(Entity.class)
abstract class EntityCollisionMixin {
    @ModifyReturnValue(method = "collectColliders", at = @At("RETURN"))
    private static List<VoxelShape> ctdmod$addPrisonWalls(List<VoxelShape> colliders, @Nullable Entity entity,
            Level level, List<VoxelShape> others, AABB box) {
        Optional<Confinement> confinement = entity == null ? Optional.empty() : Confinement.around(entity);
        return confinement.isEmpty() ? colliders : ImmutableList.<VoxelShape>builder().addAll(colliders)
                .add(confinement.get().wallsFor(entity)).build();
    }
}
