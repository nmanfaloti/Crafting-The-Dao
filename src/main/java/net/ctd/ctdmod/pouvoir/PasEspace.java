package net.ctd.ctdmod.pouvoir;

import java.util.Optional;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.Grip;
import net.ctd.ctdmod.combat.CombatQi;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.data.CultivationEvent;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.ctd.ctdmod.minigame.MiniGameManager;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.PasEspacePayload;
import net.ctd.ctdmod.skill.SkillCaster;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;

/**
 * Grand Ascension : le joueur disparaît dans une faille et ressort quelques blocs plus loin, même derrière un mur d'un
 * bloc d'épaisseur. Un mur plus épais, ou un bloc incassable, l'arrête.
 * <p>
 * Le trajet est annoncé par un {@link EntityTeleportEvent} : ce qui retient un joueur (prison, extermination, salle
 * secrète…) l'annule sans connaître ce pouvoir.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class PasEspace {

    public static final String TOUCHE = "key.ctdmod.pas_espace";

    /** Distance la plus longue, en blocs. */
    public static final double PORTEE = 8;
    /** Part de la réserve de Qi. */
    public static final float COUT = .1F;
    /** Attente entre deux pas, en ticks. */
    private static final int ATTENTE = 20;
    private static final String ATTENTE_NOM = "pas_espace";

    /** Écart entre deux places essayées, en blocs. */
    private static final double PAS = .25;
    /** Un trajet plus court ne vaut rien. */
    private static final double MINIMUM = 1;
    /** Un peu plus que l'épaisseur d'un bloc, jamais celle de deux. */
    private static final double TOLERANCE = .3;
    /** En regardant moins haut ou moins bas que cet angle, on reste à la même hauteur. */
    private static final float A_PLAT = 40;
    /** Marches montées en chemin, en blocs. Seulement à plat : ailleurs, elles feraient passer un plafond de deux blocs. */
    private static final double[] MARCHES = {0, .5, 1};
    private static final double[] SANS_MARCHE = {0};

    private static final double VISIBLE = 64;

    private PasEspace() {
    }

    public static void faire(ServerPlayer player) {
        if (!Pouvoirs.aAtteint(player, CultivationTier.GRAND_ASCENSION)) {
            dire(player, "message.ctdmod.pas_espace.royaume");
            return;
        }
        if (!estLibre(player) || Cooldowns.isRunning(player, ATTENTE_NOM)) {
            return;
        }
        if (!CombatQi.canPay(player, COUT)) {
            dire(player, "message.ctdmod.combat.no_qi");
            return;
        }
        Vec3 depart = player.position();
        Optional<Vec3> trouvee = arrivee(player, direction(player));
        if (trouvee.isEmpty()) {
            dire(player, "message.ctdmod.pas_espace.bloque");
            return;
        }
        Vec3 voulue = trouvee.get();
        EntityTeleportEvent trajet = new EntityTeleportEvent(player, voulue.x, voulue.y, voulue.z);
        if (NeoForge.EVENT_BUS.post(trajet).isCanceled()) {
            return;
        }
        Vec3 arrivee = trajet.getTarget();
        CombatQi.spend(player, COUT);
        Cooldowns.start(player, ATTENTE_NOM, ATTENTE);
        player.teleportTo(arrivee.x, arrivee.y, arrivee.z);
        player.resetFallDistance();
        CTDNetworking.sendNear(player.serverLevel(), arrivee, VISIBLE, new PasEspacePayload(player.getId(), depart, arrivee));
    }

    private static boolean estLibre(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isSleeping() && !player.isPassenger()
            && !Grip.isHeld(player) && !Fighter.of(player).isBroken() && !SkillCaster.of(player).isCasting()
            && !MeditationServerHandler.estEnMeditation(player) && !MiniGameManager.isPlaying(player);
    }

    private static Vec3 direction(ServerPlayer player) {
        float hauteur = Math.abs(player.getXRot()) < A_PLAT ? 0 : player.getXRot();
        return Vec3.directionFromRotation(hauteur, player.getYRot());
    }

    /** La place libre la plus lointaine dans cette direction. */
    private static Optional<Vec3> arrivee(ServerPlayer player, Vec3 direction) {
        double murFranchi = trajetDansUnBloc(player, direction) + TOLERANCE;
        Vec3 meilleure = null;
        double dansLeMur = 0;
        double[] montees = direction.y == 0 ? MARCHES : SANS_MARCHE;
        for (double distance = PAS; distance <= PORTEE; distance += PAS) {
            Vec3 place = player.position().add(direction.scale(distance));
            if (toucheIncassable(player, place)) {
                break;
            }
            Vec3 libre = placeLibre(player, place, montees);
            if (libre != null) {
                dansLeMur = 0;
                meilleure = distance >= MINIMUM ? libre : null;
            } else {
                dansLeMur += PAS;
                if (dansLeMur > murFranchi) {
                    break;
                }
            }
        }
        return Optional.ofNullable(meilleure);
    }

    /** Longueur pendant laquelle le corps touche un mur d'un bloc, traversé dans cette direction. */
    private static double trajetDansUnBloc(ServerPlayer player, Vec3 direction) {
        double x = Math.abs(direction.x);
        double y = Math.abs(direction.y);
        double z = Math.abs(direction.z);
        return y > x && y > z ? (1 + player.getBbHeight()) / y : (1 + player.getBbWidth()) / Math.max(x, z);
    }

    private static Vec3 placeLibre(ServerPlayer player, Vec3 place, double[] montees) {
        for (double montee : montees) {
            Vec3 essai = place.add(0, montee, 0);
            AABB corps = corps(player, essai);
            if (player.level().noCollision(player, corps)
                && player.level().getWorldBorder().isWithinBounds(corps)
                && BlockPos.betweenClosedStream(corps).noneMatch(pos -> player.level().getFluidState(pos).is(FluidTags.LAVA))) {
                return essai;
            }
        }
        return null;
    }

    private static boolean toucheIncassable(ServerPlayer player, Vec3 place) {
        return BlockPos.betweenClosedStream(corps(player, place)).anyMatch(pos -> {
            BlockState bloc = player.level().getBlockState(pos);
            return bloc.getDestroySpeed(player.level(), pos) < 0 && !bloc.getCollisionShape(player.level(), pos).isEmpty();
        });
    }

    /** À peine plus petit que le joueur : le sol qu'il touche n'est pas un obstacle. */
    private static AABB corps(ServerPlayer player, Vec3 place) {
        return player.getDimensions(player.getPose()).makeBoundingBox(place).deflate(1e-4);
    }

    private static void dire(ServerPlayer player, String message) {
        player.displayClientMessage(Component.translatable(message), true);
    }

    @SubscribeEvent
    public static void onRoyaumeAtteint(CultivationEvent.RoyaumeAtteint event) {
        if (event.getRoyaume() == CultivationTier.GRAND_ASCENSION.getLevel()) {
            event.getJoueur().displayClientMessage(
                Component.translatable("message.ctdmod.pas_espace.acquis", Component.keybind(TOUCHE)), false);
        }
    }
}
