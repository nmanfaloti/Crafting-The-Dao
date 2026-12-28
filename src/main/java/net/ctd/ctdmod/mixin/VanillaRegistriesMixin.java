package net.ctd.ctdmod.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.ctd.ctdmod.worldgen.land.Lands;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.registries.VanillaRegistries;
import org.spongepowered.asm.mixin.Mixin;

/** The game sometimes makes its own registries, without any mod, to check its commands: our lands are not in them. */
@Mixin(VanillaRegistries.class)
abstract class VanillaRegistriesMixin {
    @WrapMethod(method = "createLookup")
    private static HolderLookup.Provider ctdmod$withoutLands(Operation<HolderLookup.Provider> original) {
        return Lands.without(original::call);
    }
}
