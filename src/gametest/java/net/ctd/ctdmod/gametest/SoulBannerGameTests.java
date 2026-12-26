package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.*;
import static net.ctd.ctdmod.gametest.FlyingSwordGameTests.husk;
import static net.ctd.ctdmod.gametest.FlyingSwordGameTests.look;
import static net.ctd.ctdmod.gametest.LightningStepGameTests.*;
import static net.ctd.ctdmod.gametest.SkillGameTests.near;
import static net.ctd.ctdmod.gametest.SkillGameTests.qi;

import java.util.*;

import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.data.*;
import net.ctd.ctdmod.skill.*;
import net.ctd.ctdmod.skill.effect.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.gametest.*;

/** The banner that keeps the souls of monsters, and lets them go. Time is counted by hand. In a batch of its own: souls look for enemies far around. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class SoulBannerGameTests {
    static final ResourceLocation SKILL = ResourceLocation.fromNamespaceAndPath("ctdmod", "soul_banner");
    static final ResourceLocation HUSK = ResourceLocation.withDefaultNamespace("husk"), ZOMBIE = ResourceLocation.withDefaultNamespace("zombie");
    /** Of its JSON. */
    static final int PLANTED = 8, LIFE = 120, FULL = 32;
    /** All as high: the places of the tests are farther from each other than souls go. */
    static final int LANE = 10;
    static final float EACH = 3, COST = 0.10f;

    static ServerPlayer bearer(GameTestHelper h, int uses, int souls) {
        ServerPlayer p = onLane(h, LANE, 0);
        for (Entity left : p.serverLevel().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(40, 150, 40))) left.discard();
        carry(p, uses);
        if (souls >= 0) p.getInventory().setItem(20, banner(souls));
        return p;
    }

    static void carry(ServerPlayer p, int uses) {
        p.setData(CTDAttachments.CULTIVATION, new CultivationData(ALL, ALL, FOUNDATION + 4));
        SkillKnowledge.set(p, new PlayerSkills(Map.of(SKILL, uses), List.of(Optional.of(SKILL))));
        p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        Fighter.of(p).tick(true);
        look(p, 0, 0);
    }

    static ItemStack banner(int souls) {
        ItemStack banner = CTDItems.SOUL_BANNER.stack(1);
        SoulBannerItem.store(banner, SoulStore.EMPTY.with(HUSK, souls, FULL));
        return banner;
    }

    static SoulStore kept(ServerPlayer p) { return SoulBannerItem.store(p.getInventory().getItem(20)); }

    static void pass(ServerPlayer p, int n) { for (int i = 0; i < n; i++) { Fighter.of(p).tick(true); SkillCaster.of(p).tick(); SoulRelease.tick(p); } }

    static void release(GameTestHelper h, ServerPlayer p) {
        check(h, SkillCaster.of(p).cast(0, 0), "cast: " + SkillCaster.of(p).refusal(0));
        pass(p, PLANTED);
    }

    static List<LooseSoul> out(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(LooseSoul.class, p.getBoundingBox().inflate(40, 60, 40), s -> s.owner() == p.getId() && s.state() != LooseSoul.State.JOINS);
    }

    static List<PlantedBanner> planted(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(PlantedBanner.class, p.getBoundingBox().inflate(10), b -> b.owner() == p.getId());
    }

    static void leave(ServerPlayer p) {
        try {
            var leave = Class.forName(SoulRelease.class.getName() + "$Owners").getDeclaredMethod("onLeave", PlayerEvent.PlayerLoggedOutEvent.class);
            leave.setAccessible(true);
            leave.invoke(null, new PlayerEvent.PlayerLoggedOutEvent(p));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    static void kill(ServerPlayer p, LivingEntity victim) { victim.invulnerableTime = 0; victim.hurt(p.damageSources().playerAttack(p), 100_000); }

    @GameTest(template = "empty", batch = "souls")
    public static void monstersLeaveTheirSoul(GameTestHelper h) {
        ServerPlayer p = bearer(h, 0, 0);
        kill(p, husk(h, p, 0, 3));
        check(h, kept(p).souls().equals(Map.of(HUSK, 1)), "a monster: " + kept(p));
        kill(p, mob(h, EntityType.COW, p, 0, 3));
        kill(p, mob(h, EntityType.VILLAGER, p, 0, 3));
        kill(p, mob(h, EntityType.IRON_GOLEM, p, 0, 3));
        ServerPlayer other = onLane(h, LANE + 5, 0);
        unprotected(other);
        kill(p, other);
        check(h, !other.isAlive() && kept(p).count() == 1, "nobody else: " + kept(p));
        husk(h, p, 0, 3).kill();
        check(h, kept(p).count() == 1, "only those they kill");
        var arrow = new net.minecraft.world.entity.projectile.Arrow(p.level(), p, new ItemStack(Items.ARROW), null);
        mob(h, EntityType.ZOMBIE, p, 0, 3).hurt(p.damageSources().arrow(arrow, p), 1000);
        check(h, kept(p).souls().equals(Map.of(HUSK, 1, ZOMBIE, 1)), "also from afar: " + kept(p));
        kill(p, mob(h, EntityType.WITHER, p, 0, 3));
        check(h, kept(p).count() == 10, "a boss is worth eight: " + kept(p));
        for (int i = 0; i < 30; i++) kill(p, husk(h, p, 0, 3));
        check(h, kept(p).count() == FULL, "no more than there is room for: " + kept(p));
        p.getInventory().setItem(20, banner(0).copy());
        SoulBannerItem.store(p.getInventory().getItem(20), SoulStore.EMPTY.boundTo(other));
        kill(p, husk(h, p, 0, 3));
        check(h, kept(p).count() == 0, "not in the one of someone else");
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "souls")
    public static void soulsSpreadAndHurt(GameTestHelper h) {
        ServerPlayer p = bearer(h, 0, 10);
        List<Husk> foes = List.of(husk(h, p, 0, 7), husk(h, p, -3, 6), husk(h, p, 3, 8));
        foes.forEach(foe -> foe.getAttribute(Attributes.ARMOR).setBaseValue(30));
        Mob cow = mob(h, EntityType.COW, p, 1, 4);
        check(h, SkillCaster.of(p).cast(0, 0), "cast: " + SkillCaster.of(p).refusal(0));
        check(h, near(qi(p), ALL * (1 - COST)), "Qi: " + qi(p));
        pass(p, PLANTED - 1);
        check(h, planted(p).size() == 1 && planted(p).getFirst().state() == PlantedBanner.State.RAISED && out(p).isEmpty() && kept(p).count() == 10, "raised first");
        pass(p, 1);
        check(h, planted(p).getFirst().state() == PlantedBanner.State.PLANTED && out(p).size() == 8 && kept(p).count() == 2, "eight are out: " + out(p).size());
        check(h, kept(p).owner().orElseThrow().id().equals(p.getUUID()), "it is theirs");
        check(h, SkillKnowledge.of(p).uses(SKILL) == 0, "did not serve yet");
        pass(p, 60);
        float[] lost = {200 - foes.get(0).getHealth(), 200 - foes.get(1).getHealth(), 200 - foes.get(2).getHealth()};
        check(h, near(lost[0] + lost[1] + lost[2], 8 * EACH), "each does three, armour or not: " + Arrays.toString(lost));
        for (float one : lost) check(h, one >= 2 * EACH && one <= 3 * EACH, "spread: " + Arrays.toString(lost));
        check(h, cow.getHealth() == cow.getMaxHealth(), "only enemies");
        check(h, foes.getFirst().getLastHurtByMob() == p, "for their owner");
        check(h, SkillKnowledge.of(p).uses(SKILL) == 1, "served once");
        check(h, kept(p).count() == 2 && out(p).isEmpty(), "those are spent: " + kept(p) + " " + out(p).size());
        release(h, p);
        check(h, out(p).size() == 2 && kept(p).count() == 0, "again at once, with what is left");
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "souls")
    public static void thoseThatTouchNobodyComeBack(GameTestHelper h) {
        ServerPlayer p = bearer(h, 0, 12);
        // someone nobody sees
        Husk hidden = husk(h, p, 0, 8);
        BlockPos at = hidden.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-1, -1, -1), at.offset(1, 2, 1))) if (!pos.equals(at) && !pos.equals(at.above())) set(h, pos, Blocks.STONE.defaultBlockState());
        // and someone too far
        Husk far = husk(h, p, 0, 17.5);
        release(h, p);
        check(h, out(p).size() == 8 && kept(p).count() == 4, "out");
        pass(p, LIFE - 1);
        check(h, out(p).size() == 8 && kept(p).count() == 4, "six seconds: " + out(p).size() + " " + kept(p));
        pass(p, 40);
        check(h, kept(p).count() == 12 && out(p).isEmpty(), "all back: " + kept(p) + " " + out(p).size());
        check(h, hidden.getHealth() == 200 && far.getHealth() == 200, "nobody hurt");
        check(h, SkillKnowledge.of(p).uses(SKILL) == 0, "it did not serve");
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "souls")
    public static void theyGoThroughWalls(GameTestHelper h) {
        ServerPlayer p = bearer(h, 0, 8);
        Husk husk = husk(h, p, 0, 9);
        for (int x = -3; x <= 3; x++) for (int y = 0; y < 7; y++) set(h, p.blockPosition().offset(x, y, 5), Blocks.STONE.defaultBlockState());
        // the eyes of their owner pass, souls that rise beside do not
        set(h, p.blockPosition().offset(0, 1, 5), Blocks.AIR.defaultBlockState());
        release(h, p);
        pass(p, 100);
        check(h, near(200 - husk.getHealth(), 8 * EACH), "all of them, three at a time: " + (200 - husk.getHealth()));
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "souls")
    public static void refusals(GameTestHelper h) {
        ServerPlayer p = bearer(h, 0, -1);
        SkillEffect effect = SkillCaster.inSlot(p, 0).orElseThrow().effect();
        var weapon = Optional.of(SkillCaster.Refusal.WEAPON);
        check(h, SkillCaster.of(p).refusal(0).equals(weapon) && effect.lack(p).toString().contains("soul_banner.none"), "no banner");
        p.getInventory().setItem(20, banner(0));
        check(h, SkillCaster.of(p).refusal(0).equals(weapon) && effect.lack(p).toString().contains("soul_banner.empty"), "an empty one");
        ServerPlayer other = onLane(h, LANE + 5, 0);
        SoulBannerItem.store(p.getInventory().getItem(20), SoulStore.EMPTY.with(HUSK, 5, FULL).boundTo(other));
        check(h, SkillCaster.of(p).refusal(0).equals(weapon) && !SkillCaster.of(p).cast(0, 0) && qi(p) == ALL, "the one of someone else");
        p.getInventory().setItem(21, banner(3));
        check(h, SkillCaster.of(p).refusal(0).isEmpty(), "their own, further");
        p.discard(); other.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "souls")
    public static void nothingIsLost(GameTestHelper h) {
        ServerPlayer p = bearer(h, 350, FULL);
        release(h, p);
        check(h, out(p).size() == 16 && kept(p).count() == 16, "sixteen at the last rank: " + out(p).size());
        pass(p, 10);
        leave(p);
        check(h, kept(p).count() == FULL && out(p).isEmpty() && planted(p).isEmpty(), "who leaves takes them all: " + kept(p));
        pass(p, 20);
        check(h, SkillCaster.of(p).cast(0, 0), "again");
        pass(p, 3);
        leave(p);
        check(h, kept(p).count() == FULL && planted(p).isEmpty(), "before it was planted too");
        pass(p, 20);
        check(h, kept(p).count() == FULL && out(p).isEmpty(), "and nothing comes later: " + kept(p));
        ItemStack stack = p.getInventory().getItem(20);
        ItemStack again = ItemStack.parse(p.registryAccess(), stack.save(p.registryAccess())).orElseThrow();
        check(h, ItemStack.isSameItemSameComponents(stack, again), "saved as in a chest");
        release(h, p);
        unprotected(p);
        p.invulnerableTime = 0;
        // what they carry is dropped after that
        p.level().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY).set(true, p.getServer());
        p.kill();
        p.level().getGameRules().getRule(net.minecraft.world.level.GameRules.RULE_KEEPINVENTORY).set(false, p.getServer());
        check(h, !p.isAlive() && kept(p).count() == FULL / 2 && out(p).isEmpty(), "death takes half: " + kept(p));
        p.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "souls")
    public static void itIsCrafted(GameTestHelper h) {
        var grid = CraftingInput.of(3, 3, java.util.stream.Stream.of(Items.SOUL_SAND, CTDItems.SPIRIT_CRYSTAL.get(), Items.SOUL_SAND, Items.SOUL_SAND, Items.BLACK_BANNER, Items.SOUL_SAND,
                Items.AIR, Items.WITHER_SKELETON_SKULL, Items.AIR).map(ItemStack::new).toList());
        var recipe = h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid, h.getLevel());
        check(h, recipe.isPresent() && recipe.get().value().assemble(grid, h.getLevel().registryAccess()).is(CTDItems.SOUL_BANNER.get()), "the recipe");
        h.succeed();
    }

    /** The dome of a shield is a wall for them, from outside. */
    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void aShieldStopsSouls(GameTestHelper h) {
        FormationScene.play(h, "souls", s -> {
            ServerPlayer owner = s.player("owner", net.ctd.ctdmod.formation.FormationLevel.GRANDMASTER, new BlockPos(5, 2, 4));
            ServerPlayer p = s.player("souls", net.ctd.ctdmod.formation.FormationLevel.GRANDMASTER, new BlockPos(4, 2, -8));
            p.setOnGround(true);
            Husk inside = s.mob(EntityType.HUSK, new BlockPos(4, 2, 2));
            for (boolean shield : new boolean[] {true, false}) {
                if (shield) s.run(owner, FormationScene.formation("celestial_shield"), new BlockPos(4, 2, 4), 3); else s.clear();
                carry(p, 0);
                p.getInventory().setItem(20, banner(8));
                float before = inside.getHealth();
                release(h, p);
                pass(p, LIFE + 60);
                check(h, inside.getHealth() == before == shield, "shield " + shield + ": hurt " + (before - inside.getHealth()));
                check(h, !shield || kept(p).count() == 8, "all back: " + kept(p));
            }
        });
    }
}
