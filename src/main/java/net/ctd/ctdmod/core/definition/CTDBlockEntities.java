package net.ctd.ctdmod.core.definition;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import net.ctd.ctdmod.combat.foe.TrainingDummyBlockEntity;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.FlameHearthEntity;
import net.ctd.ctdmod.block.living.LivingBuildEntity;
import net.ctd.ctdmod.block.decor.CultBannerEntity;
import net.ctd.ctdmod.block.decor.SwordRackEntity;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.blockentity.formation.ElementalRuneEntity;
import net.ctd.ctdmod.blockentity.formation.FormationCenterRuneEntity;
import net.ctd.ctdmod.blockentity.formation.FormationCoreEntity;
import net.ctd.ctdmod.blockentity.formation.FormationFlagEntity;
import net.ctd.ctdmod.blockentity.formation.FormationRuneEntity;
import net.ctd.ctdmod.multiblock.MultiblockPartEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.BlockEntitySupplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class CTDBlockEntities {
    private static final List<DeferredBlockEntityType<?>> BLOCK_ENTITY_TYPES = new ArrayList<>();


    public static final DeferredRegister<BlockEntityType<?>> DR = 
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CTDMod.MODID);


    /** Every alchemy cauldron core (clay, bronze, jade, dragon) shares this block entity. */
    public static final DeferredBlockEntityType<AlchemyCauldronEntity> ALCHEMY_CAULDRON =
        create(
            "alchemy_cauldron",
            AlchemyCauldronEntity.class,
            CTDBlocks.ALCHEMY_CAULDRON,
            CTDBlocks.BRONZE_CAULDRON,
            CTDBlocks.JADE_CAULDRON,
            CTDBlocks.DRAGON_CAULDRON
        );

    public static final DeferredBlockEntityType<FlameHearthEntity> FLAME_HEARTH =
        create("flame_hearth", FlameHearthEntity.class, CTDBlocks.FLAME_HEARTH);

    public static final DeferredBlockEntityType<TrainingDummyBlockEntity> TRAINING_DUMMY =
        create("training_dummy", TrainingDummyBlockEntity.class, CTDBlocks.TRAINING_DUMMY);

    /** Every multiblock part shares this block entity. */
    public static final DeferredBlockEntityType<MultiblockPartEntity> MULTIBLOCK_PART =
        create(
            "multiblock_part",
            MultiblockPartEntity.class,
            CTDBlocks.MULTIBLOCK_PARTS.toArray(BlockDefinition[]::new)
        );

    public static final DeferredBlockEntityType<FormationCoreEntity> FORMATION_CORE =
        create(
            "formation_core",
            FormationCoreEntity.class,
            CTDBlocks.FORMATION_CORE
        );

    public static final DeferredBlockEntityType<FormationFlagEntity> FORMATION_FLAG =
        create(
            "formation_flag",
            FormationFlagEntity.class,
            CTDBlocks.FORMATION_FLAG
        );

    public static final DeferredBlockEntityType<FormationRuneEntity> FORMATION_RUNE =
        create(
            "formation_rune",
            FormationRuneEntity.class,
            CTDBlocks.FORMATION_RUNE
        );

    public static final DeferredBlockEntityType<FormationCenterRuneEntity> FORMATION_CENTER_RUNE =
        create(
            "formation_center_rune",
            FormationCenterRuneEntity.class,
            CTDBlocks.FORMATION_CENTER_RUNE
        );

    public static final DeferredBlockEntityType<ElementalRuneEntity> ELEMENTAL_RUNE =
        create(
            "elemental_rune",
            ElementalRuneEntity.class,
            CTDBlocks.ELEMENTAL_RUNE
        );

    public static final DeferredBlockEntityType<net.ctd.ctdmod.insect.InsectJarEntity> INSECT_JAR =
        create(
            "insect_jar",
            net.ctd.ctdmod.insect.InsectJarEntity.class,
            CTDBlocks.INSECT_JAR
        );

    public static final DeferredBlockEntityType<net.ctd.ctdmod.remedy.DryingRackEntity> DRYING_RACK =
        create("drying_rack", net.ctd.ctdmod.remedy.DryingRackEntity.class, CTDBlocks.DRYING_RACK);

    public static final DeferredBlockEntityType<net.ctd.ctdmod.remedy.MortarEntity> MORTAR =
        create("mortar", net.ctd.ctdmod.remedy.MortarEntity.class, CTDBlocks.MORTAR);

    public static final DeferredBlockEntityType<net.ctd.ctdmod.cuisine.CookingPotEntity> COOKING_POT =
        create("cooking_pot", net.ctd.ctdmod.cuisine.CookingPotEntity.class, CTDBlocks.COOKING_POT);

    public static final DeferredBlockEntityType<net.ctd.ctdmod.cuisine.FeastEntity> FEAST =
        create("feast", net.ctd.ctdmod.cuisine.FeastEntity.class, CTDBlocks.FEAST);

    public static final DeferredBlockEntityType<net.ctd.ctdmod.village.HerbStallEntity> HERB_STALL =
        create("herb_stall", net.ctd.ctdmod.village.HerbStallEntity.class, CTDBlocks.HERB_STALL);

    public static final DeferredBlockEntityType<net.ctd.ctdmod.garden.SpiritHiveEntity> SPIRIT_HIVE =
        create("spirit_hive", net.ctd.ctdmod.garden.SpiritHiveEntity.class, CTDBlocks.SPIRIT_HIVE);

    public static final DeferredBlockEntityType<net.ctd.ctdmod.village.murim.block.SwayingEntity> SWAYING =
        create("swaying", net.ctd.ctdmod.village.murim.block.SwayingEntity.class, CTDMurim.swaying());

    public static final DeferredBlockEntityType<net.ctd.ctdmod.village.murim.block.SlidingDoorEntity> SLIDING_DOOR =
        create("sliding_door", net.ctd.ctdmod.village.murim.block.SlidingDoorEntity.class, CTDMurim.LATTICE_DOOR);

    public static final DeferredBlockEntityType<net.ctd.ctdmod.village.murim.block.SectBannerEntity> SECT_BANNER =
        create("sect_banner", net.ctd.ctdmod.village.murim.block.SectBannerEntity.class, CTDMurim.BANNERS.toArray(BlockDefinition[]::new));

    public static final DeferredBlockEntityType<net.ctd.ctdmod.village.murim.furniture.StorageEntity> STORAGE =
        create("storage", net.ctd.ctdmod.village.murim.furniture.StorageEntity.class, () -> CTDFurniture.of(net.ctd.ctdmod.village.murim.furniture.Storing.class));

    public static final DeferredBlockEntityType<net.ctd.ctdmod.village.murim.furniture.StruckEntity> STRUCK =
        create("struck", net.ctd.ctdmod.village.murim.furniture.StruckEntity.class, () -> CTDFurniture.of(net.ctd.ctdmod.village.murim.furniture.Struck.class));

    public static final DeferredBlockEntityType<net.ctd.ctdmod.village.murim.furniture.BrickStoveEntity> BRICK_STOVE =
        create("brick_stove", net.ctd.ctdmod.village.murim.furniture.BrickStoveEntity.class, CTDFurniture.BRICK_STOVE);

    public static final DeferredBlockEntityType<SwordRackEntity> SWORD_RACK =
        create("sword_rack", SwordRackEntity.class, CTDBlocks.SWORD_RACK, CTDBlocks.BONE_WEAPON_RACK);
    public static final DeferredBlockEntityType<CultBannerEntity> CULT_BANNER =
        create("cult_banner", CultBannerEntity.class, CTDBlocks.CULT_BANNER);
    public static final DeferredBlockEntityType<LivingBuildEntity> LIVING_BUILD =
        create("living_build", LivingBuildEntity.class, CTDBlocks.LIVING_BUILD);

    public static void register(IEventBus eventBus) {
        DR.register(eventBus);
        // The filler has no item, so it is not among the multiblock parts above
        eventBus.addListener((net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent event) ->
                event.modify(MULTIBLOCK_PART.get(), CTDBlocks.MULTIBLOCK_FILLER.get()));
    }

    private static <T extends BlockEntity> DeferredBlockEntityType<T> create(
            String englishName,
            Class<T> entityClass,
            BlockDefinition<?>... blockDefinitions
        ){
            return create(englishName, entityClass,
                    () -> Arrays.stream(blockDefinitions).map(BlockDefinition::block).toArray(Block[]::new));
        }

    /** For a block without an item, which has no {@link BlockDefinition}. */
    private static <T extends BlockEntity> DeferredBlockEntityType<T> create(
            String englishName,
            Class<T> entityClass,
            DeferredBlock<?> block
        ){
            return create(englishName, entityClass, () -> new Block[] { block.get() });
        }

    private static <T extends BlockEntity> DeferredBlockEntityType<T> create(
            String englishName,
            Class<T> entityClass,
            Supplier<Block[]> blocks
        ){
            var deferredHolder = DR.register(englishName, () -> {
                AtomicReference<BlockEntityType<T>> typeHolder = new AtomicReference<>();
                // Create the supplier that will be used to create block entities of this type
                BlockEntitySupplier<T> supplier = (pos, state) -> {
                    try {
                        return entityClass.getConstructor(BlockPos.class, BlockState.class).newInstance(pos, state);
                    } catch (Exception e) {
                        throw new RuntimeException("Failed to create block entity instance for " + englishName, e);
                    }
                };
                var type = BlockEntityType.Builder.of(supplier, blocks.get()).build(null);
                typeHolder.set(type);

                return type;
            });
            @SuppressWarnings("unchecked")
            var typedHolder = (DeferredHolder<BlockEntityType<?>, BlockEntityType<T>>) deferredHolder;
            var result = new DeferredBlockEntityType<>(entityClass, typedHolder);
            BLOCK_ENTITY_TYPES.add(result);
            return result;
        }
}