package net.ctd.ctdmod;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;
import net.ctd.ctdmod.client.ClientConfig;
import net.ctd.ctdmod.client.alchemy.RecipeScrollTab;
import net.ctd.ctdmod.client.animation.CraftingAnimations;
import net.ctd.ctdmod.client.combat.CombatControls;
import net.ctd.ctdmod.client.combat.LockOn;
import net.ctd.ctdmod.client.combat.StyleManualTab;
import net.ctd.ctdmod.client.combat.StyleWheel;
import net.ctd.ctdmod.client.combat.TrainingDummyRenderer;
import net.ctd.ctdmod.client.combat.hud.CombatHud;
import net.ctd.ctdmod.client.combat.hud.FoeBars;
import net.ctd.ctdmod.client.combat.hud.PosturePart;
import net.ctd.ctdmod.client.cultivation.flight.FlyingMountRenderer;
import net.ctd.ctdmod.client.formation.FormationKeys;
import net.ctd.ctdmod.client.formation.FormationScreen;
import net.ctd.ctdmod.client.formation.SecretRoomScreen;
import net.ctd.ctdmod.client.formation.StorageScreen;
import net.ctd.ctdmod.client.hud.QiHudOverlay;
import net.ctd.ctdmod.client.insight.InsightOverlay;
import net.ctd.ctdmod.client.multiblock.MultiblockHologram;
import net.ctd.ctdmod.client.minigame.MiniGameKeys;
import net.ctd.ctdmod.client.minigame.MiniGameScreens;
import net.ctd.ctdmod.client.render.AlchemyCauldronRenderer;
import net.ctd.ctdmod.client.flame.FlameFieldRenderer;
import net.ctd.ctdmod.client.flame.FlameKeys;
import net.ctd.ctdmod.client.flame.FlameSeedRenderer;
import net.ctd.ctdmod.client.flame.FlameSpiritRenderer;
import net.ctd.ctdmod.client.flame.InnerWorld;
import net.ctd.ctdmod.client.formation.DestinationScreen;
import net.ctd.ctdmod.client.look.ItemLooks;
import net.ctd.ctdmod.client.mesh.Meshes;
import net.ctd.ctdmod.client.render.FlameHearthRenderer;
import net.ctd.ctdmod.client.render.CultBannerRenderer;
import net.ctd.ctdmod.client.render.LivingBuildRenderer;
import net.ctd.ctdmod.client.render.SwordRackRenderer;
import net.ctd.ctdmod.client.render.formation.ElementalRuneRenderer;
import net.ctd.ctdmod.client.render.formation.FormationBatches;
import net.ctd.ctdmod.client.render.formation.FormationCenterRuneRenderer;
import net.ctd.ctdmod.client.render.formation.FormationCoreRenderer;
import net.ctd.ctdmod.client.render.formation.FormationFlagRenderer;
import net.ctd.ctdmod.client.render.formation.FormationRuneRenderer;
import net.ctd.ctdmod.client.render.formation.HiddenPartsView;
import net.ctd.ctdmod.client.render.formation.RuneSlotHighlight;
import net.ctd.ctdmod.client.render.formation.fusion.BloodWarriorRenderer;
import net.ctd.ctdmod.client.render.formation.fusion.ThousandFacesSight;
import net.ctd.ctdmod.client.render.formation.phantom.PhantomPlacer;
import net.ctd.ctdmod.client.render.formation.puppet.StonePuppetRenderer;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.items.GradedItemStack;
import net.ctd.ctdmod.menu.CTDMenus;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only mod initializer. Loaded only on the physical client; safe to use client-side APIs.
 *
 * Registers the config screen, client lifecycle handlers, keybindings, and HUD rendering.
 */
@Mod(value = CTDMod.MODID, dist = Dist.CLIENT)
public class CTDClientMod {

    private static final QiHudOverlay QI_HUD = new QiHudOverlay();

    /** Touche de méditation (personnalisable dans Contrôles), lue par {@link net.ctd.ctdmod.client.vfx.MeditationClient}. */
    public static final KeyMapping MEDITATE_KEY = new KeyMapping(
        "key.ctdmod.meditate",
        InputConstants.Type.KEYSYM,
        InputConstants.KEY_M,
        "key.categories.ctdmod"
    );

