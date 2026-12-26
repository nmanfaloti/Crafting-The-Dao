package net.ctd.ctdmod.client.forge.weapon;

import java.io.IOException;

import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexBuffer;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** A weapon of the forge made of light alone: its own shape, clear in its middle and bright on its sides. */
final class QiLikeness {
    /** How much greater than its model a weapon is in a hand. */
    private static final float IN_HAND = 1.2f;
    @Nullable
    private static ShaderInstance shader;

    private QiLikeness() {
    }

    static boolean has(ItemStack item) {
        return item.getItem() instanceof SpiritWeaponItem;
    }

    /**
     * @param held from the weapon, its hand at the origin and its length along y, to the camera
     * @param left whether it is worn on the left hand
     */
    static void draw(ItemStack item, Matrix4f held, boolean left, int rgb, float strength) {
        if (shader == null || !(item.getItem() instanceof SpiritWeaponItem weapon)) {
            return;
        }
        WeaponLook look = WeaponLook.of(weapon.code());
        VertexBuffer model = WeaponMeshes.ready(weapon.code(), look.model());
        if (model == null) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        shader.safeGetUniform("Modele").set(new Matrix4f(held).scale(IN_HAND * look.size()).scale(left ? -1 : 1, 1, 1).translate(0, -look.grip(), 0));
        shader.safeGetUniform("Element").set((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
        shader.safeGetUniform("Strength").set(strength);
        model.bind();
        model.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), shader);
        VertexBuffer.unbind();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    @EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
    static final class Shaders {
        private Shaders() {
        }

        @SubscribeEvent
        static void onRegister(RegisterShadersEvent event) throws IOException {
            event.registerShader(new ShaderInstance(event.getResourceProvider(), ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "qi_likeness"), DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL),
                    loaded -> shader = loaded);
        }
    }
}
