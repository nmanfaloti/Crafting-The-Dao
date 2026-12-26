package net.ctd.ctdmod.gametest;

import static net.ctd.ctdmod.gametest.CombatGameTests.check;
import static net.ctd.ctdmod.gametest.FormationScene.*;

import java.lang.reflect.Method;
import java.util.*;

import net.ctd.ctdmod.formation.*;
import net.ctd.ctdmod.formation.guest.*;
import net.ctd.ctdmod.menu.FormationMenu;
import net.ctd.ctdmod.network.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.gametest.*;
import net.neoforged.neoforge.network.connection.ConnectionType;

/** The guests, changed from the list of the formations. Nothing here depends on chance, see {@link FormationScene}. */
@GameTestHolder("ctdmod")
@PrefixGameTestTemplate(false)
public class GuestGameTests {
    /** What the server does with what a client sends, once it went through the network. */
    private static void send(ServerPlayer from, SectGuestEditPayload sent) {
        try {
            RegistryFriendlyByteBuf wire = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), from.registryAccess(), ConnectionType.NEOFORGE);
            SectGuestEditPayload.STREAM_CODEC.encode(wire, sent);
            Method handle = SectGuestEditPayload.class.getDeclaredMethod("handle", Player.class);
            handle.setAccessible(true);
            handle.invoke(SectGuestEditPayload.STREAM_CODEC.decode(wire), from);
        } catch (ReflectiveOperationException wrong) {
            throw new IllegalStateException(wrong);
        }
    }

    private static Map<UUID, Guest> guests(ServerPlayer owner) { return GuestLists.of(owner.server).guestsOf(owner.getUUID()); }
    private static String name(ServerPlayer player) { return player.getGameProfile().getName(); }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void guestsChangeFromTheList(GameTestHelper h) {
        play(h, "gst", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, FormationGameTests.INSIDE);
            ServerPlayer friend = s.player("friend", FormationLevel.GRANDMASTER, FormationGameTests.INSIDE_TOO);
            send(owner, SectGuestEditPayload.invite(name(friend)));
            check(h, guests(owner).containsKey(friend.getUUID()), "invited without any formation");
            check(h, Invitations.isGuestOf(friend, owner.getUUID()), "and the guest knows");
            check(h, guests(owner).get(friend.getUUID()).rights().equals(GuestRight.USUAL), "with the usual rights");

            FormationRunner runner = s.run(owner, formation("qi_gathering"), FormationGameTests.CORE, 3);
            FormationMenu.open(runner, owner);
            FormationMenu menu = (FormationMenu) owner.containerMenu;
            menu.toggleRight(friend.getUUID(), GuestRight.STORAGE);
            check(h, !guests(owner).get(friend.getUUID()).rights().contains(GuestRight.STORAGE), "the screen of a formation changes the same list");
            for (GuestRight right : GuestRight.values()) {
                boolean had = guests(owner).get(friend.getUUID()).rights().contains(right);
                send(owner, SectGuestEditPayload.toggle(friend.getUUID(), right));
                check(h, guests(owner).get(friend.getUUID()).rights().contains(right) != had, right + " changes");
                check(h, Invitations.rightsFrom(friend, owner.getUUID()).orElseThrow().contains(right) != had, right + " changes for the guest");
            }
            send(owner, SectGuestEditPayload.remove(friend.getUUID()));
            check(h, guests(owner).isEmpty(), "taken away");
            s.ticks(Invitations.GRACE_SECONDS * 20 + 1);
            check(h, !Invitations.isGuestOf(friend, owner.getUUID()), "and an enemy after the time to go away");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void guestsAreRefused(GameTestHelper h) {
        play(h, "gsr", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, FormationGameTests.INSIDE);
            ServerPlayer friend = s.player("friend", FormationLevel.GRANDMASTER, FormationGameTests.INSIDE_TOO);
            ServerPlayer other = s.player("other", FormationLevel.GRANDMASTER, FormationGameTests.CORE);
            send(owner, SectGuestEditPayload.invite("nobody_at_all"));
            send(owner, SectGuestEditPayload.invite(name(owner)));
            check(h, guests(owner).isEmpty(), "neither someone away nor oneself");
            send(owner, SectGuestEditPayload.invite(name(friend)));
            Map<UUID, Guest> before = Map.copyOf(guests(owner));
            send(owner, SectGuestEditPayload.invite(name(friend)));
            check(h, guests(owner).equals(before), "only once");
            send(other, SectGuestEditPayload.remove(friend.getUUID()));
            send(other, SectGuestEditPayload.toggle(friend.getUUID(), GuestRight.COMMAND));
            check(h, guests(owner).equals(before) && guests(other).isEmpty(), "no one changes the list of another");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 6000, batch = "formations")
    public static void guestListGetsFull(GameTestHelper h) {
        play(h, "gsf", s -> {
            ServerPlayer owner = s.player("owner", FormationLevel.GRANDMASTER, FormationGameTests.INSIDE);
            ServerPlayer friend = s.player("friend", FormationLevel.GRANDMASTER, FormationGameTests.INSIDE_TOO);
            List<UUID> many = new ArrayList<>();
            try {
                Method add = GuestLists.class.getDeclaredMethod("add", UUID.class, String.class, UUID.class, String.class);
                add.setAccessible(true);
                for (int i = 0; i < GuestActions.MAX_GUESTS; i++) {
                    many.add(new UUID(0, i + 1));
                    add.invoke(GuestLists.of(owner.server), owner.getUUID(), name(owner), many.get(i), "guest" + i);
                }
            } catch (ReflectiveOperationException wrong) {
                throw new IllegalStateException(wrong);
            }
            send(owner, SectGuestEditPayload.invite(name(friend)));
            check(h, !guests(owner).containsKey(friend.getUUID()), "no room for one more");
            RegistryFriendlyByteBuf wire = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), owner.registryAccess(), ConnectionType.NEOFORGE);
            SectGuestsPayload whole = new SectGuestsPayload(Map.copyOf(guests(owner)), Optional.of(Component.literal("told")));
            SectGuestsPayload.STREAM_CODEC.encode(wire, whole);
            check(h, SectGuestsPayload.STREAM_CODEC.decode(wire).equals(whole), "a full list goes through the network");
            send(owner, SectGuestEditPayload.remove(many.get(0)));
            send(owner, SectGuestEditPayload.invite(name(friend)));
            check(h, guests(owner).containsKey(friend.getUUID()), "there is room again");
            many.forEach(one -> GuestActions.remove(owner, one));
        });
    }
}
