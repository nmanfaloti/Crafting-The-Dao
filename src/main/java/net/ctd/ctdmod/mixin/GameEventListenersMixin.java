package net.ctd.ctdmod.mixin;

import java.util.Optional;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.ctd.ctdmod.formation.concealment.Concealments;
import net.ctd.ctdmod.formation.concealment.MuffledSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.gameevent.EuclideanGameEventListenerRegistry;
import net.minecraft.world.level.gameevent.GameEventListener;
import net.minecraft.world.phys.Vec3;

/** Those who feel vibrations, like wardens, must come closer to a formation that muffles its sounds. */
@Mixin(EuclideanGameEventListenerRegistry.class)
abstract class GameEventListenersMixin {
    @ModifyReturnValue(method = "getPostableListenerPosition", at = @At("RETURN"))
    private static Optional<Vec3> ctdmod$muffle(Optional<Vec3> position, ServerLevel level, Vec3 event,
            GameEventListener listener) {
        return Concealments.isEmpty() ? position : position.filter(ear -> ear.closerThan(event,
                listener.getListenerRadius() * MuffledSounds.reach(level, event, ear) + 1));
    }
}
