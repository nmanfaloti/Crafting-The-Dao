package net.ctd.ctdmod.client.vfx;

import net.ctd.ctdmod.client.mesh.MeshBuffer;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.io.IOException;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

/** Shaders du mod. */
@EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class CTDShaders {

    private static ShaderInstance nuee;
    private static ShaderInstance effet;
    private static ShaderInstance aura;
    private static ShaderInstance innerWorld;
    private static ShaderInstance fissure;
    private static ShaderInstance mesh;
    private static ShaderInstance haze;
    private static ShaderInstance spirit;
    private static ShaderInstance goldenHand;
    private static ShaderInstance hole;
    private static ShaderInstance voidCrystal;
    private static ShaderInstance warPike;
    private static ShaderInstance azureSword;
    private static ShaderInstance tangIron;

    private CTDShaders() {
    }

    @SubscribeEvent
    public static void onRegisterShaders(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "nuee"), DefaultVertexFormat.POSITION_TEX_COLOR), s -> nuee = s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "effet"), DefaultVertexFormat.POSITION_TEX_COLOR), s -> effet = s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "aura"), DefaultVertexFormat.POSITION_TEX_COLOR), s -> aura = s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "inner_world"), DefaultVertexFormat.POSITION), s -> innerWorld = s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "fissure"), DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP), s -> fissure = s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "mesh"), MeshBuffer.FORMAT), s -> mesh = s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "haze"), DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), s -> haze = s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "spirit"), Spirit.FORMAT), s -> spirit = s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "golden_hand"), MeshBuffer.FORMAT), s -> goldenHand = s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "hole"), DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL), s -> hole = s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "void_crystal"), DefaultVertexFormat.NEW_ENTITY), s -> voidCrystal = s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "war_pike"), MeshBuffer.FORMAT), s -> warPike = s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "azure_sword"), MeshBuffer.FORMAT), s -> azureSword = s);
        event.registerShader(new ShaderInstance(event.getResourceProvider(),
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "tang_iron"), IronBrush.FORMAT), s -> tangIron = s);
    }

    /** Le monde intérieur (voir {@link net.ctd.ctdmod.client.flame.InnerWorld}). */
    public static ShaderInstance innerWorld() {
        return innerWorld;
    }

    /** Le sol fendu en profondeur (voir {@link Fissure}). */
    static ShaderInstance fissure() {
        return fissure;
    }

    /** Les grands modèles gardés par la carte graphique (voir {@link net.ctd.ctdmod.client.mesh.Meshes#renderKept}). */
    public static ShaderInstance mesh() {
        return mesh;
    }

    /** L'air brûlant qui déforme ce qui est derrière lui (voir {@link HazeSerpent}). */
    static ShaderInstance haze() {
        return haze;
    }

    /** Les modèles 3D faits de feu, de glace ou de foudre (voir {@link Spirit}). */
    static ShaderInstance spirit() {
        return spirit;
    }

    /** The hands of Shaolin (see {@link GoldenHand}). */
    static ShaderInstance goldenHand() {
        return goldenHand;
    }

    /** Le trou noir qui courbe l'image autour de lui (voir {@link BlackHoleLens}). */
    static ShaderInstance hole() {
        return hole;
    }

    /** Le vide vu à travers les facettes d'un cristal (voir {@link VoidCrystal}). */
    static ShaderInstance voidCrystal() {
        return voidCrystal;
    }

    /** The spears of the Yang (see {@link WarPikes}). */
    static ShaderInstance warPike() {
        return warPike;
    }

    /** The great swords of the Namgung (see {@link GreatSwords}). */
    static ShaderInstance azureSword() {
        return azureSword;
    }

    /** The needles, legs and lanterns of the Tang (see {@link IronBrush}). */
    static ShaderInstance tangIron() {
        return tangIron;
    }

    static ShaderInstance nuee() {
        return nuee;
    }

    /** Texture et couleur, avec des fondus qui vont jusqu'à zéro (le shader de Minecraft coupe sous 10 % d'opacité). */
    static ShaderInstance effet() {
        return effet;
    }

    /** Auras des pilules, fioles et chaudrons (voir {@link Aura}). */
    static ShaderInstance aura() {
        return aura;
    }
}
