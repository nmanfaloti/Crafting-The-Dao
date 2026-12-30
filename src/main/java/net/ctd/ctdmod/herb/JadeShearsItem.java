package net.ctd.ctdmod.herb;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Jade Shears: cut a spirit herb without soiling its Qi, as iron and bare hands do. */
public class JadeShearsItem extends Item {
    /** Tools that keep an herb pure. */
    public static final TagKey<Item> CUTTERS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "herb_cutters"));

    public JadeShearsItem(Properties properties) {
        super(properties);
    }

    /** The herbs break at once, which wears no tool of the game out. */
    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity user) {
        if (!level.isClientSide() && state.getBlock() instanceof HerbBlock) {
            stack.hurtAndBreak(1, user, EquipmentSlot.MAINHAND);
        }
        return true;
    }
}
