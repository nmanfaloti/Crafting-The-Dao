package net.ctd.ctdmod.client.combat.mastery;

import java.util.ArrayList;
import java.util.List;

import net.ctd.ctdmod.combat.mastery.Deed;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.network.MasteryNewsPayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;

/** What the server has told lately of the mastery of the player. */
public final class MasteryNews {
    private static final int GAIN_MS = 1600;
    private static final int MOST_GAINS = 2;
    private static final int SPARKS = 28;
    /** Where the weapon is: above the feet and ahead, in blocks, and to the right, in degrees. */
    private static final double HAND = 1;
    private static final double AHEAD = 0.8;
    private static final float ASIDE = 35;

    /** Points just earned, and since when. */
    record Gain(Component text, long since) {
        float age() {
            return (Util.getMillis() - since) / (float) GAIN_MS;
        }
    }

    /** How the trial of a style goes. */
    record Tried(String style, int done, int most) {
    }

    private static final Tried NOTHING = new Tried("", 0, 0);

    private static final List<Gain> GAINS = new ArrayList<>();
    private static Tried tried = NOTHING;

    private MasteryNews() {
    }

    public static void hear(MasteryNewsPayload news) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        switch (news.news()) {
            case GAIN -> {
                GAINS.add(new Gain(Component.translatable("combat.ctdmod.mastery.gain", news.count(), new Deed(news.about()).title()), Util.getMillis()));
                if (GAINS.size() > MOST_GAINS) {
                    GAINS.removeFirst();
                }
            }
            case LEVEL -> {
                tried = NOTHING;
                MasteryAnnouncement.show(news.style(), MasteryLevel.CODEC.byName(news.about(), MasteryLevel.INITIATE));
                sparkle(player);
                player.playSound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 0.7f, 1.1f);
            }
            case OPENED -> {
                tried = NOTHING;
                player.displayClientMessage(Component.translatable("message.ctdmod.mastery.opened", MasteryWords.trial(MasteryLevel.CODEC.byName(news.about(), MasteryLevel.MASTER)), MasteryKeys.PAGE.getTranslatedKeyMessage()), true);
                player.playSound(SoundEvents.BELL_BLOCK, 0.6f, 1.2f);
            }
            case TRIAL -> {
                if (news.count() > 0 && news.count() < news.most() || tried.done() > 0) {
                    player.playSound(news.count() == 0 ? SoundEvents.AMETHYST_BLOCK_BREAK : SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 0.9f + 0.6f * news.count() / Math.max(1, news.most()));
                }
                tried = new Tried(news.style(), news.count(), news.most());
            }
        }
    }

    /** Light springs from the weapon. */
    private static void sparkle(LocalPlayer player) {
        Vec3 hand = player.position().add(0, HAND, 0).add(Vec3.directionFromRotation(0, player.getYRot() + ASIDE).scale(AHEAD));
        for (int i = 0; i < SPARKS; i++) {
            player.level().addParticle(ParticleTypes.WAX_ON, hand.x, hand.y + 0.5 * i / SPARKS, hand.z, 2 * player.getRandom().nextGaussian(), 1 + 2 * player.getRandom().nextFloat(), 2 * player.getRandom().nextGaussian());
        }
    }

    static List<Gain> gains() {
        GAINS.removeIf(gain -> gain.age() >= 1);
        return GAINS;
    }

    /** Times done in the trial of this style, 0 when nothing is told. */
    static int done(String style) {
        return tried.style().equals(style) ? tried.done() : 0;
    }

    static void forget() {
        GAINS.clear();
        tried = NOTHING;
    }
}
