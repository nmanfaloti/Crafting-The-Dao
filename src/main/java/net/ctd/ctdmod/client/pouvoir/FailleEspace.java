package net.ctd.ctdmod.client.pouvoir;

import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.network.PasEspacePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Les deux failles du Pas de l'espace, aux couleurs de la transition vers Grand Ascension : une au départ, une à l'arrivée. */
public final class FailleEspace implements WorldEffect {

    private static final int VIOLET = 0x9A4DFF;
    private static final int CYAN = 0x2FD8FF;
    private static final int BLANC = 0xE6F8FF;

    /** En ticks : la faille s'ouvre d'un coup, puis se referme. */
    private static final float OUVERTURE = 1.5F;
    private static final int DUREE = 12;
    /** Ticks pendant lesquels les autres joueurs voient le corps à l'arrivée, sans glissement. */
    private static final int SANS_GLISSER = 2;

    private static final double HAUTEUR = 2.5;
    private static final int POINTS = 10;
    /** Plus près des yeux que cette distance, une faille remplirait l'écran. */
    private static final double TROP_PRES = 1.6;

    private final PasEspacePayload pas;
    private int age;

    private FailleEspace(PasEspacePayload pas) {
        this.pas = pas;
    }

    public static void montrer(PasEspacePayload pas) {
        WorldEffects.add(new FailleEspace(pas));
        WorldEffects.sound(pas.depart(), SoundEvents.CHORUS_FRUIT_TELEPORT, .5F, .8F);
        WorldEffects.sound(pas.arrivee(), SoundEvents.CHORUS_FRUIT_TELEPORT, .7F, 1.25F);
    }

    @Override
    public void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        Entity corps = minecraft.level == null || age > SANS_GLISSER ? null : minecraft.level.getEntity(pas.joueur());
        if (corps != null && corps != minecraft.player) {
            Vec3 la = pas.arrivee();
            corps.lerpTo(la.x, la.y, la.z, corps.getYRot(), corps.getXRot(), 1);
            corps.moveTo(la.x, la.y, la.z, corps.getYRot(), corps.getXRot());
        }
        age++;
    }

    @Override
    public boolean isOver() {
        return age >= DUREE;
    }

    @Override
    public Vec3 center() {
        return pas.arrivee();
    }

    @Override
    public double reach() {
        return 64;
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float t = age + partialTick;
        faille(brush, pas.depart(), t, 1);
        faille(brush, pas.arrivee(), t, 2);
    }

    private static void faille(FxBrush brush, Vec3 pied, float t, int graine) {
        Vec3 milieu = pied.add(0, HAUTEUR / 2, 0);
        float force = Mth.clamp(t / OUVERTURE, 0, 1) * Mth.clamp((DUREE - t) / (DUREE - OUVERTURE), 0, 1);
        if (force <= 0 || milieu.closerThan(brush.camera(), TROP_PRES)) {
            return;
        }
        List<Vec3> ligne = new ArrayList<>(POINTS);
        for (int i = 0; i < POINTS; i++) {
            ligne.add(pied.add(0, HAUTEUR * i / (POINTS - 1), 0));
        }
        fente(brush, ligne, .62F * force, VIOLET, .75F * force, graine);
        fente(brush, ligne, .32F * force, CYAN, .9F * force, graine + 2);
        fente(brush, ligne, .1F * force, BLANC, force, graine + 4);
        brush.facing(Effect.GLOW, milieu, 1.5F, VIOLET, .45F * force, graine);
        brush.facing(Effect.SPARKS, milieu, 1.2F, CYAN, .7F * force, graine);
    }

    /** Large au milieu, fine aux deux bouts. */
    private static void fente(FxBrush brush, List<Vec3> ligne, float largeur, int couleur, float force, int graine) {
        brush.ribbon(Effect.BEAM, ligne, le -> largeur * Mth.sin(le * Mth.PI), couleur, le -> force, graine);
    }
}
