package net.ctd.ctdmod.village.murim.talk;

import java.util.Optional;

import net.ctd.ctdmod.sect.SectMember;
import net.ctd.ctdmod.sect.outfit.OutfitItem;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;

/** A player and the one of a village they talk with. */
public record Scene(ServerLevel level, ServerPlayer player, Mob other, Village village) {
    public Acquaintances acquaintances() {
        return Acquaintances.of(other);
    }

    public Optional<String> rank() {
        return other instanceof WanderingCultivator one ? one.member().map(SectMember::rank) : Optional.empty();
    }

    /** Whether the player wears the clothes of this sect. */
    public boolean wears(ResourceLocation sect) {
        for (var stack : player.getArmorSlots()) {
            ResourceLocation outfit = OutfitItem.outfit(stack);
            if (outfit != null && outfit.getNamespace().equals(sect.getNamespace()) && outfit.getPath().startsWith(sect.getPath() + "_")) {
                return true;
            }
        }
        return false;
    }
}
