package net.ctd.ctdmod.client;

import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CultivationTier;
import net.ctd.ctdmod.pouvoir.Pouvoirs;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.Tags;

/** Sagesse Terrestre (Golden Core) : les minerais précieux proches brillent à travers la pierre. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class SagesseTerrestre {

    /** Blocs révélés : modifiable par datapack. */
    private static final TagKey<Block> MINERAIS =
        TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "golden_core_sight"));

    private static final int RAYON = 5;
    private static final int TICKS_ENTRE_RECHERCHES = 10;

    private record Minerai(BlockPos pos, int couleur) {
    }

    private static final List<Minerai> VISIBLES = new ArrayList<>();

    private SagesseTerrestre() {
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            VISIBLES.clear();
            return;
        }
        if (mc.player.tickCount % TICKS_ENTRE_RECHERCHES != 0) {
            return;
        }
        VISIBLES.clear();
        if (!Pouvoirs.aAtteint(mc.player, CultivationTier.GOLDEN_CORE)) {
            return;
        }
        BlockPos centre = BlockPos.containing(mc.player.getEyePosition());
        for (BlockPos pos : BlockPos.withinManhattan(centre, RAYON, RAYON, RAYON)) {
            BlockState etat = mc.level.getBlockState(pos);
            if (etat.is(MINERAIS) && pos.distSqr(centre) <= RAYON * RAYON && estCache(mc, pos)) {
                VISIBLES.add(new Minerai(pos.immutable(), couleur(etat)));
            }
        }
    }

    /** Un minerai déjà visible n'a pas besoin de briller. */
    private static boolean estCache(Minecraft mc, BlockPos pos) {
        BlockHitResult vue = mc.level.clip(new ClipContext(mc.player.getEyePosition(), Vec3.atCenterOf(pos),
            ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
        return !vue.getBlockPos().equals(pos);
    }

    private static int couleur(BlockState etat) {
        if (etat.is(Tags.Blocks.ORES_DIAMOND)) {
            return 0x5DECF5;
        }
        if (etat.is(Tags.Blocks.ORES_EMERALD)) {
            return 0x3BE86B;
        }
        if (etat.is(Tags.Blocks.ORES_NETHERITE_SCRAP)) {
            return 0xD08A63;
        }
        return 0xFFD35A;
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || VISIBLES.isEmpty()) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        float alpha = .65F + .25F * Mth.sin((event.getRenderTick() + event.getPartialTick().getGameTimeDeltaPartialTick(false)) * .12F);
        PoseStack pose = new PoseStack();
        RenderSystem.enableBlend();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);

        // Lueur : faces translucides additives, visibles à travers la pierre.
        RenderSystem.blendFunc(SourceFactor.SRC_ALPHA, DestFactor.ONE);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        for (Minerai m : VISIBLES) {
            BufferBuilder faces = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
            AABB b = boite(m, cam);
            LevelRenderer.addChainedFilledBoxVertices(pose, faces, b.minX, b.minY, b.minZ, b.maxX, b.maxY, b.maxZ,
                rouge(m), vert(m), bleu(m), alpha * .28F);
            BufferUploader.drawWithShader(faces.buildOrThrow());
        }

        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getRendertypeLinesShader);
        RenderSystem.lineWidth(Math.max(3, Minecraft.getInstance().getWindow().getWidth() / 400F));
        BufferBuilder aretes = Tesselator.getInstance().begin(VertexFormat.Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL);
        for (Minerai m : VISIBLES) {
            LevelRenderer.renderLineBox(pose, aretes, boite(m, cam), rouge(m), vert(m), bleu(m), alpha);
        }
        BufferUploader.drawWithShader(aretes.buildOrThrow());

        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.lineWidth(1);
    }

    private static AABB boite(Minerai m, Vec3 cam) {
        return new AABB(m.pos).inflate(.002).move(cam.reverse());
    }

    private static float rouge(Minerai m) {
        return (m.couleur >> 16 & 255) / 255F;
    }

    private static float vert(Minerai m) {
        return (m.couleur >> 8 & 255) / 255F;
    }

    private static float bleu(Minerai m) {
        return (m.couleur & 255) / 255F;
    }
}
