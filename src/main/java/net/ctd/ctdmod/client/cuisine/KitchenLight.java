package net.ctd.ctdmod.client.cuisine;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.cuisine.CookingPotEntity;
import net.ctd.ctdmod.cuisine.CookingSettings;
import net.ctd.ctdmod.cuisine.Doneness;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** Steam, embers and light over what cooks and what is served. Everything is in blocks, from the corner of the block. */
final class KitchenLight {
    private static final int GOLD = 0xFFC94A;
    private static final int PALE_GOLD = 0xFFF0B8;
    private static final int WHITE_STEAM = 0xC9D2DA;
    private static final int SOOT = 0x33251E;
    private static final int EMBER = 0xFF7A28;
    private static final int GUST = 14;
    private static final int POINTS = 24;

    private KitchenLight() {
    }

    private static int mixed(int one, int other, float part) {
        return FastColor.ARGB32.lerp(Mth.clamp(part, 0, 1), FastColor.ARGB32.opaque(one), FastColor.ARGB32.opaque(other)) & 0xFFFFFF;
    }

    private static int seed(BlockPos pos) {
        return Math.floorMod(pos.hashCode() * 31, 200);
    }

    /** Puffs that climb, widen and sway. @param strong from 0 to 1 */
    private static void steam(PoseStack pose, MultiBufferSource buffers, float from, float high, int puffs, int rgb, float strong, float time, int seed) {
        for (int i = 0; i < puffs; i++) {
            float life = Mth.frac(time * (0.011f + 0.009f * strong) + (float) i / puffs);
            float angle = seed + i * 2.4f + life * 2.2f;
            float far = 0.12f + 0.16f * life;
            Aura.draw(Effect.MIST, pose, buffers, 0.5f + Mth.cos(angle) * far, from + high * life, 0.5f + Mth.sin(angle) * far,
                    0.2f + 0.42f * life, 0, rgb, (0.35f + 0.5f * strong) * Mth.sin(Mth.PI * life), seed + i);
        }
    }

    static void pot(CookingPotEntity pot, float top, int dish, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        long now = pot.getLevel().getGameTime();
        float time = now % 100_000 + partialTick;
        int seed = seed(pot.getBlockPos());
        float strong = (pot.heat() - CookingSettings.HEAT_LEAST) / (CookingSettings.HEAT_MOST - CookingSettings.HEAT_LEAST);
        fire(pot, now + partialTick - pot.woken(), strong, pose, buffers, seed);
        if (!pot.hasWater() || !pot.isHot()) {
            return;
        }
        boolean isBurnt = pot.doneness() == Doneness.BURNT;
        int rgb = WHITE_STEAM;
        if (isBurnt) {
            rgb = SOOT;
        } else if (pot.isCooking()) {
            // Golden over the right fire, then dark before it sticks
            rgb = pot.isRight() ? mixed(PALE_GOLD, dish, 0.45f) : mixed(WHITE_STEAM, dish, 0.2f);
            rgb = mixed(rgb, SOOT, (pot.sticking() - CookingSettings.WARNING) / (1 - CookingSettings.WARNING) * 1.4f);
        }
        steam(pose, buffers, top, 0.9f + 0.7f * strong, 4 + Math.round(4 * strong), rgb, isBurnt ? 1 : strong, time, seed);
        float since = now + partialTick - pot.stirred();
        if (pot.stirred() > 0 && since < CookingSettings.STIR) {
            float left = Mth.sin(Mth.PI * since / CookingSettings.STIR);
            Aura.drawFixed(Effect.SWIRL, pose, buffers, new Vector3f(0.5f, top + 0.03f, 0.5f), new Vector3f(0.36f, 0, 0), new Vector3f(0, 0, 0.36f), mixed(dish, 0xFFFFFF, 0.4f), left, seed);
        }
        if (pot.doneness() == Doneness.PERFECT && pot.bowls() == 0) {
            ready(top, dish, time, pose, buffers, seed);
        }
    }

