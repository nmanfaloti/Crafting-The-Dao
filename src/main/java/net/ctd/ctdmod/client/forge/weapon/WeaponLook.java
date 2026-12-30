package net.ctd.ctdmod.client.forge.weapon;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.forge.weapon.WeaponRank;

/**
 * How a forged weapon looks.
 *
 * @param model what sculpts it, @param tint the colour of its energy, @param grip where the fist closes along it: the middle of its handle, @param size of the model,
 * @param burns the height from which it burns when it is tempered
 */
record WeaponLook(Supplier<Relique> model, int tint, float grip, float size, float burns) {
    /** Those of the forge, by the code of the weapon. */
    private static final Map<Integer, WeaponLook> FORGE = Map.of(
            SpiritWeaponItem.code(WeaponKind.SWORD, WeaponRank.MORTAL), new WeaponLook(PlainSword::new, 0xC8D0DC, -0.20f, 1, 0.03f),
            SpiritWeaponItem.code(WeaponKind.SPEAR, WeaponRank.MORTAL), new WeaponLook(PlainSpear::new, 0xE0D8C8, -0.21f, 1, 0.12f),
            SpiritWeaponItem.code(WeaponKind.GAUNTLETS, WeaponRank.MORTAL), new WeaponLook(PlainGauntlet::new, 0xD0D4DC, 0, 1, -0.34f),
            SpiritWeaponItem.code(WeaponKind.KATANA, WeaponRank.MORTAL), new WeaponLook(PlainKatana::new, 0xD4E0F0, -0.18f, 1, 0.03f),
            SpiritWeaponItem.code(WeaponKind.SCYTHE, WeaponRank.MORTAL), new WeaponLook(PlainScythe::new, 0xC8CCD8, -0.20f, 1, 0.70f),
            SpiritWeaponItem.code(WeaponKind.DAGGERS, WeaponRank.MORTAL), new WeaponLook(PlainDagger::new, 0xD8DCE4, -0.13f, 1, 0.03f),
            SpiritWeaponItem.code(WeaponKind.BOW, WeaponRank.MORTAL), new WeaponLook(() -> new PlainBow(-1), 0xE0D0B8, 0, 1, 0.12f),
            SpiritWeaponItem.code(WeaponKind.SWORD, WeaponRank.PRIMORDIAL), new WeaponLook(DemonSword::new, 0xFF3A2A, -0.20f, 0.8f, 0.05f));
    private static final Map<Integer, WeaponLook> ALL = new HashMap<>(FORGE);

    static {
        ALL.putAll(SectLooks.from(FORGE));
        ALL.putAll(FlyingSwords.looks());
    }

    static WeaponLook of(int code) {
        return code < 0 ? Scabbard.look(code) : ALL.get(code);
    }
}
