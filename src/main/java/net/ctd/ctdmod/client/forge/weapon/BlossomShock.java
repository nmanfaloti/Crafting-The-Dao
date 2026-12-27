package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.skill.art.Petals;
import net.ctd.ctdmod.skill.art.ArtColor;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A plum blossom of light that opens before a blade, turns a little, and falls apart in petals. */
public final class BlossomShock implements WorldEffect {
    static final ArtColor PLUM = new ArtColor(0xF0457E, 0xFFE0EC);
    private static final int LENGTH = 11;
    private static final float OPENS = 0.35f;
    private static final float TURNS = 0.7f;
    private static final int PER_BLOCK = 14;

    private final Vec3 at;
    private final Vec3 way;
    private final float size;
    private final Petals petals = new Petals(PLUM, LightBrush.Light.PETAL);
    private int age;

    public BlossomShock(Vec3 at, Vec3 way, float size) {
        this.at = at;
        this.way = way;
        this.size = size;
    }

    @Override
    public void tick() {
        if (age++ == 0) {
            petals.burst(at, Math.round(PER_BLOCK * size), 0.10 + 0.16 * size);
            WorldEffects.sound(at, SoundEvents.CHERRY_LEAVES_BREAK, 0.5f + 0.4f * size, 1.3f - 0.2f * size);
        }
        petals.tick();
    }

    @Override
    public boolean isOver() {
        return age >= LENGTH && petals.isEmpty();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        LightBrush light = new LightBrush(new Matrix4f());
        float time = Math.min(1, (age + partialTick) / LENGTH);
        if (time < 1) {
            float opened = Mth.clamp(time / OPENS, 0, 1);
            opened = 1 - (1 - opened) * (1 - opened);
            float shown = 1 - Mth.clamp((time - 0.5f) / 0.5f, 0, 1);
            Vector3f middle = fx.local(at);
            Vector3f right = way.toVector3f().cross(0, 1, 0).normalize();
            float turn = TURNS * time;
            Vector3f aside = new Vector3f(right).mul(Mth.cos(turn)).add(0, Mth.sin(turn), 0).mul(size * opened);
            Vector3f up = new Vector3f(right).mul(-Mth.sin(turn)).add(0, Mth.cos(turn), 0).mul(size * opened);
            light.quad(LightBrush.Light.FLOWER, middle, aside, up, PLUM.deep(), shown, 0);
            light.quad(LightBrush.Light.FLOWER, middle, new Vector3f(aside).mul(0.55f), new Vector3f(up).mul(0.55f), PLUM.bright(), shown, 1);
            light.facing(LightBrush.Light.STAR, middle, size * 0.9f, 0.5f, PLUM.bright(), Math.max(0, 1 - 3 * time), 2);
        }
        petals.draw(fx, light, partialTick);
        light.paint();
    }

    @Override
    public float shake(float partialTick) {
        return 0.10f * size * Math.max(0, 1 - (age + partialTick) / 4);
    }

    @Override
    public Vec3 center() {
        return at;
    }

    @Override
    public double reach() {
        return 40;
    }
}
