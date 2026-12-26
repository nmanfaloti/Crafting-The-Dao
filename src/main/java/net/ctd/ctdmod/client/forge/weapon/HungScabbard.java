package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;
import java.util.WeakHashMap;

import org.joml.Matrix4f;

import net.minecraft.Util;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;

/**
 * Where the scabbard of someone was last seen, from their chest. As soon as the blade is drawn it no longer follows it: it goes back to the hip from
 * there by itself. Someone and what they see of themself have one each.
 */
final class HungScabbard {
    /** Seconds it takes to hang again. */
    private static final float BACK = 0.16f;
    private static final Map<LivingEntity, HungScabbard> SEEN = new WeakHashMap<>();
    private static final Map<LivingEntity, HungScabbard> OWN = new WeakHashMap<>();

    /** Where the blade left it. */
    private Matrix4f left;
    private Matrix4f shown;
    private boolean drawn;
    private long since;

    static HungScabbard of(LivingEntity wearer, boolean ownEyes) {
        return (ownEyes ? OWN : SEEN).computeIfAbsent(wearer, one -> new HungScabbard());
    }

    /**
     * @param wanted where the blade or the hip has it, from the chest
     * @param draws  whether the blade is leaving it
     */
    Matrix4f place(Matrix4f wanted, boolean draws) {
        if (draws && !drawn) {
            left = shown;
            since = Util.getMillis();
        }
        drawn = draws;
        float gone = left == null ? 1 : Math.min(1, (Util.getMillis() - since) / 1000f / BACK);
        shown = gone >= 1 ? new Matrix4f(wanted) : Scabbard.between(left, wanted, (float) Mth.smoothstep(gone));
        return shown;
    }
}
