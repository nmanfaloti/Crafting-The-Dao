package net.ctd.ctdmod.gametest;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.data.CultivationSettings;
import net.ctd.ctdmod.data.CultivationUtil;
import net.ctd.ctdmod.data.ReserveQi;
import net.ctd.ctdmod.formation.Cooldowns;
import net.ctd.ctdmod.formation.FormationLevel;
import net.ctd.ctdmod.formation.guest.GuestActions;
import net.ctd.ctdmod.formation.guest.Invitations;
import net.ctd.ctdmod.menu.InventaireAmeMenu;
import net.ctd.ctdmod.pouvoir.AuraSuppression;
import net.ctd.ctdmod.pouvoir.InventaireAme;
import net.ctd.ctdmod.pouvoir.PasEspace;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Les pouvoirs des royaumes 7, 9, 10 et 11. */
@GameTestHolder(CTDMod.MODID)
@PrefixGameTestTemplate(false)
public class PouvoirsGameTests {

    private static final int AME = 7;
    private static final int ESPACE = 9;
    /** Au-dessus des tests : rien que ce que le test y met. */
    private static final int EN_L_AIR = 30;
    private static final float SUD = 0;

    private static void check(GameTestHelper h, boolean ok, String what) {
        if (!ok) {
            h.fail(what);
        }
    }

    private static void royaume(ServerPlayer p, int royaume) {
        CultivationUtil.setNiveau(p, (royaume - 1) * CultivationSettings.PALIERS_PER_TIER + 1);
    }

    @SuppressWarnings("removal")
    private static ServerPlayer player(GameTestHelper h, int royaume) {
        ServerPlayer p = h.makeMockServerPlayerInLevel();
        p.setGameMode(GameType.SURVIVAL);
        p.removeData(CTDAttachments.RESERVE_MANQUANTE);
        p.removeData(CTDAttachments.INVENTAIRE_AME);
        royaume(p, royaume);
        return p;
    }

    // L'INVENTAIRE DE L'ÂME

    @GameTest(template = "empty")
    public static void soulInventoryOpensAtSoulFormation(GameTestHelper h) {
        ServerPlayer p = player(h, AME - 1);
        InventaireAme.ouvrir(p);
        check(h, !(p.containerMenu instanceof InventaireAmeMenu), "closed before Soul Formation");
        royaume(p, AME);
        InventaireAme.ouvrir(p);
        check(h, p.containerMenu instanceof InventaireAmeMenu, "open at Soul Formation");
        check(h, p.containerMenu.stillValid(p), "stays open");
        royaume(p, AME - 1);
        check(h, !p.containerMenu.stillValid(p), "closes when the realm is lost");
        p.closeContainer();
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void soulInventoryKeepsItemsAfterDeath(GameTestHelper h) {
        ServerPlayer p = player(h, AME);
        p.getInventory().clearContent();
        p.getInventory().setItem(0, new ItemStack(Items.DIAMOND, 5));
        InventaireAme.ouvrir(p);
        p.containerMenu.clicked(InventaireAme.CASES + 27, 0, ClickType.QUICK_MOVE, p);
        ItemStackHandler ame = p.getData(CTDAttachments.INVENTAIRE_AME);
        check(h, ame.getStackInSlot(0).is(Items.DIAMOND) && ame.getStackInSlot(0).getCount() == 5, "shift-click stores");
        check(h, p.getInventory().getItem(0).isEmpty(), "and does not copy");
        p.closeContainer();

        ServerPlayer revenu = new ServerPlayer(p.server, p.serverLevel(), p.getGameProfile(), p.clientInformation());
        net.neoforged.neoforge.event.EventHooks.onPlayerClone(revenu, p, true);
        p.getAdvancements().setPlayer(p); // Le nouveau corps les a prises, mais il n'a pas de connexion
        ItemStackHandler garde = revenu.getData(CTDAttachments.INVENTAIRE_AME);
        check(h, garde.getSlots() == InventaireAme.CASES, "same size: " + garde.getSlots());
        check(h, garde.getStackInSlot(0).getCount() == 5, "kept on death");
        h.succeed();
    }

    // LE PAS DE L'ESPACE

    /** Un joueur sur une piste de pierre au-dessus du vide, qui regarde le long de la piste. */
    private static final class Piste implements AutoCloseable {
        final GameTestHelper h;
        final ServerPlayer p;
        final BlockPos depart;

        Piste(GameTestHelper h, int royaume) {
            this.h = h;
            p = player(h, royaume);
            depart = h.absolutePos(new BlockPos(1, EN_L_AIR, 1));
            vider();
            for (int i = -1; i <= 12; i++) {
                for (int x = -1; x <= 1; x++) {
                    h.getLevel().setBlockAndUpdate(depart.offset(x, -1, i), Blocks.STONE.defaultBlockState());
                }
            }
            replacer(0);
        }

        void replacer(float hauteur) {
            Cooldowns.end(p, "pas_espace");
            Vec3 pied = Vec3.atBottomCenterOf(depart);
            p.moveTo(pied.x, pied.y, pied.z, SUD, hauteur);
        }

        /** Un mur en travers de la piste. */
        void mur(int debut, int epaisseur, Block bloc) {
            for (int i = 0; i < epaisseur; i++) {
                for (int x = -1; x <= 1; x++) {
                    for (int y = 0; y <= 4; y++) {
                        h.getLevel().setBlockAndUpdate(depart.offset(x, y, debut + i), bloc.defaultBlockState());
                    }
                }
            }
        }

        double avance() {
            return p.getZ() - Vec3.atBottomCenterOf(depart).z;
        }

        double monte() {
            return p.getY() - depart.getY();
        }

        private void vider() {
            BlockPos.betweenClosed(depart.offset(-1, -5, -1), depart.offset(1, 12, 12))
                .forEach(pos -> h.getLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState()));
        }

        @Override
        public void close() {
            vider();
        }
    }

