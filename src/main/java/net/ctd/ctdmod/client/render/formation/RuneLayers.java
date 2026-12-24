package net.ctd.ctdmod.client.render.formation;

import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.blockentity.formation.RuneSetAnimation;
import net.ctd.ctdmod.blockentity.formation.RuneSetAnimation.Part;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.rune.FormationRune;
import net.ctd.ctdmod.formation.rune.RuneSet;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/**
 * What the runes added to a formation draw over its great circle, whatever the circle is: a ring for each rune, the
 * links between them and the emblem of a combination. Pictures come from {@code art/formations/element_textures.py}.
 */
final class RuneLayers {
    private static final RenderType HARMONY = CirclePainter.glow("rune_harmony");
    private static final RenderType CONFLICT = CirclePainter.glow("rune_conflict");
    /** Pictures of the rings and emblems, also those of other mods. */
    private static final Map<ResourceLocation, RenderType> PICTURES = new HashMap<>();

    private static final int WHITE = 0xFFFFFF;

    // Rings. Their distances are shares of the radius of the formation
    private static final float FIRST_RING = 0.62f;
    private static final float RING_STEP = 0.13f;
    /** Where the line of the ring is in its picture, as a share of its radius. */
    private static final float RING_LINE = 2.3f / 2.8f;

    // Rings of the rare runes. They float over the centre, each at its own height
    private static final float FLOATING_RADIUS = 1.1f;
    /** Added for each block of the radius of the formation. */
    private static final float FLOATING_GROWTH = 0.12f;
    private static final float FLOATING_HEIGHT = 2.1f;
    private static final float FLOATING_STEP = 0.45f;
    private static final float SWAY = 0.08f;
    private static final int SWAY_TICKS = 90;
    /** No ring floats higher. */
    static final float TOP = 4.5f;

    private static final float EMBLEM_RADIUS = 1.9f;
    private static final int EMBLEM_TURN = -1200;

    // Links
    private static final int LINK_SEGMENTS = 16;
    private static final float LINK_WIDTH = 0.9f;
    /** The links stop at this distance from the middle of a rune. */
    private static final float RUNE_GAP = 0.7f;
    /** Bend of the link of two runes face to face, around the centre, as a share of the radius. */
    private static final float BEND = 1.1f;
    private static final float FLOW_LENGTH = 2;
    private static final int FLOW_TICKS = 40;
    private static final float CRACK_LENGTH = 4;
    /** Ticks between two shakes of a conflict. */
    private static final int SHAKE_TICKS = 2;
    private static final float SHAKE = 0.12f;

    private final CirclePainter painter;
    private final RuneSetAnimation animation;
    private final int radius;
    private final Registry<FormationRune> runes;

    RuneLayers(CirclePainter painter, RuneSetAnimation animation, int radius, Level level) {
        this.painter = painter;
        this.animation = animation;
        this.radius = radius;
        this.runes = level.registryAccess().registryOrThrow(CTDRegistries.FORMATION_RUNE);
    }

    void draw() {
        drawRings();
        animation.harmonies().forEach((pair, part) -> drawLink(pair, part, false));
        animation.conflicts().forEach((pair, part) -> drawLink(pair, part, true));
        animation.combinations().forEach((key, part) -> painter.picture(picture(key.location(), "emblem_"),
                EMBLEM_RADIUS, EMBLEM_TURN, part.shown(painter.partialTick())));
    }

    /** The rings of the runes, turning in opposite directions. Each rune has its own place. */
    private void drawRings() {
        animation.runes().forEach((key, part) -> {
            FormationRune rune = runes.get(key);
            if (rune == null) {
                return;
            }
            float turn = rune.motion().turn(painter.time(), painter.partialTick());
            float shown = part.shown(painter.partialTick());
            painter.poseStack().pushPose();
            painter.poseStack().translate(0, rune.rare() ? heightOf(rune) * shown : 0, 0);
            painter.turnedPicture(picture(key.location(), "ring_"), distanceOf(rune) / RING_LINE,
                    rune.order() % 2 == 0 ? turn : -turn, shown);
            painter.poseStack().popPose();
        });
    }

    private float distanceOf(FormationRune rune) {
        return rune.rare() ? FLOATING_RADIUS + radius * FLOATING_GROWTH
                : radius * (FIRST_RING + rune.order() * RING_STEP);
    }

    /** Where a ring floats now. */
    private float heightOf(FormationRune rune) {
        float sway = (painter.time() % SWAY_TICKS + painter.partialTick()) / SWAY_TICKS;
        return FLOATING_HEIGHT + rune.order() * FLOATING_STEP + SWAY * Mth.sin(sway * Mth.TWO_PI + rune.order());
    }

