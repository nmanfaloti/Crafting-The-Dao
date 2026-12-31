package net.ctd.ctdmod.client.sect;

import java.util.HashMap;
import java.util.Map;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.village.murim.folk.Resident;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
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

    private static ResourceLocation outfit(String name) {
        return ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "village/" + name);
    }

    private static boolean isThere(ResourceLocation outfit) {
        return Minecraft.getInstance().getResourceManager().getResource(outfit.withPath(path -> "outfits/" + path + ".json")).isPresent();
    }
}
