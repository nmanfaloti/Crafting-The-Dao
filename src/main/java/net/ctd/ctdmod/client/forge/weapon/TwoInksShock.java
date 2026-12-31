package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.combat.anim.Shock;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.vfx.InkBrush;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The two halves of the great ultimate turn before someone, faster and faster, then they are gone at once. */
final class TwoInksShock implements WorldEffect {
    private static final float OPENS = 4;
    private static final float CLOSES = 3;
    private static final float TURNS = 0.10f;
    private static final float FASTER = 0.035f;

    private final LivingEntity body;
    private final Shock shock;
    private final float lasts;
    private int age;

    TwoInksShock(LivingEntity body, Shock shock) {
        this.body = body;
        this.shock = shock;
        lasts = shock.delay() * 20;
    }

    @Override
    public void tick() {
        age++;
    }

    @Override
    public boolean isOver() {
        return age > lasts + CLOSES || body.isRemoved();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        float time = age + partialTick;
        float yaw = Mth.rotLerp(partialTick, body.yRotO, body.getYRot()) * Mth.DEG_TO_RAD;
        Vec3 ahead = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
        Vec3 right = ahead.cross(new Vec3(0, 1, 0));
        Vec3 at = body.getPosition(partialTick).add(ahead.scale(shock.ahead())).add(0, shock.up(), 0);
        float open = 1 - (float) Math.pow(1 - Math.min(1, time / OPENS), 3);
        float gone = Mth.clamp((time - lasts) / CLOSES, 0, 1);
        float turn = time * (TURNS + FASTER * time);
        float size = shock.size() * open * (1 + 0.5f * gone);
        Vec3 u = right.scale(Mth.cos(turn)).add(0, Mth.sin(turn), 0);
        Vec3 v = right.scale(-Mth.sin(turn)).add(0, Mth.cos(turn), 0);
        InkBrush ink = new InkBrush(fx);
        ink.halves(at, u.scale(size), v.scale(size), 1 - gone);
        ink.paint();
    }

    @Override
    public Vec3 center() {
        return body.position();
    }

    @Override
    public double reach() {
        return 48;
    }
}
