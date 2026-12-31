package net.ctd.ctdmod;

import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.network.CTDNetwork;
import net.ctd.ctdmod.insight.InsightSources;
import net.ctd.ctdmod.alchemy.ExplosionReactions;
import net.ctd.ctdmod.alchemy.manual.RandomRecipeFunction;


import net.ctd.ctdmod.core.FormationTabContents;
import net.ctd.ctdmod.core.MainCreativeTab;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.core.definition.CTDDataMaps;
import net.ctd.ctdmod.core.definition.CTDEntities;
import net.ctd.ctdmod.core.definition.CTDFeatures;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.core.definition.CTDParticles;
import net.ctd.ctdmod.core.definition.CTDRecipeTypes;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.formation.effect.FormationEffectTypes;
import net.ctd.ctdmod.formation.rune.effect.RuneEffectTypes;
import net.ctd.ctdmod.meditation.MeditationServerHandler;
import net.ctd.ctdmod.menu.CTDMenus;
import net.ctd.ctdmod.minigame.MiniGameTypes;
import net.ctd.ctdmod.recipe.CompletionEffects;
import net.ctd.ctdmod.village.AlchemistVillager;
import net.ctd.ctdmod.village.HerbalistVillager;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import net.ctd.ctdmod.formation.fusion.FusionPowerTypes;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Main mod class for Crafting The Dao (CTD).
 * <p>
 * Registers blocks and items via {@link CTDBlocks} and {@link CTDItems}, creative tabs via
 * {@link MainCreativeTab}, recipe types via {@link CTDRecipeTypes}, and subscribes to common setup
 * and server lifecycle events. Client-only registrations live in {@link CTDClientMod}.
 */
@Mod(CTDMod.MODID)
public class CTDMod {
    /** Mod identifier; must match the namespace used in assets and registries. */
    public static final String MODID = "ctdmod";

    public static final Logger LOGGER = LogUtils.getLogger();

    public CTDMod(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(CTDMod::registerCapabilities);
        modEventBus.addListener(CTDNetwork::register);
        modEventBus.addListener(CTDDataMaps::register);
        modEventBus.addListener(FormationTabContents::addPlansAndManuscripts);

        CTDDataComponents.DR.register(modEventBus);
        net.ctd.ctdmod.core.definition.CTDHerbs.register(modEventBus);
        net.ctd.ctdmod.core.definition.CTDInsects.register(modEventBus);
        net.ctd.ctdmod.core.definition.CTDRemedies.init();
        net.ctd.ctdmod.core.definition.CTDCuisine.init();
        net.ctd.ctdmod.core.definition.CTDGarden.register(modEventBus);
        net.ctd.ctdmod.core.definition.CTDOrchard.register();
        net.ctd.ctdmod.core.definition.CTDSeasons.register();
        net.ctd.ctdmod.core.definition.CTDLands.register();
        net.ctd.ctdmod.core.definition.CTDMurim.register();
        net.ctd.ctdmod.core.definition.CTDFurniture.register(modEventBus);
        net.ctd.ctdmod.core.definition.CTDGuardians.register(modEventBus);
        net.ctd.ctdmod.core.definition.CTDDivineBeasts.register(modEventBus);
        CTDItems.DR.register(modEventBus);
        net.ctd.ctdmod.forge.Forge.register(modEventBus);
        net.ctd.ctdmod.sect.outfit.SectOutfits.register(modEventBus);
        CTDBlocks.DR.register(modEventBus);
        MainCreativeTab.CREATIVE_TABS.register(modEventBus);
        CTDBlockEntities.register(modEventBus);
        CTDRecipeTypes.register(modEventBus);
        CTDRegistries.register(modEventBus);
        CompletionEffects.register(modEventBus);
        FormationEffectTypes.register(modEventBus);
        FusionPowerTypes.register(modEventBus);
        RuneEffectTypes.register(modEventBus);
        ExplosionReactions.register(modEventBus);
        net.ctd.ctdmod.alchemy.pill.PillEffects.register(modEventBus);
        net.ctd.ctdmod.alchemy.flame.FlamePassives.register(modEventBus);
        net.ctd.ctdmod.alchemy.flame.FlameAttacks.register(modEventBus);
        CTDEntities.register(modEventBus);
        CTDMobEffects.register(modEventBus);
        RandomRecipeFunction.register(modEventBus);
        net.ctd.ctdmod.combat.style.RandomStyleFunction.register(modEventBus);
        net.ctd.ctdmod.skill.SkillEffects.register(modEventBus);
        net.ctd.ctdmod.skill.RandomSkillFunction.register(modEventBus);
        net.ctd.ctdmod.formation.ManuscriptLoot.register(modEventBus);
        AlchemistVillager.register(modEventBus);
        HerbalistVillager.register(modEventBus);
        MiniGameTypes.register(modEventBus);
        CTDMenus.register(modEventBus);
        CTDAttachments.DR.register(modEventBus);
        CTDParticles.DR.register(modEventBus);
        CTDFeatures.DR.register(modEventBus);
        net.ctd.ctdmod.core.definition.CTDLandmarks.register(modEventBus);
        net.ctd.ctdmod.core.definition.CTDVillages.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    /**
     * Runs during common mod setup (both physical client and dedicated server).
     *
     * @param event the common setup event
     */
    private void commonSetup(FMLCommonSetupEvent event) {
        if (Config.LOG_DIRT_BLOCK.getAsBoolean()) {
            LOGGER.info("DIRT BLOCK >> {}", BuiltInRegistries.BLOCK.getKey(Blocks.DIRT));
        }
        LOGGER.info("{}{}", Config.MAGIC_NUMBER_INTRODUCTION.get(), Config.MAGIC_NUMBER.get());
        Config.ITEM_STRINGS.get().forEach((item) -> LOGGER.info("ITEM >> {}", item));
        event.enqueueWork(InsightSources::registerDefaults);
    }

    /**
     * Exposes block inventories to hoppers and to other mods' pipes and conduits
     * (Ender IO, Mekanism, Pipez...), which all use {@link Capabilities.ItemHandler#BLOCK}.
     */
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CTDBlockEntities.STORAGE.get(),
                (furniture, side) -> new net.neoforged.neoforge.items.wrapper.InvWrapper(furniture));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CTDBlockEntities.BRICK_STOVE.get(),
                (stove, side) -> new net.neoforged.neoforge.items.wrapper.SidedInvWrapper(stove, side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CTDBlockEntities.ALCHEMY_CAULDRON.get(),
                (cauldron, side) -> cauldron.getInventory().automation());
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CTDBlockEntities.FORMATION_CORE.get(),
                (core, side) -> core.runner().items(side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, CTDBlockEntities.FORMATION_CENTER_RUNE.get(),
                (center, side) -> center.runner().items(side));
    }

    /**
     * Fired when a server is starting. Use for server-side initialization.
     *
     * @param event the server starting event
     */
    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        LOGGER.info("CTD Mod server starting");
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer && !serverPlayer.level().isClientSide()) {
            MeditationServerHandler.tick(serverPlayer);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer && !serverPlayer.level().isClientSide()) {
            CultivationUtil.syncCultivationToClient(serverPlayer);
        }
    }

    @SubscribeEvent
    public void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!event.getEntity().level().isClientSide()) {
            MeditationServerHandler.remove(event.getEntity());
        }
    }
}
