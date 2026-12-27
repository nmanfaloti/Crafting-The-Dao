package net.ctd.ctdmod.client.forge.weapon;

import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.skill.art.Petals;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** A cut of rose light, much wider than its blade, that comes apart in petals all along. */
public final class PetalCrescent implements WorldEffect {
    private static final int PETALS = 11;
    private static final double GOES = 0.16;

    private final CrescentShock cut;
    private final Petals petals = new Petals(BlossomShock.PLUM, LightBrush.Light.PETAL);

    public PetalCrescent(Vec3 at, Vector3f way, Vector3f aside, float size, float arc) {
        cut = new CrescentShock(at, way, aside, size, arc, BlossomShock.PLUM.deep());
        for (int i = 0; i < PETALS; i++) {
            float angle = arc * ((i + 0.5f) / PETALS - 0.5f);
            Vector3f out = new Vector3f(way).mul(Mth.cos(angle)).fma(Mth.sin(angle), aside);
            Vec3 there = new Vec3(out);
            petals.fling(at.add(there.scale(size * 0.9)), there.scale(GOES), 0.05);
        }
    }

    @Override
    public void tick() {
        cut.tick();
        petals.tick();
    }

    @Override
    public boolean isOver() {
        return cut.isOver() && petals.isEmpty();
    }

    @Override
    public void render(FxBrush fx, float partialTick) {
        if (!cut.isOver()) {
            cut.render(fx, partialTick);
        }
        LightBrush light = new LightBrush(new Matrix4f());
        petals.draw(fx, light, partialTick);
        light.paint();
    }

    @Override
    public Vec3 center() {
        return cut.center();
    }

    @Override
    public double reach() {
        return cut.reach();
    }
}
