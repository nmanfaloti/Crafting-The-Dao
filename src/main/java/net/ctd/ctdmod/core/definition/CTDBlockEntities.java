package net.ctd.ctdmod.core.definition;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.blockentity.formation.ElementalRuneEntity;
import net.ctd.ctdmod.blockentity.formation.FormationCenterRuneEntity;
import net.ctd.ctdmod.blockentity.formation.FormationCoreEntity;
import net.ctd.ctdmod.blockentity.formation.FormationFlagEntity;
import net.ctd.ctdmod.blockentity.formation.FormationRuneEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BlockEntityType.BlockEntitySupplier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class CTDBlockEntities {
    private static final List<DeferredBlockEntityType<?>> BLOCK_ENTITY_TYPES = new ArrayList<>();


    public static final DeferredRegister<BlockEntityType<?>> DR = 
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CTDMod.MODID);


    public static final DeferredBlockEntityType<AlchemyCauldronEntity> ALCHEMY_CAULDRON =
        create(
            "alchemy_cauldron",
            AlchemyCauldronEntity.class,
            CTDBlocks.ALCHEMY_CAULDRON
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

    public static void register(IEventBus eventBus) {
        DR.register(eventBus);
    }

    private static <T extends BlockEntity> DeferredBlockEntityType<T> create(
            String englishName,
            Class<T> entityClass,
            BlockDefinition<?> blockDefinition
        ){
            return create(englishName, entityClass, blockDefinition::block);
        }

    /** For a block without an item, which has no {@link BlockDefinition}. */
    private static <T extends BlockEntity> DeferredBlockEntityType<T> create(
            String englishName,
            Class<T> entityClass,
            Supplier<? extends Block> block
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
                var type = BlockEntityType.Builder.of(supplier, block.get()).build(null);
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