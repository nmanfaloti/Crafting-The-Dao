package net.ctd.ctdmod.formation;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** Lets the friends of a formation feed it with the Qi of their cultivation instead of crystals. */
public final class QiGift {
    /** Name of the key that gives Qi, also needed by the texts of the server. */
    public static final String KEY = "key.ctdmod.formation_qi";
    /** Ticks between two gifts while the key is held. */
    public static final int INTERVAL_TICKS = 10;
    /** Share of the most Qi the player can hold given each time. */
    public static final float SHARE = 0.1f;
    /** What a gift is worth, in ticks of normal use for a novice: as much as a mortal crystal. */
    private static final int GIFT_TICKS = 10 * 60 * 20;
    private static final int MAX_GIFTS = 6;
    /** The most a formation can hold. */
    public static final int MAX_TICKS = MAX_GIFTS * GIFT_TICKS;
    private static final String MESSAGE = "message.ctdmod.formation.qi_gift.";
    private static final String COOLDOWN = "qi_gift";
    /** A little less than the time between two gifts, for those that come early. */
    private static final int COOLDOWN_TICKS = INTERVAL_TICKS - 3;

    private QiGift() {
    }

    public static Component keyName() {
        return Component.keybind(KEY);
    }

    /** Gives some Qi to the formation whose centre a player looks at, and tells them the result. */
    public static void give(ServerPlayer player) {
        FormationRunner formation = FormationCenter.lookedAtBy(player).orElse(null);
        if (formation == null || !Cooldowns.start(player, COOLDOWN, COOLDOWN_TICKS)) {
            return;
        }
        if (!FormationFriends.isFriend(formation, player)) {
            FormationRunner.tell(player, Component.translatable(MESSAGE + "stranger"));
            return;
        }
        if (!formation.needsFuel()) {
            FormationRunner.tell(player, Component.translatable(MESSAGE + "useless"));
            return;
        }
        QiPrice price = QiPrice.ofCultivation(player, SHARE);
        if (!price.isPayable()) {
            price.refuse();
        } else if (!formation.addQi(GIFT_TICKS)) {
            FormationRunner.tell(player, Component.translatable(MESSAGE + "full"));
        } else {
            price.pay();
            player.level().playSound(null, formation.core(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS);
            FormationRunner.tell(player, Component.translatable(MESSAGE + "given", (int) price.qi(),
                    formation.duration()));
        }
    }
}
