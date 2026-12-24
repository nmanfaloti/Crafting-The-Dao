package net.ctd.ctdmod.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.ctd.ctdmod.formation.effect.TimeRiverEffect;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** Some formations add to the experience a furnace gives. */
@Mixin(AbstractFurnaceBlockEntity.class)
abstract class FurnaceExperienceMixin {
    /** What it made since its experience was last taken, by recipe. */
    @Shadow
    @Final
    private Object2IntOpenHashMap<ResourceLocation> recipesUsed;

    @Inject(method = "getRecipesToAwardAndPopExperience", at = @At("RETURN"))
    private void ctdmod$giveMoreExperience(ServerLevel level, Vec3 place,
            CallbackInfoReturnable<List<RecipeHolder<?>>> info) {
        float given = 0;
        for (RecipeHolder<?> recipe : info.getReturnValue()) {
            given += recipesUsed.getInt(recipe.id()) * ((AbstractCookingRecipe) recipe.value()).getExperience();
        }
        TimeRiverEffect.addExperience(level, ((BlockEntity) (Object) this).getBlockPos(), place, given);
    }
}
