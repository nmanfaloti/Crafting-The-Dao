package net.ctd.ctdmod.client.flame;

import java.util.List;

import org.joml.Vector3f;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameMastery;
import net.ctd.ctdmod.alchemy.flame.FlameSeedItem;
import net.ctd.ctdmod.alchemy.flame.PlayerFlame;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.CTDShaders;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.network.ChooseFlamePayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The inner world of the player: the real one vanishes behind a void of stars over still water, and their flames burn
 * in a circle around them. They look at one and click to use it. The body stays in the real world: a hit brings the
 * player back.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class InnerWorld {
    /** Ticks for the void to swallow the world, or to give it back. */
    private static final int FADE = 14;
    /** From this openness, what belongs to the real world is no longer drawn over the void. */
    private static final float HIDES_WORLD = 0.5f;

    /** The circle of flames, seen from the eyes, in blocks. */
    private static final float DISTANCE = 4.6f;
    private static final float WATER = -1.45f;
    private static final float FOOT = WATER;
    private static final float SIZE = 0.8f;
    /** How much the flame looked at grows. */
    private static final float GROWTH = 0.45f;
    private static final float DIMMED = 0.55f;
    private static final float REFLECTION = 0.3f;
    /** A flame is looked at when it is nearer than this to the middle of the view, in degrees. */
    private static final float AIM = 40;
    /** Where the head tilts while the void opens, to face the middle of the flames, in degrees. */
    private static final float FACING = 9;
    /** How far the sky is drawn; only its direction matters. */
    private static final float SKY = 10;

    private static final int LINE = 11;
    private static final int TEXT_MARGIN = 78;
    private static final int WHITE = 0xFFFFFF;

    private static boolean open;
    private static int openness;
    private static int opennessBefore;
    /** Where the player looked before, to look there again after. */
    private static float yaw;
    private static float pitch;
    /** Place in the circle of the flame that was active then: it burns in front of the player. */
    private static int first;
    private static int focus = -1;
    /** Growth of the flame looked at, 0 to 1. */
    private static float grown;

    private InnerWorld() {
    }

    public static boolean isOpen() {
        return open;
    }

    static void toggle() {
        if (open) {
            close();
        } else {
            enter();
        }
    }

    private static void enter() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || !player.isAlive() || player.isSpectator()) {
            return;
        }
        open = true;
        yaw = player.getYRot();
        pitch = player.getXRot();
        ResourceLocation active = active(player);
        List<Holder.Reference<AlchemyFlame>> flames = flames(player);
        first = 0;
        for (int i = 0; i < flames.size(); i++) {
            if (flames.get(i).key().location().equals(active)) {
                first = i;
            }
        }
        player.playSound(SoundEvents.BEACON_ACTIVATE, 0.5f, 0.7f);
    }

    private static void close() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!open) {
            return;
        }
        open = false;
        if (player != null) {
            float turn = Mth.wrapDegrees(yaw - player.getYRot());       // the short way round
            player.setYRot(player.getYRot() + turn);
            player.setXRot(pitch);
            player.yRotO = player.getYRot();
            player.xRotO = pitch;
            player.playSound(SoundEvents.BEACON_DEACTIVATE, 0.4f, 1.4f);
        }
    }

    // THE CIRCLE

    /** The player's flames that exist, in order. */
    private static List<Holder.Reference<AlchemyFlame>> flames(LocalPlayer player) {
        var registry = player.registryAccess().registryOrThrow(CTDRegistries.ALCHEMY_FLAME);
        return PlayerFlame.all(player).tamed().stream().flatMap(id -> registry.getHolder(id).stream()).toList();
    }

    private static ResourceLocation active(LocalPlayer player) {
        return PlayerFlame.of(player).map(flame -> flame.key().location()).orElse(PlayerFlame.QI.location());
    }

    /** Direction of a flame, as a yaw: the active one is where the player looked when they came. */
    private static float yawOf(int index, int count) {
        return yaw + 360f * (index - first) / count;
    }

    private static int lookedAt(LocalPlayer player, int count) {
        for (int i = 0; i < count; i++) {
            if (Math.abs(Mth.wrapDegrees(player.getYRot() - yawOf(i, count))) < Math.min(AIM, 180f / count)) {
                return i;
            }
        }
        return -1;
    }

    private static void choose(LocalPlayer player) {
        List<Holder.Reference<AlchemyFlame>> flames = flames(player);
        int chosen = lookedAt(player, flames.size());
        if (chosen >= 0) {
            PacketDistributor.sendToServer(new ChooseFlamePayload(flames.get(chosen).key().location()));
            player.playSound(SoundEvents.FIRECHARGE_USE, 0.6f, 1.2f);
            close();
        }
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        opennessBefore = openness;
        openness = Mth.clamp(openness + (open ? 1 : -1), 0, FADE);
        if (player == null || !open) {
            return;
        }
        if (player.hurtTime > 0 || !player.isAlive()) {
            close();
            return;
        }
        if (openness < FADE) {
            player.setXRot(Mth.lerp((float) openness / FADE, pitch, FACING));
        }
        int now = lookedAt(player, flames(player).size());
        if (now != focus) {
            focus = now;
            grown = 0;
        }
        grown = Math.min(1, grown + 0.15f);
    }

    private static float openness(float partialTick) {
        return Mth.lerp(partialTick, opennessBefore, openness) / FADE;
    }

    // WHAT THE BODY MUST NOT DO MEANWHILE

    @SubscribeEvent
    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        if (open) {
            event.setCanceled(true);
            event.setSwingHand(false);
            if (event.isAttack() && Minecraft.getInstance().player != null) {
                choose(Minecraft.getInstance().player);
            }
        }
    }

    @SubscribeEvent
    static void onMove(MovementInputUpdateEvent event) {
        if (open) {
            var input = event.getInput();
            input.forwardImpulse = 0;
            input.leftImpulse = 0;
            input.up = input.down = input.left = input.right = false;
            input.jumping = false;
            input.shiftKeyDown = false;
        }
    }

    /** Escape leaves the inner world instead of opening the menu; any other screen puts an end to it. */
    @SubscribeEvent
    static void onScreen(ScreenEvent.Opening event) {
        if (open) {
            if (event.getNewScreen() instanceof PauseScreen) {
                event.setCanceled(true);
            }
            close();
        }
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        open = false;
        openness = opennessBefore = 0;
    }

    // DRAWING

    @SubscribeEvent
    static void onHand(RenderHandEvent event) {
        if (openness(event.getPartialTick()) > HIDES_WORLD) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onHud(RenderGuiLayerEvent.Pre event) {
        if (openness(event.getPartialTick().getGameTimeDeltaPartialTick(false)) > HIDES_WORLD && !event.getName().equals(VanillaGuiLayers.CHAT)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    static void onRender(RenderLevelStageEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        float shown = openness(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || shown <= 0 || player == null) {
            return;
        }
        var modelView = RenderSystem.getModelViewStack();
        modelView.pushMatrix();
        modelView.set(event.getModelViewMatrix());
        RenderSystem.applyModelViewMatrix();
        drawVoid(shown);
        RenderSystem.clear(256, Minecraft.ON_OSX);                        // the depth of the world, which would hide the flames
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        drawFlames(player, buffers, Mth.clamp((shown - 0.4f) / 0.6f, 0, 1));
        Aura.flush(buffers);
        modelView.popMatrix();
        RenderSystem.applyModelViewMatrix();
    }

    /** A box around the camera; the shader paints the sky and the water by the direction. */
    private static void drawVoid(float shown) {
        ShaderInstance shader = CTDShaders.innerWorld();
        if (shader == null) {
            return;
        }
        shader.safeGetUniform("Openness").set(shown);
        RenderSystem.setShader(CTDShaders::innerWorld);
        RenderSystem.setShaderTexture(0, Aura.NOISE);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        BufferBuilder box = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION);
        for (int axis = 0; axis < 3; axis++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int corner = 0; corner < 4; corner++) {
                    float a = corner == 1 || corner == 2 ? SKY : -SKY;
                    float b = corner >= 2 ? SKY : -SKY;
                    float c = side * SKY;
                    box.addVertex(axis == 0 ? c : a, axis == 1 ? c : axis == 0 ? a : b, axis == 2 ? c : b);
                }
            }
        }
        BufferUploader.drawWithShader(box.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.disableBlend();
    }

    private static void drawFlames(LocalPlayer player, MultiBufferSource buffers, float shown) {
        List<Holder.Reference<AlchemyFlame>> flames = flames(player);
        ResourceLocation active = active(player);
        PoseStack pose = new PoseStack();
        for (int i = 0; i < flames.size(); i++) {
            AlchemyFlame flame = flames.get(i).value();
            float angle = yawOf(i, flames.size()) * Mth.DEG_TO_RAD;
            Vector3f foot = new Vector3f(-Mth.sin(angle) * DISTANCE, FOOT, Mth.cos(angle) * DISTANCE);
            Vector3f right = new Vector3f(Mth.cos(angle), 0, Mth.sin(angle));
            boolean looked = i == focus;
            float size = SIZE * (looked ? 1 + GROWTH * grown : 1);
            float strength = shown * (looked ? 1 : DIMMED);
            float power = FlameMastery.of(player, flame);
            FlamePainter.burning(flame, mirrored(pose, buffers, foot, right), size, power, strength * REFLECTION, i);
            FlamePainter.burning(flame, FlamePainter.upright(pose, buffers, foot.x, foot.y, foot.z), size, power, strength, i);
            if (flames.get(i).key().location().equals(active)) {              // a ring on the water marks the active one
                Aura.drawFixed(Aura.Effect.WAVE, pose, buffers, new Vector3f(foot.x, WATER, foot.z),
                        new Vector3f(1.1f, 0, 0), new Vector3f(0, 0, 1.1f), flame.color(), shown * 0.8f, i);
            }
        }
    }

    /** The reflection of a flame in the water. */
    private static FlamePainter.Canvas mirrored(PoseStack pose, MultiBufferSource buffers, Vector3f foot, Vector3f right) {
        return (effect, height, size, rgb, strength, seed) -> Aura.drawFixed(effect, pose, buffers,
                new Vector3f(foot.x, 2 * WATER - foot.y - height, foot.z), new Vector3f(right).mul(size), new Vector3f(0, -size, 0),
                rgb, strength, seed);
    }

    // WHAT IS WRITTEN

    @SubscribeEvent
    static void onGui(RenderGuiEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!open || openness < FADE || minecraft.player == null) {
            return;
        }
        GuiGraphics gui = event.getGuiGraphics();
        List<Holder.Reference<AlchemyFlame>> flames = flames(minecraft.player);
        int x = gui.guiWidth() / 2;
        if (focus < 0 || focus >= flames.size()) {
            gui.drawCenteredString(minecraft.font, Component.translatable("inner_world.ctdmod.look").withStyle(ChatFormatting.GRAY),
                    x, gui.guiHeight() - TEXT_MARGIN, WHITE);
            return;
        }
        Holder.Reference<AlchemyFlame> flame = flames.get(focus);
        float power = FlameMastery.of(minecraft.player, flame.value());
        List<Component> lines = new java.util.ArrayList<>();
        lines.add(AlchemyFlame.displayName(flame).copy().withStyle(ChatFormatting.BOLD));
        lines.addAll(FlameSeedItem.describe(flame.value(), power));
        lines.add(Component.translatable("inner_world.ctdmod.power", Math.round(power * 100)).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable(flame.key().location().equals(active(minecraft.player))
                ? "inner_world.ctdmod.active" : "inner_world.ctdmod.choose").withStyle(ChatFormatting.WHITE));
        write(gui, minecraft.font, lines, x, gui.guiHeight() - 8 - lines.size() * LINE);
    }

    private static void write(GuiGraphics gui, Font font, List<Component> lines, int x, int y) {
        for (Component line : lines) {
            gui.drawCenteredString(font, line, x, y, WHITE);
            y += LINE;
        }
    }
}
