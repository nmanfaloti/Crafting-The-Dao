package net.ctd.ctdmod.client.render.formation.phantom;

import java.util.Map;
import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.phantom.PhantomBlocks;
import net.ctd.ctdmod.formation.phantom.PhantomWalls;
import net.ctd.ctdmod.mixin.BlockItemAccessor;
import net.ctd.ctdmod.network.PhantomBlockPayload;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.network.PacketDistributor;

/** What the clicks of the player do to phantom blocks: the owner places them, for the others nothing happens. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class PhantomPlacer {
    private static final ResourceLocation LAYER =
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "phantom_blocks");
    /** Ticks between two blocks removed while the button stays down. */
    private static final int REMOVE_INTERVAL = 5;
    /** From the bottom of the screen, over what the game writes there. */
    private static final int TEXT_HEIGHT = 84;
    private static final int TEXT_COLOR = 0xFFFFFF;

    /** The phantom block the player aims at while they place some. */
    private record Aim(PhantomCell cell, BlockHitResult hit) {
    }

    @Nullable
    private static Aim aim;
    private static long nextRemoval;
    /** How many blocks there are, written on the screen while the player places some. */
    @Nullable
    private static Component count;

    private PhantomPlacer() {
    }

    // AIMING

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Optional<Map.Entry<ActiveFormation, PhantomWorld.Wall>> placed = PhantomWorld.placedByPlayer();
        if (minecraft.player == null || placed.isEmpty()) {
            aim = null;
            count = null;
            return;
        }
        aim = aimAt(placed.get().getValue(), minecraft);
        count = countOf(placed.get().getKey());
    }

    /** The first of its blocks on the way, if nothing real is before it. */
    @Nullable
    private static Aim aimAt(PhantomWorld.Wall wall, Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        Vec3 from = player.getEyePosition();
        Vec3 to = from.add(player.getViewVector(1).scale(player.blockInteractionRange()));
        double nearest = minecraft.hitResult == null || minecraft.hitResult.getType() == HitResult.Type.MISS
                ? Double.MAX_VALUE : minecraft.hitResult.getLocation().distanceToSqr(from);
        return BlockGetter.traverseBlocks(from, to, wall, (all, pos) -> {
            PhantomCell cell = all.cellAt(pos);
            BlockHitResult hit = cell == null ? null
                    : cell.state.getShape(player.level(), cell.pos).clip(from, to, cell.pos);
            return hit == null || hit.getLocation().distanceToSqr(from) >= nearest ? null : new Aim(cell, hit);
        }, all -> null);
    }

    static Optional<PhantomCell> target() {
        return Optional.ofNullable(aim).map(Aim::cell);
    }

    /** The outline of the real block behind would mislead them. */
    @SubscribeEvent
    public static void onHighlight(RenderHighlightEvent.Block event) {
        if (aim != null) {
            event.setCanceled(true);
        }
    }

    // CLICKING

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (PhantomWorld.walls().isEmpty() || minecraft.player == null || event.isPickBlock()) {
            return;
        }
        Optional<Map.Entry<ActiveFormation, PhantomWorld.Wall>> placed = PhantomWorld.placedByPlayer();
        if (placed.isPresent()) {
            clickWhilePlacing(event, placed.get().getKey(), minecraft);
        } else if (minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && PhantomWorld.isPhantom(hit.getBlockPos())) {
            clickOnPhantom(event, minecraft);
        }
    }

    /** It looks hit, but never breaks. The item in hand is used as if it aimed at nothing. */
    private static void clickOnPhantom(InputEvent.InteractionKeyMappingTriggered event, Minecraft minecraft) {
        event.setCanceled(true);
        if (event.isUseItem()) {
            event.setSwingHand(false);
            for (InteractionHand hand : InteractionHand.values()) {
                if (!minecraft.player.getItemInHand(hand).isEmpty()
                        && minecraft.gameMode.useItem(minecraft.player, hand).consumesAction()) {
                    return;
                }
            }
        }
    }

    private static void clickWhilePlacing(InputEvent.InteractionKeyMappingTriggered event,
            ActiveFormation formation, Minecraft minecraft) {
        if (event.isAttack()) {
            remove(event, formation, minecraft);
        } else if (event.isUseItem()
                && minecraft.player.getItemInHand(event.getHand()).getItem() instanceof BlockItem) {
            place(event, formation, minecraft);
        }
    }

    /** Real blocks cannot be broken meanwhile, so that no mistake costs any. */
    private static void remove(InputEvent.InteractionKeyMappingTriggered event, ActiveFormation formation,
            Minecraft minecraft) {
        long time = minecraft.level.getGameTime();
        if (aim != null && time >= nextRemoval) {
            nextRemoval = time + REMOVE_INTERVAL;
            send(formation, aim.cell().pos, Blocks.AIR.defaultBlockState());
        }
        if (aim != null || minecraft.hitResult != null && minecraft.hitResult.getType() == HitResult.Type.BLOCK) {
            event.setCanceled(true);
            event.setSwingHand(aim != null);
        }
    }

    private static void place(InputEvent.InteractionKeyMappingTriggered event, ActiveFormation formation,
            Minecraft minecraft) {
        BlockHitResult hit = aim != null ? aim.hit()
                : minecraft.hitResult instanceof BlockHitResult real && real.getType() == HitResult.Type.BLOCK
                        ? real : null;
        if (hit == null) {
            return;
        }
        ItemStack stack = minecraft.player.getItemInHand(event.getHand());
        PhantomWorld.withBlocksAround(hit.getBlockPos(), () -> {
            BlockPlaceContext context = new BlockPlaceContext(minecraft.player, event.getHand(), stack, hit);
            BlockPos pos = context.getClickedPos();
            boolean inZone = formation.shape().contains(pos.getCenter());
            if (inZone || aim != null) {
                event.setCanceled(true);
                BlockState state = inZone && context.canPlace()
                        ? ((BlockItemAccessor) stack.getItem()).ctdmod$placementState(context) : null;
                event.setSwingHand(state != null);
                if (state != null) {
                    send(formation, pos, state);
                }
            }
            return null;
        });
    }

    private static void send(ActiveFormation formation, BlockPos pos, BlockState state) {
        PacketDistributor.sendToServer(new PhantomBlockPayload(formation.shape().core(), pos, state));
    }

    // HOW MANY THERE ARE

    public static void registerLayer(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, LAYER, PhantomPlacer::renderCount);
    }

    private static void renderCount(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        if (count != null && !minecraft.options.hideGui) {
            graphics.drawCenteredString(minecraft.font, UiSkin.texte(count), graphics.guiWidth() / 2,
                    graphics.guiHeight() - TEXT_HEIGHT, TEXT_COLOR);
        }
    }

    private static Component countOf(ActiveFormation formation) {
        return Component.translatable("gui.ctdmod.formation.phantom.count",
                PhantomBlocks.of(formation).blocks().size(),
                PhantomWalls.effectOf(formation).map(effect -> effect.mostOf(formation)).orElse(0));
    }
}
