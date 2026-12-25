package net.ctd.ctdmod.forge;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import javax.annotation.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.forge.ForgeConditions.Climate;
import net.ctd.ctdmod.forge.ForgingGame.State;
import net.ctd.ctdmod.forge.trial.Heating;
import net.ctd.ctdmod.forge.trial.Pouring;
import net.ctd.ctdmod.forge.trial.Quenching;
import net.ctd.ctdmod.forge.trial.Shaping;
import net.ctd.ctdmod.forge.trial.Veins;
import net.ctd.ctdmod.forge.weapon.CombatStyle;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponKind;
import net.ctd.ctdmod.forge.weapon.WeaponPowers;
import net.ctd.ctdmod.forge.weapon.WeaponRank;
import net.ctd.ctdmod.forge.weapon.Workmanship;
import net.ctd.ctdmod.forge.weapon.Inscription;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.ctd.ctdmod.minigame.MiniGameStatus;
import net.ctd.ctdmod.minigame.MiniGameManager;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.registries.DeferredItem;

/** Rules of the forge, run by {@code /test runall} in a development client. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public final class ForgeTests {
    private static final String EMPTY = "empty";
    private static final UUID SMITH = new UUID(0, 0);

    private ForgeTests() {
    }

    @GameTest(template = EMPTY)
    public static void conflictDependsOnRealm(GameTestHelper test) {
        for (int realm : new int[] {1, 2, 3, 4}) {
            ForgeConditions fight = conditions(ForgeElement.WATER, Climate.HOT, realm, WeaponRank.EARTHLY);
            test.assertValueEqual(fight.maxReds(), realm < 2 ? 2 : realm < 4 ? 4 : 0, "mistakes at realm " + realm);
            test.assertValueEqual(fight.mastered(), realm >= 4, "mastered at realm " + realm);
        }
        test.assertValueEqual(conditions(ForgeElement.FIRE, Climate.HOT, 1, WeaponRank.MORTAL).maxReds(), 0, "Fire in a hot place");
        test.succeed();
    }

    /** Every weapon has one recipe, that cannot be taken for another, and nothing in it is taken for an element. */
    @GameTest(template = EMPTY)
    public static void everyWeaponHasItsRecipe(GameTestHelper test) {
        List<ForgingRecipe> all = ForgingRecipe.all(test.getLevel());
        test.assertValueEqual(all.stream().map(ForgingRecipe::weapon).distinct().count(), (long) ForgeWeapons.ALL.size(), "weapons with a recipe");
        for (ForgingRecipe recipe : all) {
            List<ItemStack> contents = contents(recipe);
            test.assertValueEqual(all.stream().filter(r -> r.matches(new ForgingRecipe.Contents(contents), test.getLevel())).toList(), List.of(recipe), "recipes from its materials");
            test.assertTrue(contents.stream().allMatch(stack -> ForgeElement.of(stack).isEmpty()), "no element in " + recipe.result());
        }
        test.succeed();
    }

    /** A careful smith at ease with the rank makes every weapon in every place; one who lets go of everything loses ranks. */
    @GameTest(template = EMPTY)
    public static void carefulSmithSucceeds(GameTestHelper test) {
        for (ForgingRecipe recipe : ForgingRecipe.all(test.getLevel())) {
            WeaponRank rank = recipe.weapon().rank();
            for (Climate climate : Climate.values()) {
                ForgingGame game = forge(recipe, conditions(null, climate, ForgeConditions.realmFor(rank), rank), true);
                test.assertValueEqual(game.rank(), rank, recipe.weapon().rank() + " " + recipe.weapon().kind() + " forged in a place " + climate);
            }
            test.assertValueEqual(forge(recipe, conditions(null, Climate.TEMPERATE, 1, rank), false).rank().ordinal(), Math.max(0, rank.ordinal() - 2), "rank without playing");
        }
        test.succeed();
    }

    @GameTest(template = EMPTY)
    public static void mistakesExplodeOnlyInConflict(GameTestHelper test) {
        ForgingRecipe recipe = ForgingRecipe.all(test.getLevel()).stream().filter(r -> r.weapon().code() == 0).findFirst().orElseThrow();
        test.assertTrue(misses(recipe, conditions(ForgeElement.FIRE, Climate.COLD_OR_WET, 1, WeaponRank.MORTAL), 4).isExploding(), "four mistakes explode");
        test.assertTrue(!misses(recipe, conditions(ForgeElement.FIRE, Climate.COLD_OR_WET, 1, WeaponRank.MORTAL), 3).isExploding(), "not three");
        test.assertTrue(!misses(recipe, conditions(null, Climate.COLD_OR_WET, 1, WeaponRank.MORTAL), 4).isExploding(), "not without an element");
        test.succeed();
    }

    @GameTest(template = EMPTY)
    public static void elementMarksWhatIsHurt(GameTestHelper test) {
        ServerPlayer smith = test.makeMockServerPlayerInLevel();
        smith.moveTo(test.absoluteVec(new Vec3(1.5, 2, 0.5)).add(0, 80, 0));
        Zombie target = husk(test, smith, 2);
        smith.setItemInHand(InteractionHand.MAIN_HAND, ForgeWeapons.of(WeaponKind.SWORD, WeaponRank.MORTAL).forged(ForgeElement.WATER, null));
        target.hurt(test.getLevel().damageSources().playerAttack(smith), 1);
        boolean slowed = target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN);
        target.discard();
        leave(smith);
        test.assertTrue(slowed, "Water slows");
        test.succeed();
    }

    /** Good hands make a better weapon than bad ones, engraved according to its rank, and it survives a save. */
    @GameTest(template = EMPTY)
    public static void workGivesTheNumbers(GameTestHelper test) {
        for (ForgingRecipe recipe : ForgingRecipe.all(test.getLevel())) {
            WeaponRank rank = recipe.weapon().rank();
            ForgeConditions place = conditions(null, Climate.TEMPERATE, ForgeConditions.realmFor(rank), rank);
            Workmanship good = forge(recipe, place, true).work(ForgeElement.FIRE, "a", 0);
            Workmanship bad = forge(recipe, place, false).work(null, "b", 0);
            test.assertTrue(good.damage() > 0.1f && good.guard() > 2, "good work on " + recipe.weapon().getDescriptionId() + " " + good);
            test.assertTrue(bad.damage() <= -0.19f && bad.engravings().isEmpty(), "bad work " + bad);
            test.assertValueEqual(good.engravings().stream().map(Workmanship.Engraving::inscription).distinct().count(), 1L + rank.ordinal() / 2, "inscriptions of " + rank);
            ItemStack made = recipe.weapon().forged(ForgeElement.METAL, good);
            ItemStack read = ItemStack.parseOptional(test.getLevel().registryAccess(), (net.minecraft.nbt.CompoundTag) made.save(test.getLevel().registryAccess()));
            test.assertTrue(ItemStack.isSameItemSameComponents(made, read), "saved " + made);
        }
        Workmanship keen = new Workmanship(1, 0, 0, 0, 0, List.of(new Workmanship.Engraving(Inscription.EMBERS, 0.25f), new Workmanship.Engraving(Inscription.LIFESTEAL, 0.5f)), "", java.util.Optional.empty());
        ServerPlayer smith = test.makeMockServerPlayerInLevel();
        smith.moveTo(test.absoluteVec(new Vec3(1.5, 2, 0.5)).add(0, 120, 0));
        smith.setHealth(10);
        smith.setItemInHand(InteractionHand.MAIN_HAND, ForgeWeapons.of(WeaponKind.SWORD, WeaponRank.MORTAL).forged(null, keen));
        Zombie target = husk(test, smith, 2);
        target.igniteForSeconds(5);
        float before = target.getHealth();
        target.hurt(test.getLevel().damageSources().playerAttack(smith), 8);
        float harm = before - target.getHealth();
        float healed = smith.getHealth() - 10;
        target.discard();
        leave(smith);
        test.assertTrue(harm > 8, "embers burn more: " + harm);
        test.assertTrue(Math.abs(healed - harm / 2) < 0.01f, "half of " + harm + " is given back: " + healed);
        test.succeed();
    }

    /** Every weapon has its power, and each of them reaches a target standing where it lands. */
    @GameTest(template = EMPTY)
    public static void everyWeaponHasItsPower(GameTestHelper test) {
        test.assertValueEqual(ForgeWeapons.ALL.size(), WeaponKind.values().length * WeaponRank.values().length, "weapons");
        test.assertValueEqual(ForgeWeapons.ALL.stream().map(item -> item.get().code()).distinct().count(), (long) ForgeWeapons.ALL.size(), "codes");
        for (DeferredItem<SpiritWeaponItem> item : ForgeWeapons.ALL) {
            test.assertTrue(WeaponPowers.of(item.get().code()) != null, "power of " + item.getId());
        }
        test.succeed();
    }

    @GameTest(template = EMPTY)
    public static void powerHurtsAheadOnly(GameTestHelper test) {
        ServerPlayer caster = test.makeMockServerPlayerInLevel();
        caster.moveTo(test.absoluteVec(new Vec3(1.5, 2, 0.5)).add(0, 40, 0));
        caster.setYRot(0);
        Zombie ahead = husk(test, caster, 3);
        Zombie back = husk(test, caster, -3);
        test.assertTrue(WeaponPowers.cast(caster, ForgeWeapons.ALL.get(0).get()), "cast");
        test.assertTrue(!WeaponPowers.cast(caster, ForgeWeapons.ALL.get(0).get()), "no second power at once");
        test.runAfterDelay(WeaponRank.MORTAL.strikeTick() + 10, () -> {
            boolean hurt = ahead.getHealth() < ahead.getMaxHealth();
            boolean spared = back.getHealth() == back.getMaxHealth();
            ahead.discard();
            back.discard();
            leave(caster);
            test.assertTrue(hurt, "target ahead is hurt");
            test.assertTrue(spared, "target behind is not");
            test.succeed();
        });
    }

    /** The domain of the primordial scythe opens after its power, strengthens its owner, heals them and finishes the weak. */
    @GameTest(template = EMPTY, timeoutTicks = 200)
    public static void scytheOpensItsDomain(GameTestHelper test) {
        ServerPlayer reaper = test.makeMockServerPlayerInLevel();
        reaper.moveTo(test.absoluteVec(new Vec3(1.5, 2, 0.5)).add(0, 80, 0));
        reaper.setNoGravity(true);
        test.assertTrue(WeaponPowers.cast(reaper, ForgeWeapons.ALL.get(WeaponRank.PRIMORDIAL.ordinal() * 9 + WeaponKind.SCYTHE.ordinal()).get()), "cast");
        test.runAfterDelay(100, () -> {
            boolean strong = reaper.hasEffect(MobEffects.DAMAGE_BOOST);
            Zombie healthy = husk(test, reaper, 3);
            Zombie weak = husk(test, reaper, 4);
            weak.setHealth(2);
            reaper.setHealth(5);
            healthy.hurt(test.getLevel().damageSources().playerAttack(reaper), 5);
            float healed = reaper.getHealth();
            weak.hurt(test.getLevel().damageSources().playerAttack(reaper), 0.5f);
            boolean finished = weak.isDeadOrDying();
            boolean alive = healthy.isAlive();
            healthy.discard();
            weak.discard();
            leave(reaper);
            test.assertTrue(strong, "the owner is stronger");
            test.assertTrue(healed > 5, "blows heal the owner");
            test.assertTrue(finished, "the weak are finished");
            test.assertTrue(alive, "the others are not");
            test.succeed();
        });
    }

    /** In a domain, nobody has to strike: whoever it holds is hit. */
    @GameTest(template = EMPTY, timeoutTicks = 260)
    public static void domainStrikesByItself(GameTestHelper test) {
        ServerPlayer owner = test.makeMockServerPlayerInLevel();
        owner.moveTo(test.absoluteVec(new Vec3(1.5, 2, 0.5)).add(0, 140, 0));
        owner.setNoGravity(true);
        test.assertTrue(WeaponPowers.cast(owner, ForgeWeapons.ALL.get(WeaponRank.PRIMORDIAL.ordinal() * 9 + WeaponKind.SWORD.ordinal()).get()), "cast");
        test.runAfterDelay(110, () -> {
            Zombie held = husk(test, owner, 6);
            test.runAfterDelay(60, () -> {
                boolean hit = held.getHealth() < held.getMaxHealth();
                held.discard();
                leave(owner);
                test.assertTrue(hit, "the domain strikes by itself");
                test.succeed();
            });
        });
    }

    /** What each domain gives its owner, one domain after the other. */
    @GameTest(template = EMPTY, timeoutTicks = 1200)
    public static void domainsHelpTheirOwner(GameTestHelper test) {
        ServerPlayer owner = test.makeMockServerPlayerInLevel();
        owner.moveTo(test.absoluteVec(new Vec3(1.5, 2, 0.5)).add(0, 210, 0));
        owner.setYRot(0);
        owner.setXRot(0);
        owner.setNoGravity(true);
        inDomain(test, owner, WeaponKind.SPEAR, () -> {
            test.assertTrue(owner.getAttribute(Attributes.ENTITY_INTERACTION_RANGE).hasModifier(GIFT), "spear: reach");
            test.assertTrue(CommonHooks.onLivingFall(owner, 50, 1) == null, "spear: no fall");
            inDomain(test, owner, WeaponKind.SABRE, () -> {
                test.assertFalse(owner.getAttribute(Attributes.ENTITY_INTERACTION_RANGE).hasModifier(GIFT), "the reach left with its domain");
                Zombie burnt = husk(test, owner, 6);
                lost(owner, burnt, 2);
                test.assertTrue(burnt.getRemainingFireTicks() > 0, "sabre: fire");
                burnt.discard();
                inDomain(test, owner, WeaponKind.GAUNTLETS, () -> {
                    Zombie beaten = husk(test, owner, 6);
                    float first = lost(owner, beaten, 5);
                    test.assertTrue(lost(owner, beaten, 5) > first, "gauntlets: series");
                    beaten.discard();
                    inDomain(test, owner, WeaponKind.DAGGER, () -> dagger(test, owner));
                });
            });
        });
    }

    private static void dagger(GameTestHelper test, ServerPlayer owner) {
        test.assertTrue(owner.hasEffect(MobEffects.INVISIBILITY), "dagger: unseen");
        Zombie facing = husk(test, owner, 6);
        facing.setYRot(180);
        Zombie turned = husk(test, owner, 7);
        turned.setYRot(0);
        test.assertTrue(lost(owner, turned, 4) > 1.5f * lost(owner, facing, 4), "dagger: from behind");
        test.assertFalse(owner.hasEffect(MobEffects.INVISIBILITY), "dagger: seen after a blow");
        facing.discard();
        turned.discard();
        inDomain(test, owner, WeaponKind.FAN, () -> {
            Arrow thrown = new Arrow(EntityType.ARROW, test.getLevel());
            thrown.setDeltaMovement(0, 0, -2);
            test.assertTrue(EventHooks.onProjectileImpact(thrown, new EntityHitResult(owner)), "fan: the arrow does not hit");
            test.assertTrue(thrown.getOwner() == owner && thrown.getDeltaMovement().z > 1, "fan: it goes back");
            inDomain(test, owner, WeaponKind.BOW, () -> {
                Zombie far = husk(test, owner, 14);
                Arrow shot = new Arrow(EntityType.ARROW, test.getLevel());
                shot.setOwner(owner);
                shot.setPos(owner.getEyePosition());
                shot.setDeltaMovement(0, 0, 3);
                test.getLevel().addFreshEntity(shot);
                test.assertTrue(shot.distanceTo(far) < 5, "bow: the arrow comes out near its target");
                ItemStack bow = ForgeWeapons.ALL.get(WeaponKind.BOW.ordinal()).get().getDefaultInstance();
                test.assertTrue(EventHooks.onItemUseTick(owner, bow, 100) == 99, "bow: drawn faster");
                shot.discard();
                far.discard();
                inDomain(test, owner, WeaponKind.AXE, () -> {
                    Zombie struck = husk(test, owner, 6);
                    Zombie near = husk(test, owner, 8);
                    lost(owner, struck, 15);
                    test.runAfterDelay(3, () -> {
                        float shaken = near.getMaxHealth() - near.getHealth();
                        struck.discard();
                        near.discard();
                        leave(owner);
                        test.assertTrue(shaken > 4.5f, "axe: those around are shaken");
                        test.succeed();
                    });
                });
            });
        });
    }

    private static final ResourceLocation GIFT = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "weapon_domain");

    private static void inDomain(GameTestHelper test, ServerPlayer owner, WeaponKind kind, Runnable then) {
        test.assertTrue(WeaponPowers.cast(owner, ForgeWeapons.ALL.get(WeaponRank.PRIMORDIAL.ordinal() * 9 + kind.ordinal()).get()), "cast " + kind);
        test.runAfterDelay(110, then);
    }

    private static float lost(ServerPlayer owner, Zombie target, float damage) {
        float before = target.getHealth();
        target.invulnerableTime = 0;
        target.hurt(owner.damageSources().playerAttack(owner), damage);
        return before - target.getHealth();
    }

    /** A forged bow shoots when released, and hurts from afar. */
    @GameTest(template = EMPTY)
    public static void bowShootsWhenReleased(GameTestHelper test) {
        ServerPlayer archer = test.makeMockServerPlayerInLevel();
        archer.moveTo(test.absoluteVec(new Vec3(1.5, 2, 0.5)).add(0, 60, 0));
        archer.setYRot(0);
        SpiritWeaponItem bow = ForgeWeapons.ALL.get(WeaponKind.BOW.ordinal()).get();
        Zombie target = husk(test, archer, 6);
        test.getLevel().setChunkForced(target.chunkPosition().x, target.chunkPosition().z, true);     // the test only keeps its own chunk alive
        bow.releaseUsing(bow.getDefaultInstance(), test.getLevel(), archer, bow.getUseDuration(bow.getDefaultInstance(), archer) - 20);
        test.succeedWhen(() -> {                                                  // that chunk may still be loading: the arrow waits
            test.assertTrue(target.getHealth() < target.getMaxHealth(), "the arrow hurts its target");
            target.discard();
            leave(archer);
        });
    }

    /** The star of the elements: each defeats one and fears another, fire dries water and water washes earth away. */
    @GameTest(template = EMPTY)
    public static void elementsFightInAStar(GameTestHelper test) {
        test.assertValueEqual(ForgeElement.FIRE.defeats(), ForgeElement.WATER, "fire");
        test.assertValueEqual(ForgeElement.WATER.defeats(), ForgeElement.EARTH, "water");
        for (ForgeElement element : ForgeElement.values()) {
            test.assertValueEqual(element.defeats().fears(), element, "who defeats " + element.defeats());
            test.assertTrue(element.defeats() != element.feeds() && element.fears() != element.feeds(), element + " fights what it feeds");
        }
        ServerPlayer smith = test.makeMockServerPlayerInLevel();
        smith.moveTo(test.absoluteVec(new Vec3(1.5, 2, 0.5)).add(0, 160, 0));
        float[] harm = new float[3];
        ForgeElement[] held = {null, ForgeElement.WATER, ForgeElement.METAL};
        smith.setItemInHand(InteractionHand.MAIN_HAND, ForgeWeapons.of(WeaponKind.SWORD, WeaponRank.MORTAL).forged(ForgeElement.FIRE, null));
        for (int i = 0; i < 3; i++) {
            Zombie target = husk(test, smith, 2);
            target.setItemInHand(InteractionHand.MAIN_HAND, ForgeWeapons.of(WeaponKind.SWORD, WeaponRank.MORTAL).forged(held[i], null));
            harm[i] = lost(smith, target, 8);
            target.discard();
        }
        leave(smith);
        test.assertTrue(harm[1] > 1.2f * harm[0] && harm[2] < 0.9f * harm[0], "fire against nothing, water and metal: " + harm[0] + " " + harm[1] + " " + harm[2]);
        test.succeed();
    }

    /** Each weapon carries the tag of its kind, and serves a combat style. */
    @GameTest(template = EMPTY)
    public static void weaponsAreTagged(GameTestHelper test) {
        ForgeWeapons.ALL.forEach(weapon -> {
            ItemStack stack = weapon.toStack();
            for (WeaponKind kind : WeaponKind.values()) {
                var tag = net.minecraft.tags.ItemTags.create(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "weapons/" + kind.id()));
                test.assertTrue(stack.is(tag) == (weapon.get().kind() == kind), weapon.getId() + " and " + tag.location());
            }
            test.assertFalse(CombatStyle.of(stack).isEmpty(), weapon.getId() + " has no combat style");
        });
        test.succeed();
    }

    /** Levels cost more and more, and only push the best of the numbers further. */
    @GameTest(template = EMPTY)
    public static void smithsGrow(GameTestHelper test) {
        ForgeSkill skill = ForgeSkill.BEGINNER.gain(ForgeSkill.BEGINNER.xpToNext() + 5);
        test.assertTrue(skill.level() == 2 && skill.xp() == 5 && skill.xpToNext() > ForgeSkill.BEGINNER.xpToNext(), "second level " + skill);
        ForgeSkill last = skill.gain(1_000_000);
        test.assertTrue(last.level() == ForgeSkill.MAX_LEVEL && last.xp() == 0, "last level " + last);
        float mastery = last.mastery();
        test.assertTrue(Workmanship.Stat.DAMAGE.of(1, mastery) > Workmanship.Stat.DAMAGE.of(1, 0), "the best goes further");
        test.assertTrue(Workmanship.Stat.DAMAGE.of(0, mastery) == Workmanship.Stat.DAMAGE.of(0, 0), "the worst does not move");
        ServerPlayer smith = test.makeMockServerPlayerInLevel();
        ForgeSkill.reward(smith, ForgeSkill.xpOf(5, 4));
        int level = ForgeSkill.of(smith).level();
        leave(smith);
        test.assertTrue(level > 1, "a masterpiece teaches");
        test.succeed();
    }

    /** With the real blocks: nothing without a flame, liquid metal from the hearth, a red blade from the anvil, a weapon from the water. */
    @GameTest(template = EMPTY, timeoutTicks = 1600)
    public static void metalGoesThroughTheStations(GameTestHelper test) {
        BlockPos hearth = new BlockPos(0, 100, 0);
        BlockPos anvil = new BlockPos(1, 100, 0);
        BlockPos water = new BlockPos(2, 100, 0);
        test.setBlock(hearth, Forge.FORGE_HEARTH.get());
        test.setBlock(anvil, Forge.SPIRIT_ANVIL.get());
        test.setBlock(water, Forge.QUENCHING_TROUGH.get());
        ServerPlayer smith = test.makeMockServerPlayerInLevel();
        smith.moveTo(test.absoluteVec(new Vec3(1.5, 103, 0.5)));
        ForgeHearthEntity melts = test.getBlockEntity(hearth);
        ForgingRecipe recipe = ForgingRecipe.all(test.getLevel()).stream().filter(r -> r.weapon().code() == 0).findFirst().orElseThrow();
        contents(recipe).forEach(stack -> {
            for (int i = stack.getCount(); i > 0; i--) {
                melts.use(smith, stack);
            }
        });
        melts.useEmptyHand(smith);
        test.assertTrue(MiniGameManager.sessionOf(smith) == null, "it melts without a flame");
        test.setBlock(hearth.below(), Blocks.CAMPFIRE);
        leaveAfterAMistake(test, smith, melts, () -> {
            ItemStack liquid = drop(test, Forge.MOLTEN_METAL.get());
            test.assertFalse(liquid.get(Forge.BILLET.get()).shaped(), "liquid");
            ForgeStationEntity trough = test.getBlockEntity(water);
            trough.use(smith, liquid);
            test.assertFalse(liquid.isEmpty(), "liquid metal does not go in the water");
            ForgeStationEntity strikes = test.getBlockEntity(anvil);
            strikes.use(smith, liquid);
            leaveAfterAMistake(test, smith, strikes, () -> {
                ItemStack blade = drop(test, Forge.MOLTEN_METAL.get());
                test.assertTrue(blade.get(Forge.BILLET.get()).shaped(), "shaped");
                trough.use(smith, blade);
                test.assertTrue(MiniGameManager.sessionOf(smith) != null, "the water does not start by itself");
                test.succeedWhen(() -> {
                    test.assertTrue(MiniGameManager.sessionOf(smith) == null, "still in the water");
                    ItemStack made = drop(test, recipe.weapon());
                    int xp = ForgeSkill.of(smith).xp();
                    leave(smith);
                    test.assertTrue(made.has(Forge.WORK.get()), "the work of the smith");
                    test.assertTrue(xp > 0, "the smith learns");
                });
            });
        });
    }

    private static void leaveAfterAMistake(GameTestHelper test, ServerPlayer smith, ForgeStationEntity station, Runnable then) {
        if (MiniGameManager.sessionOf(smith) == null) {
            station.useEmptyHand(smith);
        }
        test.assertTrue(MiniGameManager.sessionOf(smith) != null, "nothing starts at " + station);
        MiniGameManager.handleInput(smith, MiniGameManager.sessionOf(smith).id(), MiniGameInput.press(MiniGameInput.PRIMARY));     // too much metal, on the anvil
        test.runAfterDelay(200, () -> {
            MiniGameManager.leave(smith);
            then.run();
        });
    }

    private static ItemStack drop(GameTestHelper test, Item item) {
        ItemEntity found = test.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(test.absolutePos(new BlockPos(1, 100, 0))).inflate(8)).stream().filter(entity -> entity.getItem().is(item)).findFirst().orElse(null);
        test.assertTrue(found != null, "no " + item + " came out");
        found.discard();
        return found.getItem();
    }

    /** Every flame of the mod says what it brings, and the weapon gets it; a weak smith gets less of it. */
    @GameTest(template = EMPTY)
    public static void flamesTemperWeapons(GameTestHelper test) {
        var flames = test.getLevel().registryAccess().registryOrThrow(net.ctd.ctdmod.core.definition.CTDRegistries.ALCHEMY_FLAME);
        flames.holders().filter(flame -> flame.key().location().getNamespace().equals("ctdmod"))
                .forEach(flame -> test.assertTrue(flame.getData(ForgeFlame.GIFTS) != null, "no gifts from " + flame.key()));
        ForgeFlame dragons = ForgeFlame.of(flames.getHolder(net.minecraft.resources.ResourceLocation.parse("ctdmod:nine_dragons")).orElseThrow(), 1);
        ForgingRecipe recipe = ForgingRecipe.all(test.getLevel()).stream().filter(r -> r.weapon().rank() == WeaponRank.DIVINE).findFirst().orElseThrow();
        ForgeConditions plain = conditions(null, Climate.TEMPERATE, 9, WeaponRank.DIVINE);
        ForgeConditions fed = ForgeConditions.of(null, Climate.TEMPERATE, new ForgeConditions.Tools(false, false, dragons), 9, WeaponRank.DIVINE);
        Workmanship before = forge(recipe, plain, false).work(null, "", 0);
        Workmanship after = forge(recipe, fed, false).work(null, "", 0);
        test.assertTrue(Math.abs(after.speed() - before.speed() - 0.08f) < 0.001f && after.flame().equals(dragons.id()), "the flame gave nothing");
        Workmanship good = forge(recipe, fed, true).work(null, "", 0);
        test.assertTrue(good.engravings().stream().anyMatch(one -> one.inscription() == Inscription.CRITICAL), "the flame engraved nothing");
        test.assertTrue(dragons.gifts().at(0.25f).speed() < 0.03f && dragons.gifts().at(0.25f).engraves().isEmpty(), "a weak smith gets everything");
        test.succeed();
    }

    /** Not through the player list: what listens to it talks to the client, and these players have none. */
    private static void leave(ServerPlayer player) {
        player.serverLevel().removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.UNLOADED_WITH_PLAYER);
    }

    private static Zombie husk(GameTestHelper test, ServerPlayer caster, double ahead) {
        Zombie husk = new Husk(EntityType.HUSK, test.getLevel());
        husk.moveTo(caster.position().add(0, 0, ahead));
        husk.setNoAi(true);
        test.getLevel().addFreshEntity(husk);
        return husk;
    }

    private static ForgeConditions conditions(@Nullable ForgeElement element, Climate climate, int realm, WeaponRank rank) {
        return ForgeConditions.of(element, climate, ForgeConditions.Tools.NONE, realm, rank);
    }

    private static List<ItemStack> contents(ForgingRecipe recipe) {
        return recipe.materials().stream().map(m -> m.ingredient().getItems()[0].copyWithCount(m.count())).toList();
    }

    /** At the hearth. */
    private static ForgingGame start(ForgingRecipe recipe, ForgeConditions conditions) {
        return new ForgingGame(Billet.raw(recipe.weapon(), Optional.empty(), Optional.empty()), ForgingGame.Stage.MELTING, contents(recipe), conditions, RandomSource.create(7), event -> { });
    }

    /** Touches circles as soon as they show up, long before their moment. */
    private static ForgingGame misses(ForgingRecipe recipe, ForgeConditions conditions, int times) {
        ForgingGame game = start(recipe, conditions);
        for (int done = 0; done < times;) {
            game.tick();
            for (Heating.Circle circle : ((Heating.View) game.state().view()).circles()) {
                if (done < times && !game.isExploding()) {
                    game.onInput(SMITH, MiniGameInput.press(MiniGameInput.CHOICE, Heating.tell(circle.id(), -circle.left())));
                    done++;
                }
            }
        }
        return game;
    }

    /** Takes the metal to the three stations, one after the other. */
    private static ForgingGame forge(ForgingRecipe recipe, ForgeConditions conditions, boolean careful) {
        ForgingGame game = start(recipe, conditions);
        play(game, conditions, careful);
        for (ForgingGame.Stage next : List.of(ForgingGame.Stage.POURING, ForgingGame.Stage.QUENCHING)) {
            if (game.isExploding()) {
                return game;
            }
            game = new ForgingGame(game.billet(), next, List.of(), conditions, RandomSource.create(7), event -> { });
            play(game, conditions, careful);
        }
        return game;
    }

    /** Plays from what the screen shows, folding the metal whenever it can; or does nothing at all. */
    private static void play(ForgingGame game, ForgeConditions conditions, boolean careful) {
        boolean held = false;
        ForgingGame.Stage stage = null;
        for (int tick = 0; tick < 20000 && game.tick() == MiniGameStatus.RUNNING; tick++) {
            State state = game.state();
            if (!careful) {
                continue;
            }
            if (state.stage() != stage) {                     // each trial starts with the button up
                stage = state.stage();
                held = false;
            }
            boolean hold = false;
            if (state.stage() == ForgingGame.Stage.CHOICE) {
                game.onInput(SMITH, MiniGameInput.choose(ForgingGame.FOLD));
            } else if (state.view() instanceof Heating.View fire) {
                for (Heating.Circle circle : fire.circles()) {
                    if (circle.metal() != Heating.SLAG && !circle.held() && circle.left() == 0) {
                        game.onInput(SMITH, MiniGameInput.press(MiniGameInput.CHOICE, Heating.tell(circle.id(), 0)));
                    } else if (circle.held() && circle.left() == -circle.hold()) {
                        game.onInput(SMITH, MiniGameInput.press(Heating.FOLLOW, Heating.tell(circle.id(), 1)));
                    }
                }
            } else if (state.view() instanceof Shaping.View piece) {
                if (piece.ready() && piece.there() > 0 && (piece.here() == 0 || piece.bend() == (piece.back() ? -Shaping.MOST_BEND : Shaping.MOST_BEND))) {
                    game.onInput(SMITH, MiniGameInput.press(MiniGameInput.SECONDARY));
                }
                piece.rings().stream().filter(ring -> piece.ready() && ring.left() == 0 && piece.asks(ring.place())).findFirst()
                        .ifPresent(ring -> game.onInput(SMITH, MiniGameInput.choose(ring.place())));
            } else if (state.view() instanceof Pouring.View metal) {
                if (metal.bubbles().length > 0 && Math.abs(metal.bubbles()[0] - metal.fill()) < 0.01f) {
                    game.onInput(SMITH, MiniGameInput.press(MiniGameInput.SECONDARY));
                }
                hold = metal.flow() < Pouring.wanted(metal.kind(), metal.fill() + 0.05f);
            } else if (state.view() instanceof Veins.View veins) {
                ForgeElement next = veins.done() == 0 ? veins.last() : veins.defeating() ? veins.last().defeats() : veins.last().feeds();
                for (int i = 0; i < veins.nodes().size(); i++) {
                    Veins.Node node = veins.nodes().get(i);
                    if (!node.lit() && node.element() == next && Veins.facing(node.angle(), veins.turn()) > Veins.STRAIGHT) {
                        game.onInput(SMITH, MiniGameInput.choose(i));
                        break;
                    }
                }
            } else if (state.view() instanceof Quenching.View bath) {
                float hottest = Math.max(bath.edge(), bath.back());
                hold = held ? hottest > bath.target() - bath.half() / 4 && bath.steam() < 0.85f : hottest > bath.target() + bath.half() && bath.steam() == 0;
                if (bath.turned() ? bath.edge() > bath.back() + 0.01f : bath.back() > bath.edge() + 0.01f) {
                    game.onInput(SMITH, MiniGameInput.press(MiniGameInput.SECONDARY));
                }
            }
            if (hold != held) {
                game.onInput(SMITH, hold ? MiniGameInput.press(MiniGameInput.PRIMARY) : MiniGameInput.release(MiniGameInput.PRIMARY));
            }
            held = hold;
        }
    }
}
