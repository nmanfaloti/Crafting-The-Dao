package net.ctd.ctdmod.client.forge.weapon;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.minecraft.Util;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import javax.annotation.Nullable;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;

/** The models of the weapons, built aside from the game, then kept on the graphics card while someone holds them. */
final class WeaponMeshes {
    private static final long FORGET_MILLIS = 60_000;
    /** Higher than any model. */
    static final float WHOLE = 100;
    private static final ResourceLocation NOISE = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/vfx/tribulation/bruit.png");
    /** Colour of the energy of each weapon: gems, power. */
    private static final int[][] TINTS = {
        {0xC8D0DC, 0x46E07A, 0x6CC4FF, 0xFFC34A, 0xC9C2FF, 0xFF3A2A}, {0xE0D8C8, 0x46E07A, 0x6CC4FF, 0xFFC34A, 0xC9C2FF, 0x9A4BFF}, {0xFF7A2A, 0xFF8A30, 0x4AA0FF, 0xFFA02E, 0xC9C2FF, 0xFF4A1E},
        {0xD8B07A, 0x46E07A, 0x6CC4FF, 0xFFC34A, 0xC9C2FF, 0xFF3A2A}, {0xD8C49A, 0x46E07A, 0x6CC4FF, 0xFFB43C, 0xC9C2FF, 0x9A4BFF}, {0xD0D4DC, 0x46E07A, 0x6CC4FF, 0xFFC34A, 0xFFB4DC, 0xFF3A2A},
        {0xD04030, 0x5CE070, 0xA068FF, 0xFFC34A, 0xC9C2FF, 0x9A4BFF}, {0xC8D0DC, 0x46E07A, 0x6CC4FF, 0xFFC34A, 0xFFB4DC, 0xFF3A2A}, {0xD03030, 0x46E07A, 0x9080FF, 0xFFA03A, 0xC9C2FF, 0x9A4BFF}};