    @GameTest(template = "empty")
    public static void spaceStepNeedsGrandAscension(GameTestHelper h) {
        try (Piste s = new Piste(h, ESPACE - 1)) {
            PasEspace.faire(s.p);
            check(h, s.avance() == 0, "nothing before Grand Ascension");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void spaceStepCostsQiAndWaits(GameTestHelper h) {
        try (Piste s = new Piste(h, ESPACE)) {
            float max = ReserveQi.max(s.p);
            PasEspace.faire(s.p);
            check(h, Math.abs(s.avance() - PasEspace.PORTEE) < .01, "full range: " + s.avance());
            check(h, Math.abs(s.monte()) < .01, "stays on the ground: " + s.monte());
            check(h, Math.abs(ReserveQi.valeur(s.p) - max * (1 - PasEspace.COUT)) < .05, "price: " + ReserveQi.valeur(s.p));
            double avant = s.avance();
            PasEspace.faire(s.p);
            check(h, s.avance() == avant, "not twice at once");
            s.replacer(0);
            ReserveQi.consommer(s.p, ReserveQi.valeur(s.p) - 1);
            PasEspace.faire(s.p);
            check(h, s.avance() == 0, "not without Qi");
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void spaceStepCrossesOnlyThinWalls(GameTestHelper h) {
        try (Piste s = new Piste(h, ESPACE)) {
            s.mur(3, 1, Blocks.STONE);
            PasEspace.faire(s.p);
            check(h, s.avance() > 4, "through one block: " + s.avance());

            s.replacer(0);
            s.mur(3, 2, Blocks.STONE);
            PasEspace.faire(s.p);
            check(h, s.avance() > 1 && s.avance() < 3, "stops before two blocks: " + s.avance());

            s.replacer(0);
            s.mur(1, 2, Blocks.STONE);
            float qi = ReserveQi.valeur(s.p);
            PasEspace.faire(s.p);
            check(h, s.avance() == 0 && ReserveQi.valeur(s.p) == qi, "against a thick wall: no step, no price");
        }
        try (Piste s = new Piste(h, ESPACE)) {
            s.mur(3, 1, Blocks.BEDROCK);
            PasEspace.faire(s.p);
            check(h, s.avance() < 3, "never through bedrock: " + s.avance());
        }
        h.succeed();
    }

    @GameTest(template = "empty")
    public static void spaceStepCrossesOnlyThinCeilings(GameTestHelper h) {
        try (Piste s = new Piste(h, ESPACE)) {
            plafond(s, 1);
            s.replacer(-90);
            PasEspace.faire(s.p);
            check(h, s.monte() > 4, "through one block: " + s.monte());
            plafond(s, 2);
            s.replacer(-90);
            PasEspace.faire(s.p);
            check(h, s.monte() < 2, "not through two: " + s.monte());

            s.replacer(90);
            PasEspace.faire(s.p);
            check(h, s.monte() < -2, "down through one block: " + s.monte());
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    h.getLevel().setBlockAndUpdate(s.depart.offset(x, -2, z), Blocks.STONE.defaultBlockState());
                }
            }
            s.replacer(90);
            PasEspace.faire(s.p);
            check(h, s.monte() == 0, "not down through two: " + s.monte());
        }
        h.succeed();
    }

    private static void plafond(Piste s, int epaisseur) {
        for (int y = 0; y < epaisseur; y++) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    s.h.getLevel().setBlockAndUpdate(s.depart.offset(x, 3 + y, z), Blocks.STONE.defaultBlockState());
                }
            }
        }
    }

    @GameTest(template = "empty")
    public static void spaceStepClimbsAStep(GameTestHelper h) {
        try (Piste s = new Piste(h, ESPACE)) {
            for (int i = 4; i <= 12; i++) {
                for (int x = -1; x <= 1; x++) {
                    h.getLevel().setBlockAndUpdate(s.depart.offset(x, 0, i), Blocks.STONE.defaultBlockState());
                }
            }
            PasEspace.faire(s.p);
            check(h, s.avance() > 7 && Math.abs(s.monte() - 1) < .01, "on the step: " + s.avance() + ", " + s.monte());
        }
        h.succeed();
    }

    @GameTest(template = "empty", batch = "formations", timeoutTicks = 400)
    public static void spaceStepDoesNotLeaveAPrison(GameTestHelper h) {
        FormationScene.play(h, "pas_prison", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, new BlockPos(0, 0, 1));
            s.run(owner, FormationScene.formation("five_elements_prison"), BlockPos.ZERO, 3);
            ServerPlayer captive = s.player("captive", FormationLevel.NOVICE, new BlockPos(0, 0, 2));
            royaume(captive, ESPACE);
            captive.moveTo(captive.getX(), captive.getY(), captive.getZ(), Direction.SOUTH.toYRot(), 0);
            s.ticks(40);
            check(h, captive.hasData(CTDAttachments.CONFINEMENT), "held by the prison");
            double avant = captive.getZ();
            float qi = ReserveQi.valeur(captive);
            PasEspace.faire(captive);
            check(h, captive.getZ() == avant, "does not leave: " + (captive.getZ() - avant));
            check(h, ReserveQi.valeur(captive) == qi, "and pays nothing");
        });
    }

    // LA FOUDRE DIVINE

    private static final int FOUDRE = 10;
    /** Assez de coups pour que la foudre tombe : sinon, moins d'une chance sur un milliard. */
    private static final int COUPS = 60;

    private static Zombie zombie(GameTestHelper h, ServerPlayer p, double x) {
        Zombie zombie = CombatGameTests.mob(h, EntityType.ZOMBIE, p, x, 1.5);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        zombie.setHealth(1000);
        return zombie;
    }

    /** Coups portés en tombant, donc critiques, ou bien au sol. */
    private static void frapper(ServerPlayer p, LivingEntity cible, boolean critique) {
        p.setDeltaMovement(Vec3.ZERO);
        p.setSprinting(false);
        for (int i = 0; i < COUPS; i++) {
            p.setOnGround(!critique);
            p.fallDistance = critique ? 1 : 0;
            ((net.ctd.ctdmod.mixin.LivingEntityAccessor) p).ctdmod$setAttackStrengthTicker(1000);
            cible.invulnerableTime = 0;
            p.attack(cible);
        }
    }

    private static void foudre(GameTestHelper h, int royaume, boolean critique, boolean attendue) {
        ServerPlayer p = CombatGameTests.player(h);
        royaume(p, royaume);
        Zombie zombie = zombie(h, p, 0);
        frapper(p, zombie, critique);
        float apres = zombie.getHealth();
        check(h, apres < 1000, "the blows land");
        h.runAfterDelay(2, () -> {
            float perdu = apres - zombie.getHealth();
            check(h, attendue ? perdu > 1 : perdu <= 0, "lightning took " + perdu);
            zombie.discard();
            h.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void criticalHitsCallLightning(GameTestHelper h) {
        foudre(h, FOUDRE, true, true);
    }

    @GameTest(template = "empty")
    public static void otherHitsCallNoLightning(GameTestHelper h) {
        foudre(h, FOUDRE, false, false);
    }

    @GameTest(template = "empty")
    public static void lightningNeedsTribulationTranscendence(GameTestHelper h) {
        foudre(h, FOUDRE - 1, true, false);
    }

    // L'AURA DE SUPPRESSION

    private static final int AURA = 11;

    /** Ce que perd la victime d'un coup de 10 donné par cette créature. */
    private static float coup(LivingEntity attaquant, LivingEntity victime) {
        victime.setHealth(victime.getMaxHealth());
        victime.invulnerableTime = 0;
        float avant = victime.getHealth();
        victime.hurt(attaquant.damageSources().mobAttack(attaquant), 10);
        return avant - victime.getHealth();
    }

    @GameTest(template = "empty", batch = "aura")
    public static void auraWeakensMonstersNearby(GameTestHelper h) {
        ServerPlayer p = player(h, AURA - 1);
        p.setPos(h.absoluteVec(new Vec3(4, 2, 4)));
        Zombie zombie = zombie(h, p, 1);
        Cow vache = CombatGameTests.mob(h, EntityType.COW, p, -1, 1);
        AuraSuppression.battre(p);
        check(h, !zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "nothing before Dao Refinement");
        float plein = coup(zombie, vache);
        royaume(p, AURA);
        AuraSuppression.battre(p);
        check(h, zombie.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "monsters are slowed");
        check(h, !vache.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "cattle is not");
        float faible = coup(zombie, vache);
        check(h, Math.abs(faible - plein * AuraSuppression.DEGATS_ENNEMIS) < .01, "30% less: " + faible + " of " + plein);
        zombie.setPos(zombie.position().add(0, AuraSuppression.RAYON + 2, 0));
        check(h, Math.abs(coup(zombie, vache) - plein) < .01, "not from farther away");
        royaume(p, 1);
        zombie.discard();
        vache.discard();
        h.succeed();
    }

    @GameTest(template = "empty", batch = "formations", timeoutTicks = 400)
    public static void auraHelpsGuestsAndSparesPassersBy(GameTestHelper h) {
        FormationScene.play(h, "aura", s -> {
            ServerPlayer maitre = s.player("maitre", FormationLevel.GRANDMASTER, new BlockPos(0, 0, 1));
            ServerPlayer autre = s.player("autre", FormationLevel.NOVICE, new BlockPos(0, 0, 3));
            royaume(maitre, AURA);
            royaume(autre, 3);
            autre.removeData(CTDAttachments.RESERVE_MANQUANTE);
            ReserveQi.consommer(autre, 50);
            float avant = ReserveQi.valeur(autre);

            AuraSuppression.battre(autre);
            AuraSuppression.battre(maitre);
            check(h, ReserveQi.valeur(autre) == avant, "a stranger gets nothing");
            check(h, !autre.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "and is left alone");

            maitre.setLastHurtByMob(autre);
            AuraSuppression.battre(maitre);
            check(h, autre.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "unless they fight");
            autre.removeAllEffects();

            GuestActions.add(maitre, autre.getGameProfile().getName());
            check(h, Invitations.isGuestOf(autre, maitre.getUUID()), "invited");
            AuraSuppression.battre(maitre);
            check(h, !autre.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "a guest is spared");
            AuraSuppression.battre(autre);
            check(h, ReserveQi.valeur(autre) == avant, "but still waits after spending Qi");
            autre.setData(CTDAttachments.RESERVE_PAUSE, 0);
            AuraSuppression.battre(autre);
            float gain = ReserveQi.valeur(autre) - avant;
            float attendu = ReserveQi.max(autre) * 20 / CultivationSettings.RESERVE_TICKS_REPOS * AuraSuppression.RECHARGE_ALLIES;
            check(h, Math.abs(gain - attendu) < .01, "then recovers faster: " + gain);
        });
    }
}
