package net.ctd.ctdmod.client.forge.weapon;

import com.mojang.blaze3d.shaders.AbstractUniform;
import java.util.Optional;
import javax.annotation.Nullable;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.forge.Forge;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.forge.weapon.Workmanship;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** What the shader {@code forge_essence.glsl} shows on a weapon: its element as a pattern, its quality, its flame on the rim. */
record Finish(int quality, @Nullable ForgeElement element, int flame) {
    /** Of a weapon nobody forged. */
    static final Finish NONE = new Finish(0, null, 0);

    static Finish of(ItemStack stack) {
        Workmanship work = stack.get(Forge.WORK.get());
        return work == null ? NONE : new Finish(1 + work.grade().ordinal(), stack.get(Forge.ELEMENT.get()), color(work.flame()));
    }

    private static int color(Optional<ResourceLocation> flame) {
        var level = Minecraft.getInstance().level;
        return flame.isEmpty() || level == null ? 0
                : level.registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME).getOptional(flame.get()).map(AlchemyFlame::color).orElse(0);
    }

    void apply(ShaderInstance shader) {
        shader.safeGetUniform("Qualite").set((float) quality);
        shader.safeGetUniform("Nature").set(element == null ? 0f : 1 + element.ordinal());
        color(shader.safeGetUniform("Teinte"), element == null ? 0xC8D0DC : element.color());
        color(shader.safeGetUniform("Flamme"), flame);
    }

    private static void color(AbstractUniform uniform, int rgb) {
        uniform.set((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
    }
}
