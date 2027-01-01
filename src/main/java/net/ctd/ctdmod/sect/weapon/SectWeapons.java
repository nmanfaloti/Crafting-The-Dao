package net.ctd.ctdmod.sect.weapon;

import java.util.ArrayList;
import java.util.List;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The weapons the sects forge for their members, one for each rank. Who holds which is told by the {@link net.ctd.ctdmod.sect.Sect}.
 * A new one is a line here, its look on the client, its picture and its place in the tag of its combat style.
 */
public final class SectWeapons {
    /** What a sword of each rank hurts: a little more than that of someone who wanders, 7. */
    private static final float DISCIPLE = 7, EXPERT = 8, MASTER = 9, LEADER = 9;

    /**
     * One of them, known before the items are made.
     *
     * @param sect who forges it, @param rank who holds it there, @param damage of a sword of that rank
     * @param make which one it is among the weapons of its kind: see {@link SpiritWeaponItem#code(WeaponKind, WeaponRank, int)}
     */
    public record Make(ResourceLocation sect, String rank, WeaponKind kind, float damage, int make) {
        public String id() {
            return sect.getPath() + "_" + rank + "_" + kind.id();
        }

        public int code() {
            return SpiritWeaponItem.code(kind, WeaponRank.MORTAL, make);
        }
    }

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CTDMod.MODID);

    /** The rank of the chiefs, who have a weapon of their own. */
    private static final String LEADERS = "leader";

    /** Sect by sect, from the disciple to the master, then those of the chiefs. A new one goes at the end: the code of a weapon is its place. */
    public static final List<Make> MAKES = new ArrayList<>();
    public static final List<DeferredItem<SectWeaponItem>> ALL = new ArrayList<>();

    /** That of the elder of the Mourning Crescent, at the Heavenly Demon. */
    public static final Make REAPER;

    static {
        ranks("mont_hua", WeaponKind.SWORD);
        ranks("wudang", WeaponKind.SWORD);
        ranks("taoistes", WeaponKind.SWORD);
        ranks("namgung", WeaponKind.SWORD);
        ranks("peng", WeaponKind.SABRE);
        ranks("yang", WeaponKind.SPEAR);
        ranks("tang", WeaponKind.DAGGERS);
        ranks("shaolin", WeaponKind.GAUNTLETS);
        ranks("demon_celeste", WeaponKind.SWORD);
        REAPER = weapon("demon_celeste", "reaper", WeaponKind.SCYTHE, MASTER);
        ranks("dongying", WeaponKind.KATANA);
        weapon("mont_hua", LEADERS, WeaponKind.SWORD, LEADER);
        weapon("peng", LEADERS, WeaponKind.SABRE, LEADER);
        weapon("shaolin", LEADERS, WeaponKind.GAUNTLETS, LEADER);
        weapon("yang", LEADERS, WeaponKind.SPEAR, LEADER);
        weapon("wudang", LEADERS, WeaponKind.SWORD, LEADER);
        weapon("tang", LEADERS, WeaponKind.DAGGERS, LEADER);
        weapon("taoistes", LEADERS, WeaponKind.SWORD, LEADER);
        weapon("namgung", LEADERS, WeaponKind.SWORD, LEADER);
        weapon("dongying", LEADERS, WeaponKind.KATANA, LEADER);
        weapon("demon_celeste", LEADERS, WeaponKind.SWORD, LEADER);
    }

    private SectWeapons() {
    }

    private static void ranks(String sect, WeaponKind kind) {
        weapon(sect, "disciple", kind, DISCIPLE);
        weapon(sect, "expert", kind, EXPERT);
        weapon(sect, "master", kind, MASTER);
    }

    private static Make weapon(String sect, String rank, WeaponKind kind, float damage) {
        // 0 is for the weapons of the forge
        Make make = new Make(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, sect), rank, kind, damage, MAKES.size() + 1);
        MAKES.add(make);
        ALL.add(ITEMS.registerItem(make.id(), properties -> new SectWeaponItem(make, properties), new Item.Properties()));
        return make;
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
    }
}
