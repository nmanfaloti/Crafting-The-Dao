package net.ctd.ctdmod.client.forge.weapon;

import java.util.Map;
import java.util.function.Supplier;

import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.forge.weapon.WeaponRank;

/**
 * How a forged weapon looks.
 *
 * @param model what sculpts it, @param tint the colour of its energy, @param grip where the fist closes along it: the middle of its handle, @param size of the model
 */
record WeaponLook(Supplier<Relique> model, int tint, float grip, float size) {
    /** By the code of the weapon. */
    private static final Map<Integer, WeaponLook> ALL = Map.of(
            SpiritWeaponItem.code(WeaponKind.SWORD, WeaponRank.MORTAL), new WeaponLook(PlainSword::new, 0xC8D0DC, -0.20f, 1),
            SpiritWeaponItem.code(WeaponKind.SPEAR, WeaponRank.MORTAL), new WeaponLook(PlainSpear::new, 0xE0D8C8, -0.21f, 1),
            SpiritWeaponItem.code(WeaponKind.GAUNTLETS, WeaponRank.MORTAL), new WeaponLook(PlainGauntlet::new, 0xD0D4DC, 0, 1),
            SpiritWeaponItem.code(WeaponKind.SWORD, WeaponRank.PRIMORDIAL), new WeaponLook(DemonSword::new, 0xFF3A2A, -0.20f, 0.8f));

    static WeaponLook of(int code) {
        return ALL.get(code);
    }
}