    /** One thread, so that drawing never waits for sculpting. */
    static final ExecutorService WORKSHOP = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "ctdmod-forge-weapons");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY + 1);
        return thread;
    });

    static ShaderInstance shader;
    /** The string of a bow: at rest, then pulled a little more each time, with its arrow. */
    private static final int PULLS = 8;
    private static final int BOW = WeaponKind.BOW.ordinal();
    /** Giant shapes of the powers. */
    static final int SPIRITS = 54 + 6 * (PULLS + 1);
    private static final int SCULPTURES = SPIRITS + Esprit.COUNT;
    /** The 54 weapons, then the strings of each bow, then the giant shapes, then what comes from Blender. */
    private static final Entry[] MODELS = new Entry[SCULPTURES + Sculpture.values().length];
    /** Points a dragon bends along, from its neck to its tail. */
    static final int KNOTS = 24;
    static ShaderInstance spiritShader;
    static ShaderInstance sculptShader;
    static ShaderInstance serpentShader;

    private static final Matrix4f EVEN = new Matrix4f(1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1);

    private WeaponMeshes() {
    }

    private static final class Entry {
        private CompletableFuture<Modele.Maille> building;
        private VertexBuffer buffer;
        private float low;
        private float high;
        private long lastUse;
    }

    static int tint(int code) {
        return TINTS[code / 6][code % 6];
    }

    /** Everything {@code weapon} draws shows this finish. */
    static void finished(Finish finish, Runnable weapon) {
        if (shader != null && finish != Finish.NONE) {
            finish.apply(shader);
            weapon.run();
            Finish.NONE.apply(shader);
        } else {
            weapon.run();
        }
    }

    /** Draws a weapon standing on its handle, blade towards +y. The first time, it takes a few frames to appear. */
    static void drawWeapon(int code, Matrix4f pose, float light) {
        drawWeapon(code, pose, light, -1);
    }

    /** @param pull how far the string of a bow is pulled, 0 to 1; negative for a bow at rest */
    static void drawWeapon(int code, Matrix4f pose, float light, float pull) {
        drawModel(code, code, pose, light);
        if (code / 6 == BOW) {
            int step = pull < 0 ? 0 : 1 + Math.round(Math.min(1, pull) * (PULLS - 1));
            drawModel(54 + code % 6 * (PULLS + 1) + step, code, pose, light);
        }
    }

    private static Relique sculpt(int model) {
        int string = model - 54;
        return model >= SPIRITS ? new Esprit(model - SPIRITS) : string < 0 ? Panoplie.de(model / 6, model % 6)
                : Panoplie.corde(string / (PULLS + 1), (string % (PULLS + 1) - 1f) / (PULLS - 1));
    }

    private static void drawModel(int model, int code, Matrix4f pose, float light) {
        VertexBuffer buffer = ready(model);
        if (buffer != null) {
            draw(buffer, pose, code, light, 0, 0, WHOLE);
        }
    }

    /** The model on the graphics card, or null while it is being sculpted. */
    private static VertexBuffer ready(int model) {
        Entry entry = MODELS[model];
        if (entry == null) {
            entry = MODELS[model] = new Entry();
            entry.building = CompletableFuture.supplyAsync(() -> model >= SCULPTURES ? Sculpture.values()[model - SCULPTURES].mesh() : sculpt(model).maille(), WORKSHOP);
        }
        entry.lastUse = Util.getMillis();
        if (entry.buffer == null) {
            if (!entry.building.isDone()) {
                return null;
            }
            entry.buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
            Modele.Maille built = entry.building.join();
            entry.low = built.bas();
            entry.high = built.haut();
            built.envoyer(entry.buffer);
        }
        return entry.buffer;
    }

    /** Draws a model as a shape of light. Ask for it before it has to be seen, with no strength: it takes a moment to sculpt. */
    static void spirit(int model, Matrix4f pose, int rgb, float strength) {
        VertexBuffer buffer = ready(model);
        if (buffer == null || spiritShader == null || strength < 0.004f) {
            return;
        }
        ShaderInstance shader = spiritShader;
        shader.safeGetUniform("Modele").set(pose);
        shader.safeGetUniform("Temps").set((Util.getMillis() % 1_000_000) / 1000f);
        shader.safeGetUniform("Force").set(Math.min(1, strength));
        shader.safeGetUniform("Element").set((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
        RenderSystem.setShaderTexture(0, NOISE);
        RenderSystem.enableDepthTest();
        RenderSystem.disableCull();
        buffer.bind();
        // its nearest side first, without colour: only that one is lit
        RenderSystem.depthMask(true);
        RenderSystem.colorMask(false, false, false, false);
        buffer.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), shader);
        RenderSystem.colorMask(true, true, true, true);
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        buffer.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), shader);
        VertexBuffer.unbind();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
    }

    /**
     * Draws something sculpted. Ask for it before it has to be seen, with nothing shown: it takes a moment to load.
     *
     * @param second colour of its mane and eyes, @param shown 0 burnt away to 1 whole, @param heat of a rock, 0 to 1
     */
    static void sculpture(Sculpture model, Matrix4f pose, int rgb, int second, float shown, float heat) {
        VertexBuffer buffer = ready(SCULPTURES + model.ordinal());
        if (buffer != null && sculptShader != null && shown > 0.01f) {
            solid(sculptShader, buffer, pose, rgb, second, shown, heat);
        }
    }

    /** The body of a dragon through {@link #KNOTS} places, its neck first; {@code backs} is where its back looks at each of them. */
    static void serpent(Matrix4f pose, Vector3f[] places, Vector3f[] backs, float thickness, int rgb, int second, float shown) {
        VertexBuffer buffer = ready(SCULPTURES + Sculpture.DRAGON_BODY.ordinal());
        if (buffer == null || serpentShader == null || shown <= 0.01f) {
            return;
        }
        for (int m = 0; m < KNOTS / 4; m++) {
            Matrix4f body = new Matrix4f();
            Matrix4f back = new Matrix4f();
            for (int k = 0; k < 4; k++) {
                body.setColumn(k, new Vector4f(places[4 * m + k], 1));
                back.setColumn(k, new Vector4f(backs[4 * m + k], 0));
            }
            serpentShader.safeGetUniform("Corps" + m).set(body);
            serpentShader.safeGetUniform("Dos" + m).set(back);
        }
        serpentShader.safeGetUniform("Epaisseur").set(thickness);
        solid(serpentShader, buffer, pose, rgb, second, shown, 0);
    }

    private static void solid(ShaderInstance shader, VertexBuffer buffer, Matrix4f pose, int rgb, int second, float shown, float heat) {
        shader.safeGetUniform("Modele").set(pose);
        shader.safeGetUniform("Temps").set((Util.getMillis() % 1_000_000) / 1000f);
        shader.safeGetUniform("Force").set(Math.min(1, shown));
        shader.safeGetUniform("Ardeur").set(heat);
        shader.safeGetUniform("Element").set((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f);
        shader.safeGetUniform("Second").set((second >> 16 & 255) / 255f, (second >> 8 & 255) / 255f, (second & 255) / 255f);
        RenderSystem.setShaderTexture(0, NOISE);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        buffer.bind();
        buffer.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), shader);
        VertexBuffer.unbind();
        RenderSystem.enableCull();
    }

    /** Gives back the memory of the weapons nobody has seen for a while. */
    static void forget() {
        for (int i = 0; i < MODELS.length; i++) {
            Entry entry = MODELS[i];
            if (entry != null && entry.buffer != null && Util.getMillis() - entry.lastUse > FORGET_MILLIS) {
                entry.buffer.close();
                MODELS[i] = null;
            }
        }
    }

    /**
     * Draws a weapon at the forge, stood on its handle, one block high and its middle at the origin of the pose.
     *
     * @param heat  0 cold to 1 white-hot
     * @param grown how much of it exists yet, from the handle up, 0 to 1
     */
    static void drawForged(int code, Matrix4f pose, float light, float heat, float grown) {
        drawForged(code, pose, light, heat, grown, null, 0);
    }

    /** @param widths of the piece against its final shape, at nine places from the handle to the tip in the first cells; null once it is right,
     * @param bend how far its middle is from the line of its ends, for a length of 1 */
    static void drawForged(int code, Matrix4f pose, float light, float heat, float grown, @Nullable Matrix4f widths, float bend) {
        VertexBuffer buffer = ready(code);
        if (buffer == null || grown <= 0) {
            return;
        }
        Entry entry = MODELS[code];
        float size = 1 / (entry.high - entry.low);
        Matrix4f fitted = new Matrix4f(pose).scale(size).translate(0, -(entry.low + entry.high) / 2, 0);
        if (shader != null && widths != null) {
            shader.safeGetUniform("Forme").set(widths);
            shader.safeGetUniform("Voile").set(bend);
            shader.safeGetUniform("Bornes").set(entry.low, entry.high);
        }
        draw(buffer, fitted, code, light, 0, heat, grown >= 1 ? WHOLE : Mth.lerp(grown, entry.low, entry.high));
        if (shader != null && widths != null) {
            shader.safeGetUniform("Forme").set(EVEN);
            shader.safeGetUniform("Voile").set(0f);
        }
    }

    /** The mould: the weapon to come, as a shape of light. */
    static void drawMould(int code, Matrix4f pose, int rgb, float strength) {
        if (ready(code) != null) {
            Entry entry = MODELS[code];
            spirit(code, new Matrix4f(pose).scale(1 / (entry.high - entry.low)).translate(0, -(entry.low + entry.high) / 2, 0), rgb, strength);
        }
    }

    /** Nothing is drawn nearer to the eye than {@code clear}, nor higher in the model than {@code born}. */
    static void draw(VertexBuffer buffer, Matrix4f pose, int code, float light, float clear, float heat, float born) {
        if (shader == null) {
            return;
        }
        int tint = tint(code);
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        shader.safeGetUniform("Modele").set(pose);
        shader.safeGetUniform("Temps").set((Util.getMillis() % 1_000_000) / 1000f);
        shader.safeGetUniform("Chaleur").set(code % 6 < 2 ? 0f : 0.6f);
        shader.safeGetUniform("Rang").set((float) (code % 6));
        shader.safeGetUniform("Proche").set(clear);
        shader.safeGetUniform("Clarte").set(light);
        shader.safeGetUniform("Fonte").set(heat);
        shader.safeGetUniform("Naissance").set(born);
        shader.safeGetUniform("Element").set((tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f);
        RenderSystem.setShaderTexture(0, NOISE);
        buffer.bind();
        buffer.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), shader);
        VertexBuffer.unbind();
        RenderSystem.enableCull();
    }
}
