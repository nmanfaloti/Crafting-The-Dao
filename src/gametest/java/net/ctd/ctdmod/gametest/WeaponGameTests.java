package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.forge.ForgeElement;
import net.ctd.ctdmod.forge.weapon.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;

/** The forged weapons and the styles they fight in. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class WeaponGameTests {
    static void check(GameTestHelper h, boolean ok, String what) { if (!ok) h.fail(what); }

    static ServerPlayer fighter(GameTestHelper h) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        Vec3 v = h.absoluteVec(new Vec3(4.5, 2, 4.5));
        p.moveTo(v.x, v.y, v.z, 0, 0);
        return p;
    }

    static Husk husk(GameTestHelper h, ServerPlayer from, double ahead) {
        Husk husk = new Husk(EntityType.HUSK, h.getLevel());
        husk.moveTo(from.position().add(0, 0, ahead));
        husk.setNoAi(true);
        h.getLevel().addFreshEntity(husk);
        return husk;
    }

    @GameTest(template = "empty")
    public static void noWeaponHasAPowerYet(GameTestHelper h) {
        check(h, ForgeWeapons.ALL.stream().map(i -> i.getId().getPath()).toList()
                .equals(java.util.List.of("mortal_sword", "mortal_spear", "mortal_gauntlets", "mortal_katana", "mortal_scythe", "mortal_daggers", "mortal_bow", "primordial_sword")), "the weapons");
        for (var item : ForgeWeapons.ALL) check(h, WeaponPowers.of(item.get().code()).isEmpty(), "power of " + item.getId());
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void swordsFightInTheSwordStyle(GameTestHelper h) {
        for (var item : ForgeWeapons.ALL) {
            boolean sword = CombatStyles.of(item.get().getDefaultInstance()).filter(CombatStyles.SWORD::equals).isPresent();
            check(h, sword == (item.get().kind() == WeaponKind.SWORD), "style of " + item.getId());
        }
        for (Item item : new Item[] {Items.WOODEN_SWORD, Items.NETHERITE_SWORD, Items.IRON_AXE}) check(h, CombatStyles.of(new ItemStack(item)).isPresent(), "style of " + item);
        check(h, CombatStyles.of(new ItemStack(Items.STICK)).isEmpty() && CombatStyles.of(ItemStack.EMPTY).isEmpty(), "no style");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void powerHurtsAheadOnly(GameTestHelper h) {
        ServerPlayer p = fighter(h);
        SpiritWeaponItem sword = (SpiritWeaponItem) ForgeWeapons.ALL.stream().map(i -> i.get()).filter(i -> i.kind() == WeaponKind.SWORD && i.rank() == WeaponRank.MORTAL).findFirst().orElseThrow();
        p.setItemInHand(InteractionHand.MAIN_HAND, sword.getDefaultInstance());
        Power power = Power.line(5, 1, 1.6f);
        Husk ahead = husk(h, p, 2.5), behind = husk(h, p, -2.5);
        check(h, WeaponPowers.cast(p, sword, power), "cast");
        check(h, !WeaponPowers.cast(p, sword, power), "not twice at once");
        h.runAfterDelay(WeaponRank.MORTAL.strikeTick() + 10, () -> {
            check(h, ahead.getHealth() < ahead.getMaxHealth(), "ahead is hurt");
            check(h, behind.getHealth() == behind.getMaxHealth(), "behind is not");
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void elementMarksWhatIsHurt(GameTestHelper h) {
        ServerPlayer p = fighter(h);
        SpiritWeaponItem sword = (SpiritWeaponItem) ForgeWeapons.ALL.get(0).get();
        p.setItemInHand(InteractionHand.MAIN_HAND, sword.forged(ForgeElement.WATER, 0));
        Husk target = husk(h, p, 2);
        target.hurt(h.getLevel().damageSources().playerAttack(p), 1);
        check(h, target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "Water slows");
        h.succeed();
    }
}
