package net.ctd.ctdmod.mixin;

import java.util.List;
import java.util.stream.Stream;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import net.ctd.ctdmod.formation.FormationGuard;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonStructureResolver;

/** A piston does not move if it would move or break a block of a formation. */
@Mixin(PistonStructureResolver.class)
abstract class PistonMixin {
    @Shadow
    @Final
    private Level level;
    @Shadow
    @Final
    private List<BlockPos> toPush;
    @Shadow
    @Final
    private List<BlockPos> toDestroy;

    @Inject(method = "resolve", at = @At("RETURN"), cancellable = true)
    private void ctdmod$spareFormations(CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && Stream.concat(toPush.stream(), toDestroy.stream())
                .anyMatch(pos -> FormationGuard.isProtected(level, pos))) {
            result.setReturnValue(false);
        }
    }
}
