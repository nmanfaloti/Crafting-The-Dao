package net.ctd.ctdmod.mixin;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** To write with the letters of the pages in a field, which only knows the usual ones. */
@Mixin(Font.class)
public interface FontAccessor {
    @Invoker("getFontSet")
    FontSet ctdmod$fontSet(ResourceLocation id);
}
