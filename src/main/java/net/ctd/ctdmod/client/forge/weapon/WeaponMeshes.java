package net.ctd.ctdmod.client.forge.weapon;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.Util;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** The models of the weapons, built aside from the game, then kept on the graphics card while someone holds them. */
final class WeaponMeshes {
    private static final long FORGET_MILLIS = 60_000;
    /** Higher than any model. */
    static final float WHOLE = 100;
    private static final ResourceLocation NOISE = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/vfx/tribulation/bruit.png");
    /** What is drawn on the {@link DemonSword}. */
    private static final ResourceLocation INK = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/vfx/forge/demon_sword_ink.png");
    /** One thread, so that drawing never waits for sculpting. */
    static final ExecutorService WORKSHOP = Executors.newSingleThreadExecutor(task -> {
        Thread thread = new Thread(task, "ctdmod-forge-weapons");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY + 1);
        return thread;
    });

    static ShaderInstance shader;
    /** By the code of the weapon. */
    private static final Map<Integer, Entry> MODELS = new HashMap<>();

    private WeaponMeshes() {
    }

    private static final class Entry {
        private CompletableFuture<Modele.Maille> building;
        private VertexBuffer buffer;
        private float low;
        private float high;
        private long lastUse;
    }

    /** Nothing of the next weapon is seen higher than this: the rest is in its scabbard. */
    static float hidden = WHOLE;

    /** Where a blade begins, over its guard: the handle is never made longer. */
    static final float FOOT = 0.06f;
    /** How many times longer than its model the blade of the next weapon is, and what follows it: its scabbard, its fire. */
    static float longer = 1;

    /** Draws a weapon standing on its handle, blade towards +y. The first time, it takes a few frames to appear. */
    static void drawWeapon(int code, Matrix4f pose, float light) {
        drawWeapon(code, pose, light, WHOLE);
    }

    static void drawWeapon(int code, Matrix4f pose, float light, float born) {
        VertexBuffer buffer = ready(code);
        if (buffer != null) {
            draw(buffer, pose, code, light, 0, 0, born);
        }
    }

    /** Has a weapon sculpted before it is needed, and keeps it. */
    static void prepare(int code) {
        ready(code);
    }

    /** Whether a weapon can be drawn at once. If it was never asked for, this does not have it sculpted; if it is being sculpted, it is taken as soon as it is done. */
    static boolean isReady(int code) {
        Entry entry = MODELS.get(code);
        return entry != null && (entry.buffer != null || entry.building.isDone());
    }

    private static VertexBuffer ready(int code) {
        return ready(code, () -> WeaponLook.of(code).model().get());
    }

    /** The model on the graphics card, or null while it is being sculpted. @param code or any other number for something that is no weapon */
    static VertexBuffer ready(int code, Supplier<Relique> model) {
        Entry entry = MODELS.computeIfAbsent(code, any -> {
            Entry made = new Entry();
            made.building = CompletableFuture.supplyAsync(() -> model.get().maille(), WORKSHOP);
            return made;
        });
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

    /** Gives back the memory of the weapons nobody has seen for a while. */
    static void forget() {
        MODELS.values().removeIf(entry -> {
            boolean forgotten = entry.buffer != null && Util.getMillis() - entry.lastUse > FORGET_MILLIS;
            if (forgotten) {
                entry.buffer.close();
            }
            return forgotten;
        });
    }

    /**
     * Draws a weapon at the forge, stood on its handle, one block high and its middle at the origin of the pose.
     *
     * @param heat  0 cold to 1 white-hot
     * @param grown how much of it exists yet, from the handle up, 0 to 1
     */
    static void drawForged(int code, Matrix4f pose, float light, float heat, float grown) {
        VertexBuffer buffer = ready(code);
        if (buffer == null || grown <= 0) {
            return;
        }
        Entry entry = MODELS.get(code);
        float size = 1 / (entry.high - entry.low);
        Matrix4f fitted = new Matrix4f(pose).scale(size).translate(0, -(entry.low + entry.high) / 2, 0);
        draw(buffer, fitted, code, light, 0, heat, grown >= 1 ? WHOLE : Mth.lerp(grown, entry.low, entry.high));
    }

    /** Nothing is drawn nearer to the eye than {@code clear}, nor higher in the model than {@code born}. */
    static void draw(VertexBuffer buffer, Matrix4f pose, int code, float light, float clear, float heat, float born) {
        if (shader == null) {
            return;
        }
        int tint = WeaponLook.of(code).tint();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableCull();
        shader.safeGetUniform("Modele").set(pose);
        shader.safeGetUniform("Lame").set(FOOT, longer);
        shader.safeGetUniform("Temps").set((Util.getMillis() % 1_000_000) / 1000f);
        shader.safeGetUniform("Proche").set(clear);
        shader.safeGetUniform("Clarte").set(light);
        shader.safeGetUniform("Fonte").set(heat);
        shader.safeGetUniform("Naissance").set(born);
        shader.safeGetUniform("Element").set((tint >> 16 & 255) / 255f, (tint >> 8 & 255) / 255f, (tint & 255) / 255f);
        RenderSystem.setShaderTexture(0, NOISE);
        RenderSystem.setShaderTexture(1, INK);
        buffer.bind();
        buffer.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), shader);
        VertexBuffer.unbind();
        RenderSystem.enableCull();
    }
}
