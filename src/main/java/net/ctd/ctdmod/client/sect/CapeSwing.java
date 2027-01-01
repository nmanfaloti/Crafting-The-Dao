package net.ctd.ctdmod.client.sect;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * How the cape of someone swings, in radians: the numbers of {@link net.minecraft.client.renderer.entity.layers.CapeLayer}, that drags it behind a player.
 *
 * @param lift how far it goes back
 * @param lean how far it goes to a side
 */
record CapeSwing(float lift, float lean) {
    static final CapeSwing NONE = new CapeSwing(0, 0);

    private static final float FALL = 10;
    private static final float FALL_LOW = -6;
    private static final float FALL_HIGH = 32;
    private static final float DRAG = 100;
    private static final float DRAG_HIGH = 150;
    private static final float TURN_HIGH = 20;
    private static final float STEP = 6;
    private static final float STEP_HIGH = 32;
    /** Only players drag a cape in the game: for the others, how far it goes back at a full walk, in degrees. */
    private static final float WALKS = 35;

    static CapeSwing of(LivingEntity one) {
        float part = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        return one instanceof Player player ? dragged(player, part) : new CapeSwing(WALKS * Math.min(1, one.walkAnimation.speed(part)) * Mth.DEG_TO_RAD, 0);
    }

    private static CapeSwing dragged(Player player, float part) {
        double x = Mth.lerp(part, player.xCloakO, player.xCloak) - Mth.lerp(part, player.xo, player.getX());
        double y = Mth.lerp(part, player.yCloakO, player.yCloak) - Mth.lerp(part, player.yo, player.getY());
        double z = Mth.lerp(part, player.zCloakO, player.zCloak) - Mth.lerp(part, player.zo, player.getZ());
        float facing = Mth.rotLerp(part, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        double ahead = Mth.sin(facing);
        double aside = -Mth.cos(facing);
        float fall = Mth.clamp((float) y * FALL, FALL_LOW, FALL_HIGH);
        float drag = Mth.clamp((float) (x * ahead + z * aside) * DRAG, 0, DRAG_HIGH);
        float turn = Mth.clamp((float) (x * aside - z * ahead) * DRAG, -TURN_HIGH, TURN_HIGH);
        float step = Mth.sin(Mth.lerp(part, player.walkDistO, player.walkDist) * STEP) * STEP_HIGH * Mth.lerp(part, player.oBob, player.bob);
        return new CapeSwing((drag / 2 + fall + step) * Mth.DEG_TO_RAD, turn / 2 * Mth.DEG_TO_RAD);
    }
}
