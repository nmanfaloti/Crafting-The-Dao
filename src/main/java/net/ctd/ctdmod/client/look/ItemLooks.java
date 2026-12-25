package net.ctd.ctdmod.client.look;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.serialization.JsonOps;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.mesh.Meshes;
import net.ctd.ctdmod.client.vfx.Aura;
import net.ctd.ctdmod.client.vfx.VoidCrystal;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.items.AuraSource;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.items.LookSource;
import net.ctd.ctdmod.items.OpenableItem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** Loads the {@link ItemLook}s and draws the items that have one (their model is {@code builtin/entity}). */
public final class ItemLooks extends SimpleJsonResourceReloadListener {
    private static final String FOLDER = "item_looks";
    /** The aura of the lowest and of the highest grade, compared to the strength of the layer. */
    private static final float WEAKEST = 0.45f;
    private static final float STRONGEST = 1f;
    /** Light in the void of a crystal without aura. */
    private static final float FAINTEST_VOID = 0.6f;
    /** Auras are tighter in the inventory, not to cover the other slots. */
    private static final float SLOT_SPREAD = 0.74f;
    /** And in the player's own hand, not to hide the view. */
    private static final float HAND_SPREAD = 0.85f;

    /** Light that gets out of a closed item, compared to an open one. */
    private static final float CLOSED = 0.3f;

    private static final Map<ResourceLocation, ItemLook> LOOKS = new HashMap<>();

    private ItemLooks() {
        super(new Gson(), FOLDER);
    }

    public static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new ItemLooks());
    }

    public static void registerItems(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            private Renderer renderer;

            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (renderer == null) {
                    renderer = new Renderer();
                }
                return renderer;
            }
        }, CTDItems.sculpted().toArray(Item[]::new));
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager resources, ProfilerFiller profiler) {
        LOOKS.clear();
        files.forEach((id, json) -> ItemLook.CODEC.parse(JsonOps.INSTANCE, json)
                .resultOrPartial(error -> CTDMod.LOGGER.error("Bad item look {}: {}", id, error))
                .ifPresent(look -> LOOKS.put(id, look)));
    }

    private static final class Renderer extends BlockEntityWithoutLevelRenderer {
        private Renderer() {
            super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
        }

        @Override
        public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers,
                int light, int overlay) {
            lookOf(stack).ifPresent(look -> draw(look, stack, context, pose, buffers, light, overlay));
        }
    }

    private static Optional<ItemLook> lookOf(ItemStack stack) {
        Optional<ItemLook> own = stack.getItem() instanceof LookSource source ? source.look(stack).map(LOOKS::get)
                : Optional.empty();
        return own.or(() -> Optional.ofNullable(LOOKS.get(BuiltInRegistries.ITEM.getKey(stack.getItem()))));
    }

    private static void draw(ItemLook look, ItemStack stack, ItemDisplayContext context, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        float spread = context == ItemDisplayContext.GUI ? SLOT_SPREAD : context.firstPerson() ? HAND_SPREAD : 1f;
        int level = stack.getItem() instanceof AuraSource source ? source.auraLevel(stack) : 0;
        float open = stack.getItem() instanceof OpenableItem openable ? openable.openness(stack, time()) : 1;
        float power = level == 0 ? 0
                : Mth.lerp((level - 1f) / (ItemGrade.values().length - 1), WEAKEST, STRONGEST) * Mth.lerp(open, CLOSED, 1);
        pose.pushPose();
        pose.translate(0.5f, 0.5f, 0.5f);
        layers(look, false, level, power, spread, pose, buffers);
        look.mesh().ifPresent(mesh -> Meshes.render(mesh, false, pose, buffers, light, overlay));
        look.voidLight().ifPresent(color -> look.mesh().flatMap(mesh -> Meshes.find(mesh, false))
                .ifPresent(mesh -> VoidCrystal.draw(mesh, pose, buffers, color, Mth.lerp(power, FAINTEST_VOID, 1))));
        float pulse = 0.85f + 0.15f * Mth.sin(Util.getMillis() / 600f);
        look.mesh().ifPresent(mesh -> Meshes.renderGlow(mesh, look.glow() * power * pulse, pose, buffers));
        if (stack.getItem() instanceof OpenableItem openable && look.opening().isPresent()) {
            opening(look.opening().get(), openable.inside(stack), open, context, pose, buffers, light, overlay);
        }
        layers(look, true, level, power, spread, pose, buffers);
        pose.popPose();
    }

    /** The lid, turned round its hinge, and what is inside once it can be seen. */
    private static void opening(ItemLook.Opening opening, ItemStack inside, float open, ItemDisplayContext context, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        ItemLook look = open > 0 ? LOOKS.get(BuiltInRegistries.ITEM.getKey(inside.getItem())) : null;
        if (look != null) {
            pose.pushPose();
            pose.translate(0, opening.insideY(), 0);
            pose.scale(opening.insideSize(), opening.insideSize(), opening.insideSize());
            pose.translate(-0.5f, -0.5f, -0.5f);                       // draw() centres it
            draw(look, inside, context, pose, buffers, light, overlay);
            pose.popPose();
        }
        pose.pushPose();
        pose.translate(opening.hinge().x, opening.hinge().y, opening.hinge().z);
        pose.mulPose(Axis.XP.rotationDegrees(-opening.angle() * open));
        Meshes.render(opening.lid(), false, pose, buffers, light, overlay);
        pose.popPose();
    }

    private static double time() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.level == null ? 0
                : minecraft.level.getGameTime() + (double) minecraft.getTimer().getGameTimeDeltaPartialTick(false);
    }

    /**
     * Draws only the effects of an item's look, around the origin of the pose: its spirit, seen immense in the sky.
     *
     * @param strength 0 to 1
     */
    public static void drawSpirit(ItemStack stack, PoseStack pose, MultiBufferSource buffers, float strength) {
        ItemLook look = LOOKS.get(BuiltInRegistries.ITEM.getKey(stack.getItem()));
        if (look == null) {
            return;
        }
        int level = stack.getItem() instanceof AuraSource source ? source.auraLevel(stack) : 0;
        int seed = 0;
        for (ItemLook.Layer layer : look.layers()) {
            seed++;
            if (level >= layer.minGrade()) {
                Aura.draw(layer.effect(), pose, buffers, 0, layer.y(), 0, layer.size(), 0, colorOf(layer, level),
                        layer.strength() * strength, seed);
            }
        }
    }

    private static int colorOf(ItemLook.Layer layer, int level) {
        return layer.color() == ItemLook.Layer.GRADE_COLOR ? ItemGrade.fromLevel(level).haloColor() : layer.color();
    }

    private static void layers(ItemLook look, boolean inFront, int level, float power, float spread,
            PoseStack pose, MultiBufferSource buffers) {
        int seed = 0;
        for (ItemLook.Layer layer : look.layers()) {
            seed++;
            if (level >= layer.minGrade() && layer.front() > 0 == inFront) {
                int color = colorOf(layer, level);
                boolean inside = layer.effect().isInside();                  // part of the item: always whole
                Aura.draw(layer.effect(), pose, buffers, 0, layer.y(), 0, inside ? layer.size() : layer.size() * spread,
                        layer.front(), color, inside ? layer.strength() : layer.strength() * power, seed);
            }
        }
    }
}