    public CTDClientMod(ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        container.getEventBus().addListener(this::registerKeyMappings);
        container.getEventBus().addListener(CTDClientMod::onClientSetup);
        container.getEventBus().addListener(CTDClientMod::registerRenderers);
        container.getEventBus().addListener(CTDClientMod::registerMenuScreens);
        container.getEventBus().addListener(net.ctd.ctdmod.client.creature.PartPainter::registerModels);
        // The liquid of a vial has the colour of its venom
        container.getEventBus().addListener((net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) -> event.register(
                (vial, layer) -> layer == 1 ? net.minecraft.util.FastColor.ARGB32.opaque(net.ctd.ctdmod.insect.VenomItem.venom(vial).kind().color()) : -1,
                net.ctd.ctdmod.core.definition.CTDInsects.VENOM.get()));
        net.ctd.ctdmod.client.remedy.RemedyClient.register(container.getEventBus());
        net.ctd.ctdmod.client.village.VillageClient.register(container.getEventBus());
        net.ctd.ctdmod.client.cuisine.CuisineClient.register(container.getEventBus());
        container.getEventBus().addListener(net.ctd.ctdmod.client.land.BambooColors::register);
        container.getEventBus().addListener(net.ctd.ctdmod.client.season.SeasonColors::register);
        container.getEventBus().addListener(net.ctd.ctdmod.client.season.SeasonColors::registerResolvers);
        container.getEventBus().addListener(net.ctd.ctdmod.client.season.SeasonAir::register);
        container.getEventBus().addListener(net.ctd.ctdmod.client.season.StarSky::register);
        container.getEventBus().addListener(net.ctd.ctdmod.client.season.beast.DivineSky::register);
        container.getEventBus().addListener(InsightOverlay::register);
        container.getEventBus().addListener(PhantomPlacer::registerLayer);
        container.getEventBus().addListener(RuneSlotHighlight::registerLayer);
        container.getEventBus().addListener(Meshes::register);
        container.getEventBus().addListener(FormationBatches::register);
        container.getEventBus().addListener(ThousandFacesSight::onRenderersReady);
        container.getEventBus().addListener(HiddenPartsView::onModelsBaked);
        container.getEventBus().addListener(ItemLooks::register);
        container.getEventBus().addListener(net.ctd.ctdmod.client.combat.anim.CombatAnimations::register);
        container.getEventBus().addListener(net.ctd.ctdmod.client.ui.PixelArt::register);
        net.ctd.ctdmod.client.forge.weapon.WeaponClient.register(container.getEventBus());
        net.ctd.ctdmod.client.sect.OutfitClient.register(container.getEventBus());
        container.getEventBus().addListener(ItemLooks::registerItems);
        container.getEventBus().addListener(RecipeScrollTab::onBuildTab);
        container.getEventBus().addListener(StyleManualTab::onBuildTab);
        container.getEventBus().addListener(net.ctd.ctdmod.client.skill.SkillManualTab::onBuildTab);
        container.getEventBus().addListener(net.ctd.ctdmod.client.skill.SoulBannerRenderer::register);
        container.getEventBus().addListener(FlameSeedRenderer::register);
        container.getEventBus().addListener(FlameSeedRenderer::onBuildTab);
        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.addListener(HiddenPartsView::onHighlight);
        NeoForge.EVENT_BUS.addListener(MultiblockHologram::onClientTick);
        NeoForge.EVENT_BUS.addListener(MultiblockHologram::onRenderLevel);
        NeoForge.EVENT_BUS.addListener(LivingBuildRenderer::render);
        NeoForge.EVENT_BUS.addListener(net.ctd.ctdmod.client.alchemy.VialScroll::onScroll);
    }

