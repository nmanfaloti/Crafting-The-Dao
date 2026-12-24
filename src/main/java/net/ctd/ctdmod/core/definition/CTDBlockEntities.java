package net.ctd.ctdmod.core.definition;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.flame.FlameHearthEntity;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.multiblock.MultiblockPartEntity;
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

    /** Every multiblock part shares this block entity. */
    public static final DeferredBlockEntityType<MultiblockPartEntity> MULTIBLOCK_PART =
        create(
            "multiblock_part",
            MultiblockPartEntity.class,
            CTDBlocks.MULTIBLOCK_PARTS.toArray(BlockDefinition[]::new)
        );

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
                Block[] blocks = java.util.Arrays.stream(blockDefinitions).map(BlockDefinition::block).toArray(Block[]::new);
                var type = BlockEntityType.Builder.of(supplier, blocks).build(null);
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