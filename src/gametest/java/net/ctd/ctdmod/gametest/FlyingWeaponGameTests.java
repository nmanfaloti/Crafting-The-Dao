package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;
import static net.ctd.ctdmod.gametest.FlyingSwordGameTests.*;
import static net.ctd.ctdmod.gametest.LightningStepGameTests.set;
import static net.ctd.ctdmod.gametest.SkillGameTests.near;

import java.util.List;
import java.util.Map;

import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.SkillGesture;
import net.ctd.ctdmod.skill.Skills;
import net.ctd.ctdmod.skill.effect.FlyingSword;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.*;

/** Each weapon that flies does it as its file tells. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class FlyingWeaponGameTests {
    static final int LANE = -20;

    /** Of its JSON. */
    record Told(ItemStack item, String movement, float force, float posture, int again, float fast) { }

    static List<Told> all() {
        return List.of(new Told(iron(), "flying_sword", 0.7f, 8, 14, 1.4f),
                new Told(ForgeWeapons.MORTAL_KATANA.toStack(), "flying_katana", 0.8f, 10, 16, 1.5f),
                new Told(ForgeWeapons.MORTAL_SCYTHE.toStack(), "flying_scythe", 0.8f, 12, 20, 1.0f),
                new Told(ForgeWeapons.MORTAL_SPEAR.toStack(), "flying_spear", 0.9f, 10, 18, 1.9f),
                new Told(ForgeWeapons.MORTAL_DAGGERS.toStack(), "flying_daggers", 0.5f, 5, 10, 1.5f),
                new Told(ForgeWeapons.MORTAL_GAUNTLETS.toStack(), "flying_gauntlets", 0.4f, 12, 10, 1.4f));
    }

    /** What it does in a hand that does 1. */
    static float strength(ItemStack item) {
        float[] sum = {1};
        item.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> { if (attribute.equals(Attributes.ATTACK_DAMAGE)) sum[0] += (float) modifier.amount(); });
        return sum[0];
    }

    static String key(Component text) { return text.getContents() instanceof TranslatableContents told ? told.getKey() : text.getString(); }

    /** Thrown, it reaches them, then comes back on them as soon as it may, again and again: it never circles around them. */
    @GameTest(template = "empty", batch = "weapons")
    public static void eachOneStrikesAsItsFileTells(GameTestHelper h) {
        int lane = 0, swordSum = 0;
        for (Told told : all()) {
            ServerPlayer p = holder(h, LANE + lane++, 0, told.item());
            Husk husk = husk(h, p, 0, 9);
            check(h, SkillCaster.of(p).cast(0, 0), told.movement());
            check(h, SkillCaster.of(p).cue().movement().equals(told.movement()), "its own gesture: " + SkillCaster.of(p).cue().movement());
            LightningStepGameTests.ticks(p, THROWN);
            check(h, isAway(p) && swords(p).size() == 1, told.movement() + " leaves with the others");
            check(h, untilHurt(p, husk, 16) > 0, told.movement() + " reaches them");
            check(h, near(200 - husk.getHealth(), told.force() * strength(told.item())), told.movement() + ": " + (200 - husk.getHealth()) + " of " + strength(told.item()));
            float left = husk.getHealth();
            fly(p, told.again() - 1);
            check(h, husk.getHealth() == left, told.movement() + ": not again so soon");
            StringBuilder waits = new StringBuilder();
            double most = 0;
            int sum = told.again() - 1;
            for (int i = 0; i < 4; i++) {
                int wait = untilHurt(p, husk, 45);
                waits.append(wait).append(' ');
                check(h, wait > 0, told.movement() + " comes back, after " + waits);
                sum += wait;
            }
            // four passes; the pairs come back sooner than the sword
            boolean pair = told.again() == 10;
            check(h, !pair || sum < swordSum, told.movement() + ": " + sum + " ticks, " + swordSum + " for the sword");
            swordSum = told.movement().equals("flying_sword") ? sum : swordSum;
            for (int i = 0; i < 20; i++) {
                var before = swords(p).getFirst().position();
                fly(p, 1);
                most = Math.max(most, swords(p).getFirst().position().distanceTo(before));
            }
            check(h, most <= told.fast() + 0.01, told.movement() + ", at most " + most);
            net.ctd.ctdmod.CTDMod.LOGGER.info("FLYING {} waits {} fastest {}", told.movement(), waits, most);
            press(h, p, CALLED);
            fly(p, 30);
            check(h, !isAway(p) && ItemStack.isSameItem(p.getMainHandItem(), told.item()), told.movement() + " in the hand");
        }
        h.succeed();
    }

    /** One beside another: only the wheel touches both, and not through a wall. */
    @GameTest(template = "empty", batch = "weapons")
    public static void theWheelIsWide(GameTestHelper h) {
        int lane = 6;
        for (Told told : all()) {
            boolean wheel = told.movement().equals("flying_scythe");
            ServerPlayer p = holder(h, LANE + lane++, 0, told.item());
            Husk ahead = husk(h, p, 0, 8), beside = husk(h, p, 1.5, 8), far = husk(h, p, -2.4, 8);
            press(h, p, THROWN);
            check(h, untilHurt(p, ahead, 16) > 0, told.movement());
            fly(p, 2);
            check(h, beside.getHealth() < 200 == wheel, told.movement() + " touches the one beside: " + beside.getHealth());
            check(h, far.getHealth() == 200, told.movement() + " does not touch the far one");
            if (wheel) {
                for (int i = 0; i < 40; i++) fly(p, 1);
                BlockPos wall = p.blockPosition().offset(1, 0, 0);
                for (int z = -2; z <= 14; z++) for (int y = 0; y < 5; y++) set(h, wall.offset(0, y, z), Blocks.STONE.defaultBlockState());
                beside.moveTo(p.getX() + 1.8, p.getY(), p.getZ() + 8);
                beside.setHealth(200);
                float before = ahead.getHealth();
                for (int i = 0; i < 60; i++) { p.setHealth(p.getMaxHealth()); fly(p, 1); }
                check(h, ahead.getHealth() < before, "it still goes through the first one");
                check(h, beside.getHealth() == 200, "nobody is touched behind the wall: " + beside.getHealth());
            }
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "weapons")
    public static void whatDoesNotFlyIsTold(GameTestHelper h) {
        ServerPlayer p = holder(h, LANE, 0, ItemStack.EMPTY);
        SkillEffect effect = Skills.get(h.getLevel().registryAccess(), SWORD).orElseThrow().effect();
        for (Map.Entry<Item, String> refused : Map.of(ForgeWeapons.MORTAL_BOW.get(), "message.ctdmod.skill.no_flight", Items.IRON_PICKAXE, "message.ctdmod.skill.weapon",
                Items.AIR, "message.ctdmod.skill.weapon").entrySet()) {
            p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(refused.getKey()));
            check(h, SkillCaster.of(p).refusal(0).filter(SkillCaster.Refusal.WEAPON::equals).isPresent(), "refused: " + refused.getKey());
            check(h, key(effect.lack(p)).equals(refused.getValue()), refused.getKey() + ": " + key(effect.lack(p)));
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "weapons")
    public static void theScreenTellsTheOneInHand(GameTestHelper h) {
        ServerPlayer p = holder(h, LANE, 0, ItemStack.EMPTY);
        SkillEffect effect = Skills.get(h.getLevel().registryAccess(), SWORD).orElseThrow().effect();
        Component sword = pass(effect, p);
        for (Told told : all()) {
            p.setItemInHand(InteractionHand.MAIN_HAND, told.item());
            check(h, pass(effect, p).equals(SkillEffect.Fact.of("guided_sword", "pass", told.force() * 100, told.posture()).value()), told.movement() + ": " + pass(effect, p));
            check(h, pass(effect, p).equals(sword) == told.movement().equals("flying_sword"), "nothing in hand: the sword");
        }
        h.succeed();
    }

    private static Component pass(SkillEffect effect, ServerPlayer reader) {
        return effect.facts(reader, 1, 1).stream().filter(fact -> key(fact.name()).endsWith("pass")).findFirst().orElseThrow().value();
    }

    /** Another weapon in hand does not change the one that flies, and those of Qi are like it. */
    @GameTest(template = "empty", batch = "weapons")
    public static void itKeepsItsOwnWay(GameTestHelper h) {
        ItemStack spear = ForgeWeapons.MORTAL_SPEAR.toStack();
        ServerPlayer p = holder(h, LANE + 12, 350, spear);
        press(h, p, THROWN);
        check(h, swords(p).size() == 3 && swords(p).stream().filter(FlyingSword::isOfQi).count() == 2, "three of them");
        check(h, swords(p).stream().allMatch(s -> ItemStack.isSameItem(s.item(), spear) && s.weapon().flight().fast() == 1.9f), "all like the spear");
        p.getInventory().selected = 1;
        p.getInventory().setItem(1, ForgeWeapons.MORTAL_SCYTHE.toStack());
        fly(p, 2);
        press(h, p, CALLED);
        fly(p, 30);
        check(h, !isAway(p), "back");
        p.getInventory().selected = 0;
        net.ctd.ctdmod.skill.SkillKnowledge.set(p, new net.ctd.ctdmod.skill.PlayerSkills(Map.of(SWORD, 0), List.of(java.util.Optional.of(SWORD))));
        fly(p, 5);
        Husk husk = husk(h, p, 0, 8);
        press(h, p, THROWN);
        p.getInventory().selected = 1;
        check(h, untilHurt(p, husk, 14) > 0, "touched");
        check(h, near(200 - husk.getHealth(), 0.9f * strength(spear)), "by a spear: " + (200 - husk.getHealth()));
        h.succeed();
    }

    /** All are thrown in the time of the skill. */
    @GameTest(template = "empty", batch = "weapons")
    public static void theirGesturesLastTheSame(GameTestHelper h) {
        SkillGesture usual = Skills.get(h.getLevel().registryAccess(), SWORD).orElseThrow().gesture();
        for (Told told : all()) {
            var json = movement(h, SkillGesture.STYLE, told.movement());
            check(h, Math.abs(json.get("rest").getAsFloat() * 20 - usual.length()) < 0.5f, told.movement() + " ends");
        }
        h.succeed();
    }
}
