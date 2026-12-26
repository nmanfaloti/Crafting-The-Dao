package net.ctd.ctdmod.combat.mastery;

import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.foe.CombatFoe;
import net.ctd.ctdmod.combat.foe.TrainingDummy;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.combat.style.CombatStyle;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.PlayerStyles;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.network.MasteryNewsPayload;
import net.ctd.ctdmod.network.MasteryNewsPayload.News;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** What players make of their styles: it listens to their {@link Deeds}, gives points and levels, and tells what these open. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class StyleMastery {
    private StyleMastery() {
    }

    // ------------------------------------------------------------------ what a level opens

    /** The level of someone in a style. The plain fight has none. */
    public static MasteryLevel level(Player player, String style) {
        return StyleKnowledge.of(player).progress(style).level();
    }

    /** Whether someone may use the secret technique of this style. Those who are no player always do. */
    public static boolean opensSecret(LivingEntity body, String style) {
        return !(body instanceof Player player) || level(player, style).reaches(MasteryLevel.MASTER);
    }

    /** The secret technique of this style as someone does it, whether they may or not. */
    public static Optional<TechniqueProfile> secret(LivingEntity body, String style, CombatStyle rules) {
        return body instanceof Player player && level(player, style).reaches(MasteryLevel.UNITY) ? rules.mastery().secret().or(rules::secret) : rules.secret();
    }

    /** Ticks before someone can do this technique again. */
    public static int rest(LivingEntity body, String style, CombatStyle rules, TechniqueProfile technique) {
        boolean sooner = body instanceof Player player && level(player, style).reaches(MasteryLevel.ADEPT) && rules.technique().filter(technique::equals).isPresent();
        return sooner ? Math.round(technique.rest() * MasteryRules.of(body.registryAccess()).rest()) : technique.rest();
    }

    /** The trial that waits for someone, once they have the points for it. */
    public static Optional<Trial> trial(Player player, String style) {
        CombatStyle rules = CombatStyles.get(player.registryAccess(), style);
        StyleProgress progress = StyleKnowledge.of(player).progress(style);
        MasteryLevel next = progress.level().next();
        return rules == null || next == null || progress.points() < MasteryRules.of(player.registryAccess()).asks(next) ? Optional.empty() : Optional.ofNullable(rules.mastery().trials().get(next));
    }

    // ------------------------------------------------------------------ what they do

    @SubscribeEvent
    static void onDeed(DeedEvent event) {
        ServerPlayer player = event.player();
        String style = Fighter.of(player).style();
        // nothing to learn from friends, nor without a style
        if (event.other() instanceof Player || !StyleKnowledge.of(player).knows(style)) {
            return;
        }
        MasteryJournal journal = player.getData(CTDAttachments.MASTERY_JOURNAL);
        boolean still = isStill(event.other());
        // the points come first: the deed that fills the bar does not count for the trial it opens
        Trial waiting = trial(player, style).orElse(null);
        if (isEnemy(event.other())) {
            reward(player, journal, style, event, still);
        }
        if (waiting != null && !still) {
            journal.attempt(style, waiting).see(event, journal.now());
            follow(player, journal, style, waiting);
        }
    }

    private static boolean isEnemy(@Nullable LivingEntity other) {
        return other instanceof Enemy || other instanceof CombatFoe;
    }

    /** Whether they are there to be struck. */
    private static boolean isStill(@Nullable LivingEntity other) {
        return other instanceof TrainingDummy || other instanceof WanderingCultivator foe && foe.isIdle();
    }

    private static void reward(ServerPlayer player, MasteryJournal journal, String style, DeedEvent event, boolean still) {
        MasteryRules rules = MasteryRules.of(player.registryAccess());
        String deed = name(event, still);
        int points = journal.weigh(rules, deed);
        if (!event.deed().equals(Deed.DEFEAT)) {
            points = journal.take(rules, event.other(), points);
        }
        StyleProgress progress = StyleKnowledge.of(player).progress(style);
        if (still) {
            points = Math.min(points, rules.asks(rules.dummiesTo()) - progress.points());
        }
        if (points > 0 && progress.level() != MasteryLevel.UNITY) {
            tell(player, new MasteryNewsPayload(News.GAIN, style, deed, points, 0));
            settle(player, style, new StyleProgress(progress.level(), progress.points() + points));
        }
    }

    /** Defeating a cultivator is worth what they are. */
    private static String name(DeedEvent event, boolean still) {
        return event.deed().equals(Deed.DEFEAT) && !still && event.other() instanceof WanderingCultivator foe ? event.deed().name() + "_" + foe.skill().getSerializedName() : event.deed().name();
    }

    /** Keeps what they have now, and the levels that need nothing more. */
    private static void settle(ServerPlayer player, String style, StyleProgress progress) {
        MasteryLevel before = level(player, style);
        PlayerStyles styles = StyleKnowledge.of(player);
        Trial waited = trial(player, style).orElse(null);
        CombatStyle rules = CombatStyles.get(player.registryAccess(), style);
        MasteryLevel level = progress.level();
        MasteryRules numbers = MasteryRules.of(player.registryAccess());
        while (level.next() != null && progress.points() >= numbers.asks(level.next()) && !rules.mastery().trials().containsKey(level.next())) {
            level = level.next();
        }
        StyleKnowledge.set(player, styles.with(style, new StyleProgress(level, progress.points())));
        if (level != before) {
            tell(player, new MasteryNewsPayload(News.LEVEL, style, level.getSerializedName(), 0, 0));
        }
        if (trial(player, style).filter(trial -> trial != waited).isPresent()) {
            tell(player, new MasteryNewsPayload(News.OPENED, style, level.next().getSerializedName(), 0, 0));
        }
    }

    /** Tells how the attempt goes, and gives the level once it is won. */
    private static void follow(ServerPlayer player, MasteryJournal journal, String style, Trial trial) {
        Trial.Attempt attempt = journal.attempt(style, trial);
        int done = attempt.done();
        if (attempt.isWon()) {
            StyleProgress progress = StyleKnowledge.of(player).progress(style);
            journal.forget();
            tell(player, new MasteryNewsPayload(News.TRIAL, style, "", trial.count(), trial.count()));
            settle(player, style, new StyleProgress(progress.level().next(), progress.points()));
        } else if (done != journal.told()) {
            journal.tell(done);
            tell(player, new MasteryNewsPayload(News.TRIAL, style, "", done, trial.count()));
        }
    }

    private static void tell(ServerPlayer player, MasteryNewsPayload news) {
        if (player.connection != null && player.connection.hasChannel(MasteryNewsPayload.TYPE)) {
            PacketDistributor.sendToPlayer(player, news);
        }
    }

    // ------------------------------------------------------------------ time, and what the game tells

    @SubscribeEvent
    static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tick(player);
        }
    }

    public static void tick(ServerPlayer player) {
        MasteryJournal journal = player.getData(CTDAttachments.MASTERY_JOURNAL);
        journal.pass();
        String style = Fighter.of(player).style();
        trial(player, style).ifPresent(trial -> {
            journal.attempt(style, trial).pass(journal.now());
            follow(player, journal, style, trial);
        });
    }

    /** After all that may keep them alive. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void onDeath(LivingDeathEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player) {
            Deeds.tell(player, Deed.DEFEAT, event.getEntity());
        }
    }

    @SubscribeEvent
    static void onWounded(LivingDamageEvent.Post event) {
        if (event.getNewDamage() > 0) {
            Deeds.tell(event.getEntity(), Deed.WOUNDED, event.getSource().getEntity() instanceof LivingEntity other ? other : null);
        }
    }
}