    /** What is under the pot. @param woken ticks since someone last fed or fanned it */
    private static void fire(CookingPotEntity pot, float woken, float strong, PoseStack pose, MultiBufferSource buffers, int seed) {
        if (!pot.isHot()) {
            return;
        }
        Aura.draw(Effect.GLOW, pose, buffers, 0.5f, -0.2f, 0.5f, 0.8f + 0.7f * strong, 0, EMBER, 0.12f + 0.4f * strong, seed);
        if (strong > 0.2f) {
            Aura.draw(Effect.SPARKS, pose, buffers, 0.5f, 0.2f, 0.5f, 0.7f + 0.35f * strong, 0, GOLD, strong, seed + 1);
        }
        if (pot.woken() > 0 && woken >= 0 && woken < GUST) {
            float part = woken / GUST;
            float wide = 0.4f + 1.2f * (1 - (1 - part) * (1 - part));
            Aura.drawFixed(Effect.WAVE, pose, buffers, new Vector3f(0.5f, 0.04f, 0.5f), new Vector3f(wide, 0, 0), new Vector3f(0, 0, wide), EMBER, 1 - part, seed + 2);
            Aura.draw(Effect.SPARKS, pose, buffers, 0.5f, 0.45f, 0.5f, 1.3f, 0, EMBER, 1 - part, seed + 3);
            Aura.draw(Effect.GLOW, pose, buffers, 0.5f, 0, 0.5f, 1.5f, 0, EMBER, 0.6f * (1 - part), seed + 4);
        }
    }

    /** Just right: it shines, and threads of gold turn over it. */
    private static void ready(float top, int dish, float time, PoseStack pose, MultiBufferSource buffers, int seed) {
        float beats = 0.8f + 0.2f * Mth.sin(time * 0.2f);
        Aura.draw(Effect.RAYS, pose, buffers, 0.5f, top + 0.12f, 0.5f, 0.95f, 0, PALE_GOLD, 0.65f * beats, seed);
        Aura.draw(Effect.GLOW, pose, buffers, 0.5f, top + 0.1f, 0.5f, 0.7f, 0, GOLD, 0.5f * beats, seed + 1);
        Aura.draw(Effect.SPARKS, pose, buffers, 0.5f, top + 0.55f, 0.5f, 0.75f, 0, GOLD, 0.9f, seed + 2);
        for (int k = 0; k < 3; k++) {
            float head = Mth.frac(time * 0.02f + k / 3f) * 1.5f;
            List<Vector3f> path = new ArrayList<>(POINTS + 1);
            for (int i = 0; i <= POINTS; i++) {
                float up = Mth.clamp(head - 0.5f * (1 - (float) i / POINTS), 0, 1);
                float angle = Mth.TWO_PI * (k / 3f + 1.3f * up);
                float far = 0.36f * (1 - 0.6f * up);
                path.add(new Vector3f(0.5f + Mth.cos(angle) * far, top + 1.3f * up, 0.5f + Mth.sin(angle) * far));
            }
            Aura.ribbon(Effect.RIBBON, pose, buffers, path, along -> 0.05f * Mth.sin(Mth.PI * (0.06f + 0.88f * along)), k == 0 ? dish : GOLD, along -> along, seed + k);
        }
    }

    /** Over the tureen of a feast. */
    static void feast(BlockPos pos, float top, int dish, boolean isHeavenly, float time, PoseStack pose, MultiBufferSource buffers) {
        int seed = seed(pos);
        steam(pose, buffers, top, 0.7f, 4, mixed(isHeavenly ? PALE_GOLD : WHITE_STEAM, dish, 0.35f), 0.2f, time, seed);
        if (isHeavenly) {
            Aura.draw(Effect.RAYS, pose, buffers, 0.5f, top + 0.1f, 0.5f, 0.75f, 0, PALE_GOLD, 0.45f, seed);
            Aura.draw(Effect.SPARKS, pose, buffers, 0.5f, top + 0.4f, 0.5f, 0.7f, 0, GOLD, 0.7f, seed + 1);
        }
    }
}
