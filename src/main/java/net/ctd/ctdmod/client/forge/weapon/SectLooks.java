package net.ctd.ctdmod.client.forge.weapon;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.ctd.ctdmod.sect.weapon.SectWeapons;

/** How the weapons of the sects look. They are held as the Mortal one of their kind, or as a sword if there is none. */
final class SectLooks {
    private record Colours(int tint, Map<String, Supplier<Relique>> models) {
    }

    /** By sect, then by rank. */
    private static final Map<String, Colours> SECTS = Map.of(
            "mont_hua", ranks(0xF0A8BC, MountHuaSword::disciple, MountHuaSword::expert, MountHuaSword::master, MountHuaSword::leader),
            "wudang", ranks(0xA8C4E8, WudangSword::disciple, WudangSword::expert, WudangSword::master, WudangSword::leader),
            "taoistes", ranks(0xF0D070, TaoistSword::disciple, TaoistSword::expert, TaoistSword::master, TaoistSword::leader),
            "namgung", ranks(0x7AA8F0, NamgungSword::disciple, NamgungSword::expert, NamgungSword::master, NamgungSword::leader),
            "peng", ranks(0xF0A050, PengSabre::disciple, PengSabre::expert, PengSabre::master, PengSabre::leader),
            "yang", ranks(0xF07060, YangSpear::disciple, YangSpear::expert, YangSpear::master, YangSpear::leader),
            "tang", ranks(0x70D890, TangDagger::disciple, TangDagger::expert, TangDagger::master, TangDagger::leader),
            "shaolin", ranks(0xF0C060, ShaolinGauntlet::disciple, ShaolinGauntlet::expert, ShaolinGauntlet::master, ShaolinGauntlet::leader),
            "dongying", ranks(0xA8C4F4, DongyingKatana::disciple, DongyingKatana::expert, DongyingKatana::master, DongyingKatana::leader),
            "demon_celeste", new Colours(0xE03A3A, Map.of("disciple", HeavenlyDemonSword::disciple, "expert", HeavenlyDemonSword::expert, "master", HeavenlyDemonSword::master, "leader", HeavenlyDemonSword::leader, "reaper", MourningScythe::new)));

    private SectLooks() {
    }

    private static Colours ranks(int tint, Supplier<Relique> disciple, Supplier<Relique> expert, Supplier<Relique> master) {
        return new Colours(tint, Map.of("disciple", disciple, "expert", expert, "master", master));
    }

    private static Colours ranks(int tint, Supplier<Relique> disciple, Supplier<Relique> expert, Supplier<Relique> master, Supplier<Relique> leader) {
        return new Colours(tint, Map.of("disciple", disciple, "expert", expert, "master", master, "leader", leader));
    }

    /** What the blades of Dongying are put away in, by the code of the weapon. */
    static Map<Integer, WeaponLook> scabbards() {
        Map<String, Supplier<Relique>> models = Map.of("disciple", DongyingScabbard::disciple, "expert", DongyingScabbard::expert, "master", DongyingScabbard::master, "leader", DongyingScabbard::leader);
        Map<Integer, WeaponLook> all = new HashMap<>();
        for (SectWeapons.Make make : SectWeapons.MAKES) {
            if (make.kind() == WeaponKind.KATANA) {
                all.put(make.code(), new WeaponLook(models.get(make.rank()), SECTS.get(make.sect().getPath()).tint(), 0, 1, 0));
            }
        }
        return all;
    }

    /** By the code of the weapon, from those of the forge. */
    static Map<Integer, WeaponLook> from(Map<Integer, WeaponLook> forge) {
        Map<Integer, WeaponLook> all = new HashMap<>();
        for (SectWeapons.Make make : SectWeapons.MAKES) {
            Colours colours = SECTS.get(make.sect().getPath());
            WeaponLook held = forge.getOrDefault(SpiritWeaponItem.code(make.kind(), WeaponRank.MORTAL), forge.get(SpiritWeaponItem.code(WeaponKind.SWORD, WeaponRank.MORTAL)));
            all.put(make.code(), new WeaponLook(colours.models().get(make.rank()), colours.tint(), held.grip(), held.size(), held.burns()));
        }
        return all;
    }
}
