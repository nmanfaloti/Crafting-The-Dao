package net.ctd.ctdmod.village.murim.talk;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.sect.Sect;
import net.ctd.ctdmod.village.murim.duel.Duels;
import net.ctd.ctdmod.village.murim.folk.VillageLife;
import net.ctd.ctdmod.village.murim.folk.Villages;
import net.ctd.ctdmod.village.murim.notable.Notable;
import net.ctd.ctdmod.village.murim.notable.Notables;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Who talks with whom. The server knows what can be answered: it is only told the number of the answer. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class Talks {
    private static final Map<UUID, Talk> NOW = new HashMap<>();
    private static final double SEEN = 48;
    /** So that no answer is for a page that is gone. */
    private static int pages;

    private static final class Talk {
        private final Scene scene;
        private final TalkScript script;
        private int page;
        private List<Choice> choices = List.of();

        private Talk(Scene scene, TalkScript script) {
            this.scene = scene;
            this.script = script;
        }
    }

    private Talks() {
    }

    // ------------------------------------------------------------------ how it begins
    @SubscribeEvent
    static void onInteract(PlayerInteractEvent.EntityInteract event) {
        Entity one = event.getTarget();
        boolean isKnown = one instanceof Villager villager && Notables.role(villager).isPresent();
        if (event.getEntity().isSpectator() || event.getEntity().isSecondaryUseActive() && !isKnown) {
            return;
        }
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player && one instanceof Mob mob && begin(player, mob) || isKnown) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
        }
    }

    /** @return whether they have something to say */
    public static boolean begin(ServerPlayer player, Mob other) {
        Optional<Scene> scene = Villages.of(other).map(village -> new Scene(player.serverLevel(), player, other, village)).filter(Talks::canGoOn);
        Optional<TalkScript> script = scene.flatMap(Talks::script);
        if (script.isEmpty()) {
            return false;
        }
        Talk talk = new Talk(scene.get(), script.get());
        NOW.put(player.getUUID(), talk);
        turn(talk, Optional.empty(), TalkScript.START);
        if (Acquaintances.of(other).respects().contains(player.getUUID()) || other instanceof WanderingCultivator && scene.get().village().chronicle().isFriend(player)) {
            salute(other);
        }
        other.setData(CTDAttachments.ACQUAINTANCES, Acquaintances.of(other).meet(player.getUUID()));
        return true;
    }

    private static Optional<TalkScript> script(Scene scene) {
        var registries = scene.level().registryAccess();
        return Notables.role(scene.other()).flatMap(role -> Notable.of(registries, role)).map(Notable::talk)
                .or(() -> scene.rank().map(rank -> VillageLife.of(registries).duel().talk())).flatMap(id -> TalkScript.of(registries, id));
    }

    // ------------------------------------------------------------------ how it goes on
    private static void turn(Talk talk, Optional<Component> line, String name) {
        TalkScript.Page page = talk.script.pages().get(name);
        if (page == null) {
            CTDMod.LOGGER.error("No page {} for what {} says", name, talk.scene.other());
            end(talk);
            return;
        }
        List<Choice> choices = new ArrayList<>();
        page.replies().forEach(reply -> reply.offer(talk.scene).forEach(choice -> choices.add(choice.cheaper(talk.scene))));
        talk.choices = choices;
        talk.page = ++pages;
        Component said = line.orElseGet(() -> page.say(talk.scene));
        send(talk.scene.player(), new SpeechPayload(talk.page, Notables.name(talk.scene.level(), talk.scene.other()), title(talk.scene), said,
                choices.stream().map(choice -> new SpeechPayload.Option(choice.text(), choice.icon(), choice.price().map(Price::stack).orElse(ItemStack.EMPTY), refusal(talk.scene, choice))).toList()));
    }

    private static Component title(Scene scene) {
        return Notables.role(scene.other()).<Component>map(role -> Component.translatable(Notable.key(role)))
                .orElseGet(() -> scene.other() instanceof WanderingCultivator one ? one.member().map(place -> Sect.title(place.sect(), place.rank())).orElse(Component.empty()) : Component.empty());
    }

    private static Optional<Component> refusal(Scene scene, Choice choice) {
        return choice.refusal().or(() -> choice.price().filter(price -> price.missing(scene.player()) > 0).map(price -> price.refusal(scene.player())));
    }

    /** @param number of the answer, or anything else to go */
    public static void answer(ServerPlayer player, int page, int number) {
        Talk talk = NOW.get(player.getUUID());
        if (talk == null || talk.page != page) {
            return;
        }
        if (number < 0 || number >= talk.choices.size() || !canGoOn(talk.scene)) {
            end(talk);
            return;
        }
        Choice choice = talk.choices.get(number);
        if (refusal(talk.scene, choice).isPresent()) {
            return;
        }
        Choice.Outcome outcome = choice.does().get();
        if (outcome.isDone()) {
            choice.price().ifPresent(price -> price.take(player));
        }
        // What it did may have ended it
        if (NOW.get(player.getUUID()) == talk) {
            outcome.page().ifPresentOrElse(next -> turn(talk, outcome.line(), next), () -> end(talk));
        }
    }

    private static void end(Talk talk) {
        if (NOW.remove(talk.scene.player().getUUID(), talk)) {
            send(talk.scene.player(), new TalkEndPayload());
        }
    }

    /** Unless their game does not know the mod: that of the players of the tests. */
    private static void send(ServerPlayer player, CustomPacketPayload what) {
        if (player.connection != null && player.connection.hasChannel(what.type())) {
            PacketDistributor.sendToPlayer(player, what);
        }
    }

    /** What the player can answer now, for the tests. */
    public static List<Choice> choices(ServerPlayer player) {
        return Optional.ofNullable(NOW.get(player.getUUID())).map(talk -> talk.choices).orElse(List.of());
    }

    public static int page(ServerPlayer player) {
        return Optional.ofNullable(NOW.get(player.getUUID())).map(talk -> talk.page).orElse(0);
    }

    // ------------------------------------------------------------------ when it cannot
    private static boolean canGoOn(Scene scene) {
        Mob other = scene.other();
        double far = VillageLife.of(scene.level().registryAccess()).hearing();
        return other.isAlive() && scene.player().isAlive() && !scene.player().isSpectator() && other.level() == scene.player().level() && other.distanceToSqr(scene.player()) <= far * far && !other.isSleeping()
                && other.getTarget() == null && !isHurt(other) && !isHurt(scene.player()) && !isHiding(other) && !Duels.isBusy(other);
    }

    private static boolean isHurt(LivingEntity one) {
        return one.hurtTime > 0;
    }

    private static boolean isHiding(Mob one) {
        return one instanceof Villager villager && (villager.getBrain().isActive(Activity.HIDE) || villager.getBrain().isActive(Activity.PANIC));
    }

    public static boolean isTalking(Mob one) {
        return NOW.values().stream().anyMatch(talk -> talk.scene.other() == one);
    }

    @SubscribeEvent
    static void onTick(ServerTickEvent.Post event) {
        for (Talk talk : List.copyOf(NOW.values())) {
            if (canGoOn(talk.scene) && !talk.scene.player().hasDisconnected()) {
                listen(talk.scene.other(), talk.scene.player());
            } else {
                end(talk);
            }
        }
    }

    /** They stay there and look at who talks with them. */
    private static void listen(Mob one, ServerPlayer player) {
        one.getNavigation().stop();
        one.getLookControl().setLookAt(player, one.getMaxHeadYRot(), one.getMaxHeadXRot());
        if (one instanceof Villager villager) {
            villager.getBrain().eraseMemory(MemoryModuleType.WALK_TARGET);
            villager.getBrain().setMemory(MemoryModuleType.LOOK_TARGET, new EntityTracker(player, true));
        }
    }

    /** Hands joined, for all those who are near. */
    public static void salute(Mob one) {
        SalutePayload what = new SalutePayload(one.getId());
        ((ServerLevel) one.level()).players().stream().filter(player -> player.distanceToSqr(one) < SEEN * SEEN).forEach(player -> send(player, what));
    }

    @SubscribeEvent
    static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        NOW.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    static void onStop(ServerStoppedEvent event) {
        NOW.clear();
    }
}
