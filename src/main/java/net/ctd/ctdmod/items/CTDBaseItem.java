package net.ctd.ctdmod.items;

import net.minecraft.world.item.ItemStack;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

import javax.annotation.Nullable;

public class CTDBaseItem extends Item {
    public CTDBaseItem(Properties properties) {
        super(properties);
    }

    @Nullable
    public ResourceLocation getRegisteryName() {
        var id = BuiltInRegistries.ITEM.getKey(this);
        return id != BuiltInRegistries.ITEM.getDefaultKey() ? id : null;
    }

    /** The forms it takes in its creative tab. */
    public Stream<ItemStack> shown() {
        return Stream.of(new ItemStack(this));
    }

    @Override
    public String toString(){
        String regName = this.getRegisteryName() != null ? this.getRegisteryName().getPath() : "unregistered";
        return this.getClass().getSimpleName() + "[" + regName + "]";
    }
}
