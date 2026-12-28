package net.ctd.ctdmod.herb;

import com.mojang.serialization.MapCodec;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDHerbs;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.ctd.ctdmod.formation.FormationManager;
import net.ctd.ctdmod.formation.effect.EternalSpringEffect;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.block.CropGrowEvent;

/** Wheat that an Eternal Spring turned to jade as it ripened. It cannot be sown: its seeds are those of plain wheat. */
@EventBusSubscriber(modid = CTDMod.MODID)
public class JadeWheat extends BushBlock {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 16, 16);

    public JadeWheat(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<JadeWheat> codec() {
        return simpleCodec(JadeWheat::new);
    }

    @Override
    protected boolean mayPlaceOn(BlockState ground, BlockGetter level, BlockPos pos) {
        return ground.is(Blocks.FARMLAND);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(Items.WHEAT_SEEDS);
    }

    @SubscribeEvent
    public static void onGrow(CropGrowEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level && level.getRandom().nextFloat() < HerbSettings.JADE_WHEAT) {
            mutate(level, event.getPos());
        }
    }

    /** Turns ripe wheat to jade if the place allows it. */
    public static boolean mutate(ServerLevel level, BlockPos pos) {
        BlockState plant = level.getBlockState(pos);
        if (!plant.is(Blocks.WHEAT) || !((CropBlock) Blocks.WHEAT).isMaxAge(plant)
                || FormationManager.at(level, pos.getCenter()).stream().noneMatch(JadeWheat::allows)) {
            return false;
        }
        return level.setBlockAndUpdate(pos, CTDHerbs.JADE_WHEAT.get().defaultBlockState());
    }

    private static boolean allows(ActiveFormation formation) {
        return formation.formation().effect() instanceof EternalSpringEffect
                && formation.powerLevel().compareTo(HerbSettings.JADE_WHEAT_LEVEL) >= 0;
    }
}