    private void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(MEDITATE_KEY);
        MiniGameKeys.register(event);
        FlameKeys.register(event);
        CombatControls.register(event);
        LockOn.register(event);
        StyleWheel.register(event);
        net.ctd.ctdmod.client.combat.mastery.MasteryKeys.register(event);
        FormationKeys.register(event);
        net.ctd.ctdmod.client.skill.SkillKeys.register(event);
        net.ctd.ctdmod.client.pouvoir.PouvoirKeys.register(event);
        net.ctd.ctdmod.client.cultivation.CultivationKeys.register(event);
        MultiblockHologram.registerKey(event);
    }

    /** Client registries that need the game registries: crafting animations and mini-game screens. */
    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            CraftingAnimations.registerDefaults();
            MiniGameScreens.registerDefaults();
            // Chaque rang de cristal a sa couleur, chaque épée volante sa forme
            for (Item graded : List.of(CTDItems.SPIRIT_CRYSTAL.get(), CTDItems.FLYING_SWORD.get())) {
                ItemProperties.register(graded, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "grade"),
                        (stack, level, holder, seed) -> GradedItemStack.getGradeFromStack(stack));
            }
        });
    }

    private static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(CTDMenus.STORAGE.get(), StorageScreen::new);
        event.register(CTDMenus.FORMATION.get(), FormationScreen::new);
        event.register(CTDMenus.DESTINATIONS.get(), DestinationScreen::new);
        event.register(CTDMenus.SECRET_ROOMS.get(), SecretRoomScreen::new);
        event.register(CTDMenus.INVENTAIRE_AME.get(), net.ctd.ctdmod.client.pouvoir.InventaireAmeScreen::new);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CTDBlockEntities.ALCHEMY_CAULDRON.get(), AlchemyCauldronRenderer::new);
        event.registerBlockEntityRenderer(CTDBlockEntities.FORMATION_CORE.get(), FormationCoreRenderer::new);
        event.registerBlockEntityRenderer(CTDBlockEntities.FORMATION_FLAG.get(), FormationFlagRenderer::new);
        event.registerBlockEntityRenderer(CTDBlockEntities.FORMATION_RUNE.get(), FormationRuneRenderer::new);
        event.registerBlockEntityRenderer(CTDBlockEntities.ELEMENTAL_RUNE.get(), ElementalRuneRenderer::new);
        event.registerBlockEntityRenderer(CTDBlockEntities.FORMATION_CENTER_RUNE.get(), FormationCenterRuneRenderer::new);
        // Drawn with the circle of its formation
        event.registerEntityRenderer(CTDEntities.GATE_SWORD.get(), NoopRenderer::new);
        event.registerEntityRenderer(CTDEntities.FLYING_MOUNT.get(), FlyingMountRenderer::new);
        event.registerEntityRenderer(CTDEntities.STONE_PUPPET.get(), StonePuppetRenderer::new);
        event.registerEntityRenderer(CTDEntities.BLOOD_WARRIOR.get(), BloodWarriorRenderer::new);
        event.registerBlockEntityRenderer(CTDBlockEntities.SWORD_RACK.get(), SwordRackRenderer::new);
        event.registerBlockEntityRenderer(CTDBlockEntities.CULT_BANNER.get(), CultBannerRenderer::new);
        event.registerBlockEntityRenderer(CTDBlockEntities.FLAME_HEARTH.get(), FlameHearthRenderer::new);
        event.registerEntityRenderer(CTDEntities.TRAINING_DUMMY.get(), TrainingDummyRenderer::new);
        event.registerBlockEntityRenderer(CTDBlockEntities.INSECT_JAR.get(), net.ctd.ctdmod.client.insect.InsectJarRenderer::new);
        for (net.ctd.ctdmod.herb.guardian.GuardianKind kind : net.ctd.ctdmod.herb.guardian.GuardianKind.values()) {
            event.registerEntityRenderer(net.ctd.ctdmod.core.definition.CTDGuardians.type(kind), net.ctd.ctdmod.client.creature.GuardianRenderer::new);
        }
        event.registerEntityRenderer(net.ctd.ctdmod.core.definition.CTDDivineBeasts.AZURE_DRAGON.get(), net.ctd.ctdmod.client.season.beast.AzureDragonRenderer::new);
        event.registerEntityRenderer(net.ctd.ctdmod.core.definition.CTDDivineBeasts.VERMILION_BIRD.get(), net.ctd.ctdmod.client.season.beast.VermilionBirdRenderer::new);
        event.registerEntityRenderer(net.ctd.ctdmod.core.definition.CTDDivineBeasts.WHITE_TIGER.get(), net.ctd.ctdmod.client.season.beast.WhiteTigerRenderer::new);
        event.registerEntityRenderer(net.ctd.ctdmod.core.definition.CTDDivineBeasts.BLACK_TORTOISE.get(), net.ctd.ctdmod.client.season.beast.BlackTortoiseRenderer::new);
        event.registerEntityRenderer(net.ctd.ctdmod.core.definition.CTDDivineBeasts.TIGER_BLADE.get(), net.ctd.ctdmod.client.season.beast.TigerBladeRenderer::new);
        event.registerEntityRenderer(net.ctd.ctdmod.core.definition.CTDDivineBeasts.SEAL_SPIRIT.get(), NoopRenderer::new);
        event.registerEntityRenderer(net.ctd.ctdmod.core.definition.CTDDivineBeasts.SPRING_BUD.get(), net.ctd.ctdmod.client.season.beast.SpringBudRenderer::new);
        event.registerEntityRenderer(net.ctd.ctdmod.core.definition.CTDGarden.SPIRIT_BEE.get(), net.ctd.ctdmod.client.garden.SpiritBeeRenderer::new);
        for (net.ctd.ctdmod.insect.InsectKind kind : net.ctd.ctdmod.insect.InsectKind.values()) {
            event.registerEntityRenderer(net.ctd.ctdmod.core.definition.CTDInsects.type(kind), net.ctd.ctdmod.client.insect.InsectRenderer::new);
        }
        event.registerEntityRenderer(CTDEntities.WANDERING_CULTIVATOR.get(), net.ctd.ctdmod.client.combat.foe.CultivatorRenderer::new);
        event.registerEntityRenderer(net.minecraft.world.entity.EntityType.VILLAGER, net.ctd.ctdmod.client.sect.ResidentRenderer::new);
        event.registerEntityRenderer(CTDEntities.FLYING_SWORD.get(), net.ctd.ctdmod.client.skill.FlyingSwordRenderer::new);
        event.registerEntityRenderer(CTDEntities.PLANTED_BANNER.get(), net.ctd.ctdmod.client.skill.PlantedBannerRenderer::new);
        // drawn with the light it leaves
        event.registerEntityRenderer(CTDEntities.LOOSE_SOUL.get(), NoopRenderer::new);
        event.registerEntityRenderer(CTDEntities.LIGHTNING_IMAGE.get(), net.ctd.ctdmod.client.skill.LightningImageRenderer::new);
        event.registerEntityRenderer(CTDEntities.EMPTY_SKIN.get(), net.ctd.ctdmod.client.skill.EmptySkinRenderer::new);
        event.registerEntityRenderer(CTDEntities.FLAME_FIELD.get(), FlameFieldRenderer::new);
        event.registerEntityRenderer(CTDEntities.FLAME_SPIRIT.get(), FlameSpiritRenderer::new);
    }

    /**
     * Rendu du HUD de Qi à chaque frame de l'overlay GUI.
     *
     * @param event évènement de rendu GUI
     */
    @SubscribeEvent
    public void onRenderGui(RenderGuiEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.options.hideGui || mc.isPaused() || InnerWorld.isOpen()) {
            return;
        }

        int width = mc.getWindow().getGuiScaledWidth();
        int height = mc.getWindow().getGuiScaledHeight();

        // Each layer of the game is drawn nearer than the one before: without this, they would hide what comes now, messages included
        event.getGuiGraphics().flush();
        com.mojang.blaze3d.systems.RenderSystem.clear(org.lwjgl.opengl.GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);

        CombatHud.render(event.getGuiGraphics(), width, height, mc.player, event.getPartialTick().getGameTimeDeltaPartialTick(true));
        QI_HUD.render(event.getGuiGraphics(), width, height, mc.player);
        net.ctd.ctdmod.client.hud.ToxicityHud.render(event.getGuiGraphics(), width, height);
        FoeBars.render(event.getGuiGraphics(), width, height, mc.player);
        net.ctd.ctdmod.client.combat.OverheatHud.render(event.getGuiGraphics(), width, height, mc.player);
        net.ctd.ctdmod.client.combat.ClashHud.render(event.getGuiGraphics(), width, height, mc.player, event.getPartialTick().getGameTimeDeltaPartialTick(true));
        PosturePart.drawAlone(event.getGuiGraphics(), width, height, mc.player);
        StyleWheel.render(event.getGuiGraphics(), width, height, event.getPartialTick().getGameTimeDeltaPartialTick(true));
        net.ctd.ctdmod.client.combat.mastery.MasteryAnnouncement.render(event.getGuiGraphics(), width);
        net.ctd.ctdmod.client.hud.ReserveHud.render(event.getGuiGraphics(), width, height, mc.player);
        net.ctd.ctdmod.client.hud.AuraHud.render(event.getGuiGraphics(), width, height, mc.player);
        net.ctd.ctdmod.client.hud.MessageHud.render(event.getGuiGraphics(), width, height);
    }
}
