package net.ctd.ctdmod.data;

import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

/** Veines Spirituelles proches d'un joueur, côté serveur. */
public final class VeinesSpirituelles {

    /** Blocs qui comptent comme une Veine Spirituelle. */
    public static final TagKey<Block> VEINES =
        TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "spirit_veins"));

    /** Hauteur, au-dessus des pieds, du point vers lequel le Qi afflue. */
    private static final double DANTIAN = 0.6;

    /** Nombre de courants de Qi affichés à chaque gain. */
    private static final int COURANTS = 10;

    private VeinesSpirituelles() {
    }

    public static boolean estProche(ServerPlayer player) {
        return BlockPos.findClosestMatch(player.blockPosition(), CultivationSettings.SPIRIT_VEIN_RANGE,
            CultivationSettings.SPIRIT_VEIN_RANGE, p -> player.level().getBlockState(p).is(VEINES)).isPresent();
    }

    /** Fait affluer le Qi des veines proches vers le joueur ; sans effet s'il n'y en a pas. */
    public static void afficherCourants(ServerPlayer player) {
        int r = CultivationSettings.SPIRIT_VEIN_RANGE;
        List<Vec3> veines = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(player.blockPosition().offset(-r, -r, -r), player.blockPosition().offset(r, r, r))) {
            if (player.level().getBlockState(p).is(VEINES)) {
                veines.add(Vec3.atCenterOf(p));
            }
        }
        Vec3 cible = player.position().add(0, DANTIAN, 0);
        for (int i = 0; i < COURANTS && !veines.isEmpty(); i++) {
            Vec3 ecart = veines.get(player.getRandom().nextInt(veines.size())).subtract(cible);
            // Avec un nombre nul, le décalage est transmis tel quel : c'est le point de départ du grain.
            player.serverLevel().sendParticles(CTDParticles.QI_ABSORB.get(), cible.x, cible.y, cible.z, 0, ecart.x, ecart.y, ecart.z, 1);
        }
    }
}
