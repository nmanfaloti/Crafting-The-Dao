package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;
import static net.ctd.ctdmod.gametest.LightningStepGameTests.*;
import static net.ctd.ctdmod.gametest.SkillGameTests.near;
import static net.ctd.ctdmod.gametest.SkillGameTests.qi;

import java.util.*;

import net.ctd.ctdmod.combat.*;
import net.ctd.ctdmod.data.*;
import net.ctd.ctdmod.skill.*;
import net.ctd.ctdmod.skill.effect.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.*;

/** The sword that flies where its owner looks. Its item never leaves the inventory. Time is counted by hand. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class FlyingSwordGameTests {
    static final ResourceLocation SWORD = ResourceLocation.fromNamespaceAndPath("ctdmod", "guided_flying_sword");
    /** Of its JSON. */
    static final int THROWN = 4, CALLED = 2, AGAIN = 14, FALLEN = 10;
    static final float FORCE = 0.7f, DRAIN = 0.015f, COST = 0.04f;
    /** What an iron sword adds to a hand that does 1. */
    static final float IRON = 6;

    static ServerPlayer holder(GameTestHelper h, int lane, int uses, ItemStack held) {
        ServerPlayer p = onLane(h, 20 + lane, 0);
        SkillKnowledge.set(p, new PlayerSkills(Map.of(SWORD, uses), List.of(Optional.of(SWORD))));
        p.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(1);
        p.setItemInHand(InteractionHand.MAIN_HAND, held);
        Fighter.of(p).tick(true);
        look(p, 0, 0);
        return p;
    }

    static ItemStack iron() { return new ItemStack(Items.IRON_SWORD); }

    static void look(ServerPlayer p, float yaw, float pitch) {
        p.setYRot(yaw); p.setYHeadRot(yaw); p.setXRot(pitch);
        p.yRotO = yaw; p.yHeadRotO = yaw; p.xRotO = pitch;
    }

    static void press(GameTestHelper h, ServerPlayer p, int n) {
        check(h, SkillCaster.of(p).cast(0, 0), "cast: " + SkillCaster.of(p).refusal(0));
        LightningStepGameTests.ticks(p, n);
    }

    static void fly(ServerPlayer p, int n) { for (int i = 0; i < n; i++) { Fighter.of(p).tick(true); SkillCaster.of(p).tick(); SwordFlight.tick(p); } }

    static List<FlyingSword> swords(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(FlyingSword.class, p.getBoundingBox().inflate(40, 90, 40), s -> s.owner() == p.getId());
    }

    static Husk husk(GameTestHelper h, ServerPlayer p, double x, double z) {
        Husk husk = mob(h, EntityType.HUSK, p, x, z);
        husk.getAttribute(Attributes.ARMOR).setBaseValue(0);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        husk.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        husk.setHealth(200);
        return husk;
    }

    /** Flies until someone is hurt. Tells after how many ticks, or -1. */
    static int untilHurt(ServerPlayer p, LivingEntity target, int most) {
        float before = target.getHealth();
        for (int i = 1; i <= most; i++) { fly(p, 1); if (target.getHealth() < before) return i; }
        return -1;
    }

    static boolean isAway(ServerPlayer p) { return LockedSlot.of(p) != LockedSlot.NONE; }

    static long count(ServerPlayer p, Item item) { return p.getInventory().countItem(item) + (p.containerMenu.getCarried().is(item) ? 1 : 0); }

    @GameTest(template = "empty")
    public static void itFliesThroughAndComesBack(GameTestHelper h) {
        ServerPlayer p = holder(h, 0, 0, ItemStack.EMPTY);
        check(h, SkillCaster.of(p).refusal(0).equals(Optional.of(SkillCaster.Refusal.WEAPON)), "needs a sword");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_PICKAXE));
        check(h, SkillCaster.of(p).refusal(0).equals(Optional.of(SkillCaster.Refusal.WEAPON)), "a pickaxe is none");
        p.setItemInHand(InteractionHand.MAIN_HAND, iron());
        Husk husk = husk(h, p, 0, 7);
        press(h, p, THROWN - 1);
        check(h, !isAway(p), "not yet");
        LightningStepGameTests.ticks(p, 1);
        check(h, near(qi(p), ALL * (1 - COST)), "Qi: " + qi(p));
        check(h, isAway(p) && p.getMainHandItem().isEmpty() && p.getInventory().getItem(p.getInventory().selected).is(Items.IRON_SWORD), "away to the eye only");
        check(h, swords(p).size() == 1 && swords(p).getFirst().item().is(Items.IRON_SWORD), "it is seen");
        fly(p, 2);
        check(h, !SkillCaster.of(p).isCasting(), "free to do something else");
        check(h, untilHurt(p, husk, 12) > 0, "it reaches them");
        check(h, near(200 - husk.getHealth(), FORCE * IRON), "seven tenths of the weapon: " + (200 - husk.getHealth()));
        check(h, husk.getLastHurtByMob() == p, "it strikes for its owner");
        check(h, SkillKnowledge.of(p).uses(SWORD) == 1, "it served");
        float left = husk.getHealth();
        fly(p, AGAIN - 1);
        check(h, husk.getHealth() == left, "not again so soon");
        check(h, untilHurt(p, husk, 40) > 0, "then again");
        check(h, SkillKnowledge.of(p).uses(SWORD) == 1, "served once");
        float qi = qi(p);
        press(h, p, CALLED);
        check(h, qi(p) == qi, "calling is free");
        check(h, swords(p).getFirst().state() == FlyingSword.State.CALLED, "called");
        fly(p, 30);
        check(h, !isAway(p) && swords(p).isEmpty() && p.getMainHandItem().is(Items.IRON_SWORD), "in the hand");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void itStrikesOnItsWayBack(GameTestHelper h) {
        ServerPlayer p = holder(h, 1, 0, iron());
        press(h, p, THROWN);
        fly(p, 12);
        double far = swords(p).getFirst().getZ() - p.getZ();
        check(h, far > 8, "far ahead: " + far);
        Husk husk = husk(h, p, 0, 5);
        press(h, p, CALLED);
        check(h, untilHurt(p, husk, 20) > 0, "crossed");
        fly(p, 20);
        check(h, !isAway(p) && near(200 - husk.getHealth(), FORCE * IRON), "once: " + (200 - husk.getHealth()));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void itFollowsTheEyes(GameTestHelper h) {
        ServerPlayer p = holder(h, 2, 0, iron());
        Husk left = husk(h, p, 3, 7), right = husk(h, p, -3, 7);
        look(p, -23, 0);
        press(h, p, THROWN);
        check(h, untilHurt(p, left, 15) > 0, "left");
        check(h, right.getHealth() == 200, "only there");
        look(p, 23, 0);
        check(h, untilHurt(p, right, 40) > 0, "then right");
        Vec3 before = swords(p).getFirst().position();
        fly(p, 1);
        double step = swords(p).getFirst().position().distanceTo(before);
        check(h, step >= 0.45 && step <= 1.45, "never stops, never leaps: " + step);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void enchantmentsAndWearAreThoseOfTheSword(GameTestHelper h) {
        ItemStack sword = iron();
        var all = h.getLevel().registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        sword.enchant(all.getHolderOrThrow(Enchantments.SHARPNESS), 5);
        sword.enchant(all.getHolderOrThrow(Enchantments.FIRE_ASPECT), 1);
        ServerPlayer p = holder(h, 3, 0, sword);
        Husk husk = husk(h, p, 0, 7);
        press(h, p, THROWN);
        p.getInventory().selected = 1;
        p.getInventory().setItem(1, new ItemStack(Items.WOODEN_AXE));
        p.setOnGround(true);
        double hand = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        check(h, untilHurt(p, husk, 12) > 0, "touched");
        check(h, near(200 - husk.getHealth(), FORCE * (IRON + 3)), "sharp, whatever is in hand: " + (200 - husk.getHealth()));
        check(h, husk.isOnFire(), "it burns");
        check(h, sword.getDamageValue() == 1 && p.getInventory().getItem(1).getDamageValue() == 0, "it wears, not the axe: " + sword.getDamageValue());
        check(h, p.getInventory().selected == 1 && p.getMainHandItem().is(Items.WOODEN_AXE) && isAway(p), "still the axe in hand");
        double now = p.getAttributeValue(Attributes.ATTACK_DAMAGE);
        check(h, now == 7 || now == hand, "the strength of the axe: " + hand + " " + now);
        sword.setDamageValue(sword.getMaxDamage() - 1);
        for (int i = 0; i < 60 && isAway(p); i++) fly(p, 1);
        check(h, !isAway(p) && swords(p).isEmpty() && p.getInventory().getItem(0).isEmpty() && p.getInventory().getItem(1).is(Items.WOODEN_AXE), "worn out, it is gone, and only it");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void nothingMovesItFromItsPlace(GameTestHelper h) {
        ServerPlayer p = holder(h, 4, 0, iron());
        p.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
        press(h, p, THROWN);
        var menu = p.inventoryMenu;
        int place = 36;
        menu.clicked(place, 0, ClickType.PICKUP, p);
        check(h, menu.getCarried().isEmpty(), "not taken");
        menu.clicked(place, 0, ClickType.QUICK_MOVE, p);
        menu.clicked(place, 1, ClickType.THROW, p);
        menu.clicked(20, 0, ClickType.SWAP, p);
        menu.clicked(place, 3, ClickType.SWAP, p);
        menu.clicked(place, 40, ClickType.SWAP, p);
        check(h, p.getInventory().getItem(0).is(Items.IRON_SWORD) && isAway(p), "it is still there");
        check(h, !p.drop(true) && count(p, Items.IRON_SWORD) == 1, "not dropped");
        p.connection.handlePlayerAction(new net.minecraft.network.protocol.game.ServerboundPlayerActionPacket(
                net.minecraft.network.protocol.game.ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND, BlockPos.ZERO, net.minecraft.core.Direction.DOWN));
        check(h, p.getOffhandItem().is(Items.TORCH) && p.getInventory().getItem(0).is(Items.IRON_SWORD), "hands not swapped");
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.APPLE));
        check(h, p.getInventory().getItem(0).is(Items.IRON_SWORD) && count(p, Items.APPLE) == 1, "what is put in this hand goes beside");
        p.getInventory().add(new ItemStack(Items.DIRT));
        check(h, p.getInventory().getItem(0).is(Items.IRON_SWORD) && count(p, Items.DIRT) == 1, "what is picked up too");
        // something else that takes it, as a command would
        ItemStack taken = p.getInventory().removeItemNoUpdate(0);
        fly(p, 1);
        check(h, !isAway(p) && swords(p).isEmpty() && count(p, Items.IRON_SWORD) == 0 && taken.is(Items.IRON_SWORD), "no second one");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void deathLeavesOneSword(GameTestHelper h) {
        ServerPlayer p = holder(h, 5, 0, iron());
        press(h, p, THROWN);
        fly(p, 5);
        p.hurt(p.damageSources().genericKill(), Float.MAX_VALUE);
        check(h, p.isDeadOrDying() && !isAway(p) && swords(p).isEmpty(), "back first");
        long fallen = h.getLevel().getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(6), i -> i.getItem().is(Items.IRON_SWORD)).size();
        check(h, fallen + count(p, Items.IRON_SWORD) == 1, "one sword: " + fallen + " " + count(p, Items.IRON_SWORD));
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void withoutQiOrTooFarItReturns(GameTestHelper h) {
        ServerPlayer p = holder(h, 6, 0, iron());
        // upwards, where there is nothing, and where the world is loaded
        look(p, 0, -80);
        press(h, p, THROWN);
        fly(p, 20);
        check(h, near(qi(p) / ALL, 1 - COST - DRAIN), "each second: " + qi(p));
        p.setData(CTDAttachments.CULTIVATION, new CultivationData(ALL * DRAIN * 1.5f, ALL, FOUNDATION));
        fly(p, 20);
        check(h, isAway(p) && swords(p).getFirst().state() == FlyingSword.State.FLIES, "enough for one more");
        fly(p, 20);
        check(h, qi(p) > 0 && swords(p).stream().noneMatch(s -> s.state() == FlyingSword.State.FLIES), "no more Qi");
        fly(p, 20);
        check(h, !isAway(p), "in the hand");
        p.setData(CTDAttachments.CULTIVATION, new CultivationData(ALL, ALL, FOUNDATION));
        press(h, p, THROWN);
        for (int i = 0; i < 60; i++) {
            fly(p, 1);
            check(h, swords(p).getFirst().distanceTo(p) < 30 && swords(p).getFirst().state() == FlyingSword.State.FLIES, "it turns before the end: " + swords(p).getFirst().distanceTo(p));
        }
        p.moveTo(p.getX(), p.getY() - 40, p.getZ());
        fly(p, 1);
        check(h, swords(p).getFirst().state() == FlyingSword.State.RETURNS, "its owner is too far");
        fly(p, 40);
        check(h, !isAway(p) && swords(p).isEmpty(), "it caught them up");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void wallsStopIt(GameTestHelper h) {
        ServerPlayer p = holder(h, 7, 0, iron());
        BlockPos start = p.blockPosition();
        for (int x = -5; x <= 5; x++) for (int y = 0; y <= 6; y++) set(h, start.offset(x, y, 6), Blocks.STONE.defaultBlockState());
        Husk behind = husk(h, p, 0, 7.2);
        press(h, p, THROWN);
        for (int i = 0; i < 60; i++) {
            fly(p, 1);
            check(h, swords(p).getFirst().getZ() < start.getZ() + 6, "before the wall, tick " + i);
        }
        check(h, behind.getHealth() == 200, "nobody is touched through it");
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void swordsOfQiComeWithMastery(GameTestHelper h) {
        ServerPlayer p = holder(h, 8, 75, iron());
        press(h, p, THROWN);
        check(h, swords(p).size() == 2 && swords(p).stream().filter(FlyingSword::isOfQi).count() == 1, "a second one: " + swords(p).size());
        fly(p, 2);
        press(h, p, CALLED);
        fly(p, 20);
        check(h, swords(p).isEmpty() && !isAway(p), "both are back");
        SkillKnowledge.set(p, new PlayerSkills(Map.of(SWORD, 350), List.of(Optional.of(SWORD))));
        press(h, p, THROWN);
        check(h, swords(p).size() == 3, "a third one");
        Husk husk = husk(h, p, 0, 8);
        fly(p, 12);
        float hurt = 200 - husk.getHealth();
        check(h, near(hurt, FORCE * IRON * 2), "the one of iron, and half as much from each of those of Qi: " + hurt);
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void deflectedItFalls(GameTestHelper h) {
        ServerPlayer p = holder(h, 9, 0, iron());
        ServerPlayer q = CombatGameTests.player(h);
        q.moveTo(p.getX(), p.getY(), p.getZ() + 6, 180, 0);
        q.setYHeadRot(180);
        q.setOnGround(true);
        unprotected(q);
        Fighter f = Fighter.of(q);
        f.tick(true);
        press(h, p, THROWN);
        float whole = q.getHealth();
        while (swords(p).getFirst().getZ() < q.getZ() - 2.2) fly(p, 1);
        f.press(CombatInput.GUARD);
        CombatGameTests.ticks(f, 1);
        fly(p, 3);
        FlyingSword sword = swords(p).getFirst();
        check(h, sword.state() == FlyingSword.State.FALLS, "it falls: " + sword.state());
        check(h, q.getHealth() == whole, "nobody hurt");
        check(h, isAway(p), "not back yet");
        double y = sword.getY();
        fly(p, 5);
        check(h, sword.getY() < y, "to the ground");
        f.press(CombatInput.UNGUARD);
        fly(p, FALLEN);
        check(h, sword.state() == FlyingSword.State.RETURNS, "then it comes back");
        fly(p, 20);
        check(h, !isAway(p) && q.getHealth() == whole, "in the hand, and it struck nobody");
        h.succeed();
    }

    /** The dome of a shield is a wall for it, from outside. */
    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void aShieldStopsIt(GameTestHelper h) {
        FormationScene.play(h, "sword", s -> {
            ServerPlayer owner = s.player("owner", net.ctd.ctdmod.formation.FormationLevel.GRANDMASTER, new BlockPos(5, 2, 4));
            ServerPlayer p = s.player("sword", net.ctd.ctdmod.formation.FormationLevel.GRANDMASTER, new BlockPos(4, 2, -8));
            p.setData(CTDAttachments.CULTIVATION, new CultivationData(ALL, ALL, FOUNDATION));
            SkillKnowledge.set(p, new PlayerSkills(Map.of(SWORD, 0), List.of(Optional.of(SWORD))));
            p.setOnGround(true);
            look(p, 0, 0);
            Husk inside = s.mob(EntityType.HUSK, new BlockPos(4, 2, 2));
            for (ItemStack thrown : List.of(iron(), net.ctd.ctdmod.forge.weapon.ForgeWeapons.MORTAL_SCYTHE.toStack())) for (boolean shield : new boolean[] {true, false}) {
                p.setItemInHand(InteractionHand.MAIN_HAND, thrown);
                inside.setHealth(inside.getMaxHealth());
                inside.invulnerableTime = 0;
                if (shield) s.run(owner, FormationScene.formation("celestial_shield"), new BlockPos(4, 2, 4), 3); else s.clear();
                Fighter.of(p).tick(true);
                press(h, p, THROWN);
                float before = inside.getHealth();
                double[] near = {Double.MAX_VALUE};
                for (int i = 0; i < 40; i++) { fly(p, 1); near[0] = Math.min(near[0], swords(p).getFirst().distanceTo(inside)); }
                check(h, inside.getHealth() == before == shield, thrown + ", shield " + shield + ": hurt " + (before - inside.getHealth()) + ", as near as " + near[0]);
                press(h, p, CALLED);
                fly(p, 30);
                check(h, !isAway(p), "in the hand");
            }
        });
    }
}
