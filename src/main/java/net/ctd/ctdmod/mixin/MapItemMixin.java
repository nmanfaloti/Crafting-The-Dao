package net.ctd.ctdmod.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.ctd.ctdmod.formation.concealment.Concealments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.chunk.LevelChunk;

/** Maps draw what the player who holds them sees. */
@Mixin(MapItem.class)
abstract class MapItemMixin {
    @ModifyExpressionValue(method = "update", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getChunk(II)Lnet/minecraft/world/level/chunk/LevelChunk;"))
    private LevelChunk ctdmod$drawIllusion(LevelChunk chunk, @Local(argsOnly = true) Entity holder) {
        return holder instanceof ServerPlayer player ? Concealments.seenBy(player, chunk) : chunk;
    }
}