    private static RenderType picture(ResourceLocation id, String prefix) {
        return PICTURES.computeIfAbsent(id.withPrefix(prefix), name -> FormationRenderTypes.glow(
                FormationVertices.formationTexture(name)));
    }

    // LINKS

    /** Turn of a slot, see {@link FormationShape#runeSlots()}: the first one is north. */
    private static float turnOf(int slot) {
        return (float) (slot - 1) / FormationShape.RUNE_SLOTS;
    }

    private void drawLink(RuneSet.Pair pair, Part part, boolean isConflict) {
        float fromX = CirclePainter.x(radius, turnOf(part.slot()));
        float fromZ = CirclePainter.z(radius, turnOf(part.slot()));
        float toX = CirclePainter.x(radius, turnOf(part.otherSlot()));
        float toZ = CirclePainter.z(radius, turnOf(part.otherSlot()));
        boolean faceToFace = Math.abs(part.slot() - part.otherSlot()) == FormationShape.RUNE_SLOTS / 2;
        // Point that bends the link. In the middle of the two ends, the link is straight
        float bendX = faceToFace ? -fromZ * BEND : (fromX + toX) / 2;
        float bendZ = faceToFace ? fromX * BEND : (fromZ + toZ) / 2;
        float length = Mth.sqrt((toX - fromX) * (toX - fromX) + (toZ - fromZ) * (toZ - fromZ));
        float gap = Math.min(RUNE_GAP / length, 0.4f);
        float shown = part.shown(painter.partialTick());

        VertexConsumer buffer = painter.buffers().getBuffer(isConflict ? CONFLICT : HARMONY);
        int fromColor = isConflict ? WHITE : colorOf(pair.from());
        int toColor = isConflict ? WHITE : colorOf(pair.to());
        float flow = (painter.time() % FLOW_TICKS + painter.partialTick()) / FLOW_TICKS;
        for (int i = 0; i < LINK_SEGMENTS; i++) {
            for (int corner = 0; corner < 4; corner++) {
                float share = (float) (corner < 2 ? i : i + 1) / LINK_SEGMENTS;
                float side = corner == 0 || corner == 3 ? 1 : -1;
                float t = Mth.lerp(share * shown, gap, 1 - gap);
                float wayX = 2 * (1 - t) * (bendX - fromX) + 2 * t * (toX - bendX);
                float wayZ = 2 * (1 - t) * (bendZ - fromZ) + 2 * t * (toZ - bendZ);
                float width = LINK_WIDTH / 2 / Mth.sqrt(wayX * wayX + wayZ * wayZ);
                float across = side + (isConflict ? shake(corner < 2 ? i : i + 1) : 0) / LINK_WIDTH;
                float x = curve(fromX, bendX, toX, t) + wayZ * width * across;
                float z = curve(fromZ, bendZ, toZ, t) - wayX * width * across;
                float u = t * length / (isConflict ? CRACK_LENGTH : FLOW_LENGTH) - (isConflict ? 0 : flow);
                painter.point(buffer, x, 0, z, u, side > 0 ? 0 : 1, FastColor.ARGB32.lerp(share, fromColor, toColor),
                        shown);
            }
        }
    }

    private static float curve(float from, float bend, float to, float t) {
        return (1 - t) * (1 - t) * from + 2 * t * (1 - t) * bend + t * t * to;
    }

    /** The same for the two sides of the line, and for its neighbours. */
    private float shake(int point) {
        long seed = (painter.time() / SHAKE_TICKS * 31 + point) % 1000;
        return Mth.sin(seed * 12.9898f) * SHAKE * 2;
    }

    // COLOURS

    private int colorOf(ResourceKey<FormationRune> key) {
        FormationRune rune = runes.get(key);
        return rune == null ? WHITE : rune.color().getValue();
    }

    /** The mean colour of the runes shown, or white without any. The alpha is the share of the strongest one. */
    int mixedColor() {
        float red = 0;
        float green = 0;
        float blue = 0;
        float total = 0;
        float strongest = 0;
        for (Map.Entry<ResourceKey<FormationRune>, Part> entry : animation.runes().entrySet()) {
            float shown = entry.getValue().shown(painter.partialTick());
            int color = colorOf(entry.getKey());
            red += FastColor.ARGB32.red(color) * shown;
            green += FastColor.ARGB32.green(color) * shown;
            blue += FastColor.ARGB32.blue(color) * shown;
            total += shown;
            strongest = Math.max(strongest, shown);
        }
        return total == 0 ? WHITE : FastColor.ARGB32.color((int) (strongest * 255), (int) (red / total),
                (int) (green / total), (int) (blue / total));
    }
}
