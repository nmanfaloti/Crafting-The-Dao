package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;
import static net.ctd.ctdmod.gametest.FormationScene.*;

import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.formation.*;
import net.ctd.ctdmod.formation.effect.*;
import net.ctd.ctdmod.formation.teleportation.*;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.*;

/** How many formations can be linked to another one. Nothing here depends on chance, see {@link FormationScene}. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class FormationLinksGameTests {
    private static final BlockPos CENTER = new BlockPos(4, 2, 4);
    private static final int IN_A_ROW = 6, GAP = 4;

    /** Where the formations to link are, away from the first one. */
    private static BlockPos place(int i) { return new BlockPos(12 + i % IN_A_ROW * GAP, 2, i / IN_A_ROW * GAP); }

    private static ItemStack engravedOn(FormationRunner formation, ServerPlayer owner) {
        ItemStack stone = CTDItems.VOID_STONE.stack(1);
        SpatialLinker.engrave(formation, owner, stone);
        return stone;
    }

    private static void teleportation(FormationScene s, FormationLevel mastery, int tried, int expected) {
        ServerPlayer owner = s.player(mastery.getSerializedName(), mastery, CENTER);
        FormationRunner from = s.build(owner, formation("teleportation"), CENTER, 1, 0).runner();
        for (int i = 0; i < tried; i++) {
            SpatialLinker.use(from, owner, engravedOn(s.core(owner, formation("teleportation"), place(i)).runner(), owner));
        }
        int links = SpatialLinks.of(from).all().size();
        check(s.h, links == expected, mastery + ": " + links + " destinations instead of " + expected);
        s.clear();
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void teleportationHasMoreDestinationsAtEachLevel(GameTestHelper h) {
        play(h, "places", s -> {
            teleportation(s, FormationLevel.NOVICE, 3, 1);
            teleportation(s, FormationLevel.INTERMEDIATE, 4, 2);
            teleportation(s, FormationLevel.ADVANCED, 6, 4);
            teleportation(s, FormationLevel.GRANDMASTER, 30, 30);
        });
    }

    private static void protection(FormationScene s, FormationLevel mastery, int expected) {
        ServerPlayer owner = s.player(mastery.getSerializedName(), mastery, CENTER);
        FormationRunner protection = s.run(owner, formation("great_protection"), CENTER, 3);
        ProtectorEffect effect = (ProtectorEffect) protection.effect();
        for (int i = 0; i < expected + 2; i++) {
            owner.setItemInHand(InteractionHand.MAIN_HAND,
                    engravedOn(s.core(owner, formation("qi_gathering"), place(i)).runner(), owner));
            effect.useCenter(protection, owner);
        }
        int links = effect.linkedTo(protection).size(), helped = effect.protectedBy(protection).size();
        check(s.h, links == expected && helped == expected,
                mastery + ": " + links + " links, " + helped + " with an effect, instead of " + expected);
        s.clear();
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void greatProtectionLinksSixteenThenThirtyTwo(GameTestHelper h) {
        play(h, "links", s -> {
            protection(s, FormationLevel.ADVANCED, 16);
            protection(s, FormationLevel.GRANDMASTER, 32);
        });
    }
}
