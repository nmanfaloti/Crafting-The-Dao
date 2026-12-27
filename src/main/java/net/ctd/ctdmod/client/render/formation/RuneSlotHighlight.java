package net.ctd.ctdmod.client.render.formation;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.formation.FormationCenter;
import net.ctd.ctdmod.formation.FormationFriends;
import net.ctd.ctdmod.formation.FormationRunner;
import net.ctd.ctdmod.formation.FormationShape;
import net.ctd.ctdmod.formation.rune.RuneInsight;
import net.ctd.ctdmod.formation.rune.RuneUse;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/**
 * Lights up the places for the runes that can be added to a formation, when a player asks for it in its screen. Client
 * only, one formation at a time.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class RuneSlotHighlight {
    private static final ResourceLocation LAYER = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "rune_slots");
    /** It goes away when the player is farther than this from the edge of the zone. */
    private static final double MAX_DISTANCE = 64;
    /** How far a place can be to tell what it is. */
    private static final double AIM_DISTANCE = 16;
    /** The sides of the places, in the order of {@link FormationShape#runeSlots()}. */
    private static final List<Direction> SIDES =
            List.of(Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST);

    // How a place looks, in blocks
    private static final float LIFT = 0.02f;
    private static final float BORDER = 0.09f;
    private static final float BEAM_HEIGHT = 6;
    private static final float BEAM_WIDTH = 0.05f;
    private static final float BORDER_ALPHA = 0.95f;
    private static final float FILL_ALPHA = 0.35f;
    private static final float BEAM_ALPHA = 0.7f;
    /** A free place shines more and less in turn. */
    private static final float PULSE_TICKS = 40;
    private static final float PULSE_LOWEST = 0.55f;
    /** From the bottom of the screen, over what the game and the phantom blocks write there. */
    private static final int TEXT_HEIGHT = 96;

    /** What a place is worth now. */
    private enum State {
        FREE(0x7FD4FF),
        WORKING(0x55E07A),
        WASTED(0xFF9A3D),
        BLOCKED(0xFF4040),
        FULL(0x9A9A9A),
        /** The formation is off: what its rune does is not known yet. */
        DRAWN(0xFFFFFF);

        private final int color;

        State(int color) {
            this.color = color;
        }
    }

    /** @param slot its number in {@link FormationShape#runeSlots()} */
    private record Place(BlockPos pos, State state, int slot) {
    }

    /** The centre of the formation shown, or {@code null}. */
    @Nullable
    private static BlockPos target;
    @Nullable
    private static ResourceKey<Level> dimension;
    private static List<Place> places = List.of();
    /** What the place the player looks at is. */
    @Nullable
    private static Place aimed;
    private static Component aimedText = Component.empty();

    private RuneSlotHighlight() {
    }

    public static boolean isShown(BlockPos core) {
        return core.equals(target);
    }

    /** Whether a player may see the places of a formation: they are a friend, and it has a use for runes. */
    public static boolean canShow(FormationRunner formation, Player player) {
        return formation.runeSlotCount() > 0 && FormationFriends.isFriend(formation, player)
                && formation.expectedShape().isPresent();
    }

    /** Shows the places of a formation, or hides them. */
    public static void toggle(Level level, BlockPos core) {
        if (isShown(core)) {
            hide();
        } else {
            target = core.immutable();
            dimension = level.dimension();
        }
    }

    private static void hide() {
        target = null;
        places = List.of();
        aimed = null;
    }

    // WHAT THE PLACES ARE

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        if (target == null) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (minecraft.level == null || player == null || minecraft.level.dimension() != dimension) {
            hide();
            return;
        }
        Optional<FormationRunner> formation = FormationCenter.runnerAt(minecraft.level, target)
                .filter(runner -> canShow(runner, player));
        Optional<FormationShape> zone = formation.flatMap(FormationRunner::expectedShape)
                .filter(shape -> shape.bounds().distanceToSqr(player.position()) <= MAX_DISTANCE * MAX_DISTANCE);
        if (zone.isEmpty()) {
            hide();
            return;
        }
        places = read(formation.get(), zone.get(), minecraft.level);
        aimed = aimedBy(player);
        if (aimed != null) {
            aimedText = text("place", text("side." + SIDES.get(aimed.slot()).getName()),
                    describe(formation.get(), aimed.slot(), aimed.state()));
        }
    }

    private static List<Place> read(FormationRunner formation, FormationShape zone, Level level) {
        List<BlockPos> slots = zone.runeSlots();
        List<Place> read = new ArrayList<>(slots.size());
        for (int slot = 0; slot < slots.size(); slot++) {
            BlockPos pos = slots.get(slot);
            if (level.isLoaded(pos)) {
                read.add(new Place(pos, stateOf(formation, slot, pos, level), slot));
            }
        }
        return read;
    }

    private static State stateOf(FormationRunner formation, int slot, BlockPos pos, Level level) {
        BlockState there = level.getBlockState(pos);
        if (there.is(CTDBlocks.ELEMENTAL_RUNE.get())) {
            if (!formation.isActive() || formation.runes().runeIn(slot).isEmpty()) {
                return State.DRAWN;
            }
            return formation.runes().useOf(slot).status() == RuneUse.Status.ACTIVE ? State.WORKING : State.WASTED;
        }
        if (!there.canBeReplaced() || !there.getFluidState().isEmpty()
                || !CTDBlocks.ELEMENTAL_RUNE.get().defaultBlockState().canSurvive(level, pos)) {
            return State.BLOCKED;
        }
        return formation.isActive() && formation.runes().freeSlots() <= 0 ? State.FULL : State.FREE;
    }

    private static Component describe(FormationRunner formation, int slot, State state) {
        int most = formation.runeSlotCount();
        return switch (state) {
            case FREE -> formation.isActive() ? text("free", most - formation.runes().freeSlots(), most)
                    : text("free.off", most);
            case WASTED -> RuneInsight.problemOf(formation.runes().useOf(slot));
            case FULL -> text("full", most);
            case WORKING -> text("working");
            case BLOCKED -> text("blocked");
            case DRAWN -> text("drawn");
        };
    }

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.ctdmod.formation.rune_places." + key, args);
    }

    /** The nearest place the player looks at. */
    @Nullable
    private static Place aimedBy(Player player) {
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getViewVector(1).scale(AIM_DISTANCE));
        Place found = null;
        double nearest = Double.MAX_VALUE;
        for (Place place : places) {
            Optional<Vec3> hit = new AABB(place.pos()).clip(from, to);
            if (hit.isPresent() && hit.get().distanceToSqr(from) < nearest) {
                nearest = hit.get().distanceToSqr(from);
                found = place;
            }
        }
        return found;
    }

    // DRAWING

    @SubscribeEvent
    static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || places.isEmpty()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Vec3 camera = event.getCamera().getPosition();
        float time = minecraft.level.getGameTime() % (long) PULSE_TICKS
                + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float pulse = Mth.lerp((1 + Mth.sin(time / PULSE_TICKS * Mth.TWO_PI)) / 2, PULSE_LOWEST, 1);
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(RenderType.debugQuads());
        PoseStack poseStack = event.getPoseStack();
        for (Place place : places) {
            poseStack.pushPose();
            poseStack.translate(place.pos().getX() - camera.x, place.pos().getY() + LIFT - camera.y,
                    place.pos().getZ() - camera.z);
            draw(place.state().color, place.state() == State.FREE ? pulse : 1, poseStack.last().pose(), buffer);
            poseStack.popPose();
        }
        buffers.endBatch(RenderType.debugQuads());
    }

    private static void draw(int rgb, float strength, Matrix4f pose, VertexConsumer buffer) {
        int border = withAlpha(rgb, BORDER_ALPHA * strength);
        flat(pose, buffer, 0, 0, 1, BORDER, border);
        flat(pose, buffer, 0, 1 - BORDER, 1, 1, border);
        flat(pose, buffer, 0, BORDER, BORDER, 1 - BORDER, border);
        flat(pose, buffer, 1 - BORDER, BORDER, 1, 1 - BORDER, border);
        flat(pose, buffer, BORDER, BORDER, 1 - BORDER, 1 - BORDER, withAlpha(rgb, FILL_ALPHA * strength));
        int bottom = withAlpha(rgb, BEAM_ALPHA * strength);
        int top = withAlpha(rgb, 0);
        beam(pose, buffer, BEAM_WIDTH, 0, bottom, top);
        beam(pose, buffer, 0, BEAM_WIDTH, bottom, top);
    }

    private static int withAlpha(int rgb, float alpha) {
        return FastColor.ARGB32.color(Math.round(alpha * 255), rgb);
    }

    private static void flat(Matrix4f pose, VertexConsumer buffer, float minX, float minZ, float maxX, float maxZ,
            int color) {
        buffer.addVertex(pose, minX, 0, minZ).setColor(color);
        buffer.addVertex(pose, minX, 0, maxZ).setColor(color);
        buffer.addVertex(pose, maxX, 0, maxZ).setColor(color);
        buffer.addVertex(pose, maxX, 0, minZ).setColor(color);
    }

    /** A thin line over the middle that fades out, to find the place from afar. */
    private static void beam(Matrix4f pose, VertexConsumer buffer, float x, float z, int bottom, int top) {
        buffer.addVertex(pose, 0.5f - x, 0, 0.5f - z).setColor(bottom);
        buffer.addVertex(pose, 0.5f + x, 0, 0.5f + z).setColor(bottom);
        buffer.addVertex(pose, 0.5f + x, BEAM_HEIGHT, 0.5f + z).setColor(top);
        buffer.addVertex(pose, 0.5f - x, BEAM_HEIGHT, 0.5f - z).setColor(top);
    }

    // THE TEXT

    public static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, LAYER, RuneSlotHighlight::renderText);
    }

    private static void renderText(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (aimed != null && !minecraft.options.hideGui) {
            graphics.drawCenteredString(minecraft.font, UiSkin.texte(aimedText), graphics.guiWidth() / 2,
                    graphics.guiHeight() - TEXT_HEIGHT, aimed.state().color);
        }
    }
}
