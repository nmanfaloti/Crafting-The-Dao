package net.ctd.ctdmod.forge;

import java.util.function.Supplier;

import com.mojang.serialization.Codec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.MainCreativeTab;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.core.definition.ItemDefinition;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.forge.weapon.Workmanship;
import net.ctd.ctdmod.minigame.MiniGameType;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Everything the forge registers, apart from the rest of the mod. */
public final class Forge {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CTDMod.MODID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CTDMod.MODID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CTDMod.MODID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, CTDMod.MODID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, CTDMod.MODID);
    private static final DeferredRegister<MiniGameType<?>> GAMES =
            DeferredRegister.create(CTDRegistries.MINIGAME_TYPE_KEY, CTDMod.MODID);

    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, CTDMod.MODID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, CTDMod.MODID);

    /** Biomes that feed the fire, and biomes that fight it. */
    public static final TagKey<Biome> HOT = biomes("forge/hot");
    public static final TagKey<Biome> COLD_OR_WET = biomes("forge/cold_or_wet");

    public static final DeferredBlock<SpiritAnvilBlock> SPIRIT_ANVIL = BLOCKS.registerBlock("spirit_anvil", SpiritAnvilBlock::new, metal(4));
    public static final DeferredBlock<ForgeHearthBlock> FORGE_HEARTH = BLOCKS.registerBlock("forge_hearth", ForgeHearthBlock::new, metal(9));
    public static final DeferredBlock<QuenchingTroughBlock> QUENCHING_TROUGH = BLOCKS.registerBlock("quenching_trough", QuenchingTroughBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3).requiresCorrectToolForDrops().sound(SoundType.STONE).noOcclusion());

    // shortcut: only in the creative tab, until the formations can make it from Spirit Crystals
    public static final DeferredItem<Item> SPIRIT_HAMMER = ITEMS.registerSimpleItem("spirit_hammer", new Item.Properties().durability(250));

    // Ores: iron grown heavy near the bedrock, crystals struck by the storms of the summits, and the metal of the old masters
    public static final DeferredBlock<Block> DEEP_IRON_ORE = BLOCKS.registerSimpleBlock("deep_iron_ore", ore(MapColor.DEEPSLATE, SoundType.DEEPSLATE, 0));
    public static final DeferredBlock<Block> STORM_CRYSTAL_ORE = BLOCKS.registerSimpleBlock("storm_crystal_ore", ore(MapColor.STONE, SoundType.STONE, 5));
    public static final DeferredBlock<Block> MITHRIL_ORE = BLOCKS.registerSimpleBlock("mithril_ore", ore(MapColor.DEEPSLATE, SoundType.DEEPSLATE, 3));
    public static final DeferredItem<Item> DEEP_IRON = ITEMS.registerSimpleItem("deep_iron");
    public static final DeferredItem<Item> STORM_CRYSTAL = ITEMS.registerSimpleItem("storm_crystal");
    public static final DeferredItem<Item> MITHRIL = ITEMS.registerSimpleItem("mithril");

    public static final Supplier<BlockEntityType<SpiritAnvilEntity>> SPIRIT_ANVIL_ENTITY = BLOCK_ENTITIES.register("spirit_anvil",
            () -> BlockEntityType.Builder.of(SpiritAnvilEntity::new, SPIRIT_ANVIL.get(), QUENCHING_TROUGH.get()).build(null));
    public static final Supplier<BlockEntityType<ForgeHearthEntity>> FORGE_HEARTH_ENTITY = BLOCK_ENTITIES.register("forge_hearth",
            () -> BlockEntityType.Builder.of(ForgeHearthEntity::new, FORGE_HEARTH.get()).build(null));

    /** What comes out of the hearth, not made any other way. */
    public static final DeferredItem<MoltenMetalItem> MOLTEN_METAL = ITEMS.registerItem("molten_metal", MoltenMetalItem::new);
    public static final Supplier<DataComponentType<Billet>> BILLET = COMPONENTS.registerComponentType("forge_billet",
            builder -> builder.persistent(Billet.CODEC).networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(Billet.CODEC)));

    /** Forging level; kept on death. */
    public static final Supplier<AttachmentType<ForgeSkill>> SKILL = ATTACHMENTS.register("forge_skill",
            () -> AttachmentType.builder(() -> ForgeSkill.BEGINNER).serialize(ForgeSkill.CODEC).copyOnDeath().build());

    public static final Supplier<DataComponentType<ForgeElement>> ELEMENT = COMPONENTS.registerComponentType("forge_element",
            builder -> builder.persistent(ForgeElement.CODEC).networkSynchronized(NeoForgeStreamCodecs.enumCodec(ForgeElement.class)));

    /** What a forged weapon hits harder than another of its rank (0.1 = 10 %). */
    public static final Supplier<DataComponentType<Float>> BONUS = COMPONENTS.registerComponentType("forge_bonus",
            builder -> builder.persistent(Codec.FLOAT).networkSynchronized(ByteBufCodecs.FLOAT));

    /** What the smith made of it; weapons of the creative tab have none. */
    public static final Supplier<DataComponentType<Workmanship>> WORK = COMPONENTS.registerComponentType("forge_work",
            builder -> builder.persistent(Workmanship.CODEC).networkSynchronized(ByteBufCodecs.fromCodecWithRegistries(Workmanship.CODEC)));

    public static final Supplier<RecipeType<ForgingRecipe>> FORGING_RECIPE = RECIPE_TYPES.register("forging",
            () -> RecipeType.simple(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forging")));
    public static final Supplier<RecipeSerializer<ForgingRecipe>> FORGING_SERIALIZER = RECIPE_SERIALIZERS.register("forging", ForgingRecipe.Serializer::new);

    public static final Supplier<MiniGameType<ForgingGame.State>> FORGING =
            GAMES.register("forging", () -> new MiniGameType<>(ForgingGame.State.STREAM_CODEC));

    private Forge() {
    }

    public static void register(IEventBus modEventBus) {
        MainCreativeTab.add(new ItemDefinition<>("Spirit Anvil", ITEMS.registerSimpleBlockItem(SPIRIT_ANVIL)));
        MainCreativeTab.add(new ItemDefinition<>("Forge Hearth", ITEMS.registerSimpleBlockItem(FORGE_HEARTH)));
        MainCreativeTab.add(new ItemDefinition<>("Quenching Trough", ITEMS.registerSimpleBlockItem(QUENCHING_TROUGH)));
        MainCreativeTab.add(new ItemDefinition<>("Spirit Hammer", SPIRIT_HAMMER));
        MainCreativeTab.add(new ItemDefinition<>("Deep Iron", DEEP_IRON));
        MainCreativeTab.add(new ItemDefinition<>("Storm Crystal", STORM_CRYSTAL));
        MainCreativeTab.add(new ItemDefinition<>("Murim Mithril", MITHRIL));
        MainCreativeTab.add(new ItemDefinition<>("Deep Iron Ore", ITEMS.registerSimpleBlockItem(DEEP_IRON_ORE)));
        MainCreativeTab.add(new ItemDefinition<>("Storm Crystal Ore", ITEMS.registerSimpleBlockItem(STORM_CRYSTAL_ORE)));
        MainCreativeTab.add(new ItemDefinition<>("Murim Mithril Ore", ITEMS.registerSimpleBlockItem(MITHRIL_ORE)));
        ForgeWeapons.register(modEventBus);
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        COMPONENTS.register(modEventBus);
        GAMES.register(modEventBus);
        ATTACHMENTS.register(modEventBus);
        ForgeSkill.register(NeoForge.EVENT_BUS);
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(Forge::onHurt);
        NeoForge.EVENT_BUS.addListener(Forge::onIncomingHurt);
        modEventBus.addListener(Forge::registerPayloads);
        modEventBus.addListener((net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent event) -> event.register(ForgeFlame.GIFTS));
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar(CTDMod.MODID).playToClient(ForgeFxPayload.TYPE, ForgeFxPayload.STREAM_CODEC, ForgeFxPayload::handle)
                .playToClient(ForgeSkill.Sync.TYPE, ForgeSkill.Sync.STREAM_CODEC, ForgeSkill.Sync::handle);
    }

    private static BlockBehaviour.Properties metal(int light) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f).requiresCorrectToolForDrops()
                .sound(SoundType.COPPER).noOcclusion().lightLevel(state -> light);
    }

    private static BlockBehaviour.Properties ore(MapColor color, SoundType sound, int light) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(4.5f, 3).requiresCorrectToolForDrops().sound(sound).lightLevel(state -> light);
    }

    /** Swords, arrows and powers alike: whatever a forged weapon hurts feels its element. */
    private static void onHurt(LivingDamageEvent.Post event) {
        ItemStack weapon = event.getSource().getWeaponItem();
        ForgeElement element = weapon == null ? null : weapon.get(ELEMENT.get());
        if (element != null && !event.getEntity().level().isClientSide) {
            element.strike(event.getEntity());
        }
        Workmanship work = weapon == null ? null : weapon.get(WORK.get());
        if (work != null && event.getSource().getEntity() instanceof LivingEntity owner && owner != event.getEntity()) {
            float drained = work.drained(event.getNewDamage());
            if (drained > 0) {
                owner.heal(drained);
            }
        }
    }

    private static void onIncomingHurt(LivingIncomingDamageEvent event) {
        ItemStack weapon = event.getSource().getWeaponItem();
        ForgeElement element = weapon == null ? null : weapon.get(ELEMENT.get());
        if (element != null && !event.getEntity().level().isClientSide) {
            event.setAmount(event.getAmount() * element.against(event.getEntity()));
        }
        Workmanship work = weapon == null ? null : weapon.get(WORK.get());
        if (work != null && !event.getEntity().level().isClientSide) {
            event.setAmount(work.strengthen(event.getAmount(), event.getEntity(), event.getSource().getEntity() instanceof LivingEntity owner ? owner : null));
        }
    }

    private static TagKey<Biome> biomes(String path) {
        return TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, path));
    }
}
