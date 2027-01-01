package net.ctd.ctdmod.client.sect;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.sect.outfit.OutfitItem;
import net.ctd.ctdmod.village.murim.folk.Resident;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.npc.Villager;

/** The clothes and the heads of the villagers of the murim: made by {@code tools/outfits/village/export.py}, one file for each trade, cut and sex, and one for each head. */
final class Wardrobe {
    private static final String ANYONE = "none";
    private static final String CHILD = "child";
    private static final Map<String, Boolean> KNOWN = new HashMap<>();

    private Wardrobe() {
    }

    /** Those who have a trade of another mod are dressed as those who have none. */
    static ResourceLocation clothes(Villager one, Resident who) {
        String trade = who.role().isPresent() ? who.role().get().getPath() : one.isBaby() ? CHILD : BuiltInRegistries.VILLAGER_PROFESSION.getKey(one.getVillagerData().getProfession()).getPath();
        String rest = "_" + who.cut() + "_" + (who.woman() ? "woman" : "man");
        return outfit((KNOWN.computeIfAbsent(trade, name -> isThere(outfit(name + rest))) ? trade : ANYONE) + rest);
    }

    static ResourceLocation head(Resident who) {
        return outfit("head_" + who.face() + "_" + who.hair());
    }

    /** A hat hides the hair under it. */
    static void draw(PoseStack stack, MultiBufferSource buffers, int light, int overlay, OutfitPose pose, ResourceLocation clothes, ResourceLocation head) {
        boolean hasHat = OutfitModel.of(clothes).filter(model -> model.piece(EquipmentSlot.HEAD) != null).isPresent();
        OutfitModel.of(clothes).ifPresent(model -> model.pieces().forEach(piece -> piece.draw(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(OutfitItem.texture(clothes))), pose, light, overlay, -1)));
        OutfitModel.of(head).ifPresent(model -> {
            VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(OutfitItem.texture(head)));
            if (model.person() != null) {
                model.person().draw(stack, out, pose, light, overlay, -1);
            }
            if (!hasHat && model.piece(EquipmentSlot.HEAD) != null) {
                model.piece(EquipmentSlot.HEAD).draw(stack, out, pose, light, overlay, -1);
            }
        });
    }

    private static ResourceLocation outfit(String name) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "village/" + name);
    }

    private static boolean isThere(ResourceLocation outfit) {
        return Minecraft.getInstance().getResourceManager().getResource(outfit.withPath(path -> "outfits/" + path + ".json")).isPresent();
    }
}
