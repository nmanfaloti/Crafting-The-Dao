package net.ctd.ctdmod.client.combat.anim;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.client.cultivation.flight.Riders;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** The body of someone on a flying artifact: standing along it, hands behind their back, leaning as they go faster. A skill has its own pose. */
final class RiderPose {
    private static final String CALM = "flight/ride";
    private static final String FAST = "flight/ride_fast";
    /** In blocks per second: they lean no more beyond. */
    private static final float FULL_LEAN = 20;

    /** The head turns no more than this from the way they go, in radians. */
    private static final float NECK = 1.2f;

    private static final BodyPose SHOWN = new BodyPose();
    private static final BodyPose RIDING = new BodyPose();
    private static final BodyPose LEANING = new BodyPose();
    @Nullable
    private static Entity last;

    private RiderPose() {
    }

    private static boolean rides(Entity entity) {
        return entity instanceof Player player && !CombatAnimator.isOnlyHands(player) && Riders.settled(player, 1) > 0;
    }

    /** How someone was last drawn, or nothing if they do not ride. */
    @Nullable
    static BodyPose shown(Entity entity) {
        return entity == last && rides(entity) ? SHOWN : null;
    }

    /** Called after the usual pose of a player. Angles in radians. Tells whether the model was moved. */
    static boolean pose(Entity entity, PlayerModel<?> model, float yaw, float pitch) {
        CombatAnimation calm = CombatAnimations.get(CALM);
        CombatAnimation fast = CombatAnimations.get(FAST);
        if (!rides(entity) || calm == null || fast == null) {
            last = entity == last ? null : last;
            return false;
        }
        Player player = (Player) entity;
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        calm.sample(0, RIDING);
        fast.sample(0, LEANING);
        RIDING.mix(LEANING, (float) Mth.smoothstep(Math.min(1, Riders.speed(player, partialTick) / FULL_LEAN)));
        RIDING.look(Mth.clamp(yaw, -NECK, NECK), pitch);
        BodyPose moved = CombatAnimator.moved(player);
        if (moved == null) {
            SHOWN.read(model, CombatBodyLayer.lean(player, player.getMainHandItem()));
        } else {
            SHOWN.set(moved);
        }
        SHOWN.mix(RIDING, Riders.settled(player, partialTick));
        SHOWN.apply(model);
        CombatBodyLayer.dress(model);
        last = entity;
        return true;
    }
}
