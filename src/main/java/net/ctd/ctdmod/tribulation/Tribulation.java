package net.ctd.ctdmod.tribulation;

import net.ctd.ctdmod.network.TribulationPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Tribulation céleste : déroulé partagé par le serveur et le client.
 * <p>
 * Les éclairs tombent à des ticks fixes ({@link #TICKS_FOUDRE}, {@link #TICK_CHATIMENT}) : l'effet visuel et
 * les dégâts ({@link EpreuveTribulation}) suivent la même horloge.
 */
public final class Tribulation {

    /** Images de la scène Blender d'origine (30 i/s) auxquelles tombe un éclair. */
    private static final int[] IMAGES_FOUDRE = {
        158, 162, 165, 169, 172, 175, 178, 181, 184, 187, 190, 193, 196, 199, 202, 205, 208, 211, 214, 217, 220
    };

    /** Durée totale de l'effet, en ticks (11 secondes). */
    public static final int DUREE_TICKS = 220;

    /** Ticks, depuis le début, auxquels tombent les éclairs autour du joueur. */
    public static final int[] TICKS_FOUDRE = new int[IMAGES_FOUDRE.length];

    /**
     * Numéros des éclairs que l'on entend et qui blessent le joueur. Pas tous : un coup par éclair ferait
     * une rafale mécanique de sons et de flashs rouges.
     */
    public static final int[] ECLAIRS_FRAPPANTS = {0, 4, 8, 11, 14, 18};

    /** Tick du châtiment final, qui frappe le joueur lui-même. */
    public static final int TICK_CHATIMENT = versTick(226);

    static {
        for (int i = 0; i < IMAGES_FOUDRE.length; i++) {
            TICKS_FOUDRE[i] = versTick(IMAGES_FOUDRE[i]);
        }
    }

    private Tribulation() {
    }

    /** Convertit une image de la scène (30 i/s, première image = 1) en tick de jeu. */
    public static int versTick(int image) {
        return Math.round((image - 1) / 1.5F);
    }

    /** Images de la scène auxquelles tombe un éclair (copie). */
    public static int[] imagesFoudre() {
        return IMAGES_FOUDRE.clone();
    }

    /**
     * Lance l'effet visuel pour le joueur et pour tous ceux qui le voient.
     *
     * @param player joueur qui franchit un royaume
     */
    public static void declencher(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new TribulationPayload(
            player.getId(), player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getRandom().nextLong(),
            TribulationBlessing.of(player)));
    }
}
