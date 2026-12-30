package net.ctd.ctdmod.client.skill;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/** A pale film at the edge of the screen while a cicada waits for a blow. Only its own player sees it: no opponent may know. If no blow comes, it falls to specks. */
@EventBusSubscriber(modid = CTDMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MoultFilm {
    private static final int PALE = 0xE9DFC8;
    private static final int AROUND = 96;
    /** Ticks it takes to come, to go once a blow came, and its specks to fall. */
    private static final float COMES = 1.5f;
    private static final float GOES = 3;
    private static final float FALLS = 11;
    private static final int SPECKS = 60;
    /** How square its shape is: 2 would be an ellipse. */
    private static final float SQUARE = 3.6f;
    /** Where the two lines are, as shares of half the screen, and how thick, in pixels of the interface. */
    private static final float[][] LINES = {{0.90f, 0.86f, 1.1f, 0.85f}, {0.935f, 0.92f, 0.7f, 0.5f}};
    private static final float GOLDEN = 0.618f;

    private enum State {
        NONE, WAITS, GOES, FALLS
    }

    private static State state = State.NONE;
    private static long since;
    private static int lasts;

    private MoultFilm() {
    }

    @SubscribeEvent
    static void onLayers(RegisterGuiLayersEvent event) {
        event.registerBelowAll(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "moult_film"), MoultFilm::draw);
    }

    /** They wait for a blow, for this many ticks. */
    public static void wrap(int ticks) {
        lasts = ticks;
        become(State.WAITS);
    }

    /** @param struck whether a blow came */
    static void ends(boolean struck) {
        become(struck ? State.GOES : State.FALLS);
    }

    private static void become(State next) {
        state = next;
        since = Minecraft.getInstance().level == null ? 0 : Minecraft.getInstance().level.getGameTime();
    }

    private static void draw(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (state == State.NONE || minecraft.level == null) {
            return;
        }
        float now = minecraft.level.getGameTime() - since + delta.getGameTimeDeltaPartialTick(false);
        float ends = switch (state) {
            case WAITS -> lasts + GOES;
            case GOES -> GOES;
            default -> FALLS;
        };
        if (now < 0 || now > ends) {
            state = State.NONE;
            return;
        }
        VertexConsumer out = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f pose = graphics.pose().last().pose();
        float wide = graphics.guiWidth() / 2f;
        float high = graphics.guiHeight() / 2f;
        if (state == State.FALLS) {
            specks(out, pose, wide, high, now / FALLS);
        } else {
            float shown = state == State.WAITS ? Math.min(1, now / COMES) * Mth.clamp((ends - now) / GOES, 0, 1) : 1 - now / GOES;
            film(out, pose, wide, high, now, shown);
        }
        graphics.flush();
    }

    private static void film(VertexConsumer out, Matrix4f pose, float wide, float high, float now, float shown) {
        for (float[] line : LINES) {
            float wave = line[2];
            for (int i = 0; i < AROUND; i++) {
                float[] a = edge(i, line, now);
                float[] b = edge(i + 1, line, now);
                band(out, pose, wide, high, a, b, wave, line[3] * shown);
            }
        }
        // what is out of it is veiled
        for (int i = 0; i < AROUND; i++) {
            float[] a = edge(i, LINES[0], now);
            float[] b = edge(i + 1, LINES[0], now);
            int none = Veil.paint(PALE, 0);
            int veil = Veil.paint(PALE, 0.34f * shown);
            quad(out, pose, wide + wide * a[0], high + high * a[1], none, wide + wide * b[0], high + high * b[1], none,
                    wide + 1.55f * wide * b[0], high + 1.55f * high * b[1], veil, wide + 1.55f * wide * a[0], high + 1.55f * high * a[1], veil);
        }
    }

    /** From the middle of the screen, as shares of its halves. It trembles a little. */
    private static float[] edge(int i, float[] line, float now) {
        float turn = Mth.TWO_PI * (i % AROUND) / AROUND;
        float cos = Mth.cos(turn);
        float sin = Mth.sin(turn);
        float far = (float) Math.pow(Math.pow(Math.abs(cos), SQUARE) + Math.pow(Math.abs(sin), SQUARE), -1 / SQUARE) * (1 + 0.012f * Mth.sin(3 * turn + 0.4f * now) + 0.008f * Mth.sin(5 * turn - 0.3f * now));
        return new float[] {cos * far * line[0], sin * far * line[1]};
    }

    private static void band(VertexConsumer out, Matrix4f pose, float wide, float high, float[] a, float[] b, float half, float strength) {
        float ax = wide + wide * a[0];
        float ay = high + high * a[1];
        float bx = wide + wide * b[0];
        float by = high + high * b[1];
        float length = Math.max(0.01f, Mth.sqrt((bx - ax) * (bx - ax) + (by - ay) * (by - ay)));
        float nx = -(by - ay) / length * half;
        float ny = (bx - ax) / length * half;
        int edge = Veil.paint(PALE, 0);
        int middle = Veil.paint(PALE, strength);
        quad(out, pose, ax - 2 * nx, ay - 2 * ny, edge, bx - 2 * nx, by - 2 * ny, edge, bx, by, middle, ax, ay, middle);
        quad(out, pose, ax, ay, middle, bx, by, middle, bx + 2 * nx, by + 2 * ny, edge, ax + 2 * nx, ay + 2 * ny, edge);
    }

    /** Each one comes off the edge, and falls. */
    private static void specks(VertexConsumer out, Matrix4f pose, float wide, float high, float gone) {
        for (int i = 0; i < SPECKS; i++) {
            float[] at = edge(Math.round(Mth.frac(i * GOLDEN) * AROUND), LINES[i % 2], 0);
            float x = wide + wide * at[0] * (1 + 0.05f * Mth.sin(i));
            float y = high + high * (at[1] + (0.3f + 0.5f * Mth.frac(i * 0.37f)) * gone * gone);
            float size = 1 + 1.4f * Mth.frac(i * 0.73f);
            float turn = i + 3 * gone;
            float ux = size * Mth.cos(turn);
            float uy = size * Mth.sin(turn);
            int paint = Veil.paint(PALE, 0.95f * (1 - gone * gone));
            quad(out, pose, x - ux, y - uy, paint, x + uy * 0.5f, y - ux * 0.5f, paint, x + ux, y + uy, paint, x - uy * 0.5f, y + ux * 0.5f, paint);
        }
    }

    /** Seen whichever way it turns. */
    private static void quad(VertexConsumer out, Matrix4f pose, float ax, float ay, int a, float bx, float by, int b, float cx, float cy, int c, float dx, float dy, int d) {
        boolean turned = (bx - ax) * (cy - ay) - (by - ay) * (cx - ax) > 0;
        out.addVertex(pose, ax, ay, 0).setColor(a);
        out.addVertex(pose, turned ? dx : bx, turned ? dy : by, 0).setColor(turned ? d : b);
        out.addVertex(pose, cx, cy, 0).setColor(c);
        out.addVertex(pose, turned ? bx : dx, turned ? by : dy, 0).setColor(turned ? b : d);
    }
}
