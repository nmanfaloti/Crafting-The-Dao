package net.ctd.ctdmod.sect.weapon;

import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.ctd.ctdmod.sect.Sect;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A weapon of a sect: a Mortal one, that tells whose it is. */
public final class SectWeaponItem extends SpiritWeaponItem {
    private final SectWeapons.Make make;

    SectWeaponItem(SectWeapons.Make make, Properties properties) {
        super(make.kind(), WeaponRank.MORTAL, make.damage(), make.make(), properties);
        this.make = make;
    }

    public SectWeapons.Make make() {
        return make;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("weapon.ctdmod.of", Component.translatable("weapon.ctdmod." + kind().id() + "." + make.sect().getPath()), Sect.title(make.sect(), make.rank()));
    }
}
