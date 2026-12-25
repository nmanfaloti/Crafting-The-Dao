package net.ctd.ctdmod.combat;

import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameMastery;
import net.ctd.ctdmod.alchemy.flame.FlameTemper;
import net.ctd.ctdmod.alchemy.flame.PlayerFlame;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.WeaponTemperPayload;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

/**
 * A weapon that burns with the flame of who holds it. It only burns in the hand, and the same weapon taken back still does.
 *
 * @param power share of what the flame can give, 0 to 1
 * @param until game time at which it goes out
 */
public record WeaponTemper(Holder.Reference<AlchemyFlame> flame, float power, Item weapon, long until) {
    public static final int TICKS = 200;
    /** What it costs, as a share of all the Qi. */
    private static final float QI = 0.08f;
    /** How far it is seen from, in blocks. */
    private static final double SEEN = 64;

    /** The flame on what someone holds, or nothing. */
    @Nullable
    public static WeaponTemper on(@Nullable LivingEntity body) {
        Fighter fighter = Fighter.of(body);
        WeaponTemper temper = fighter == null ? null : fighter.temper();
        return temper != null && body.level().getGameTime() < temper.until && body.getMainHandItem().is(temper.weapon) ? temper : null;
    }

    /** Sets the weapon of a player on fire, if they can, and tells them why if they cannot. */
    static void light(ServerPlayer player) {
        Fighter fighter = Fighter.of(player);
        if (!fighter.isFree() || fighter.isBroken() || on(player) != null) {
            return;
        }
        Optional<Holder.Reference<AlchemyFlame>> flame = PlayerFlame.of(player);
        if (flame.isEmpty()) {
            return;
        }
        Optional<Component> refusal = PlayerFlame.refusal(player, flame.get().value())
                .or(() -> CombatQi.canPay(player, QI) ? Optional.empty() : Optional.of(Component.translatable("message.ctdmod.combat.no_qi")));
        if (refusal.isPresent()) {
            player.displayClientMessage(refusal.get(), true);
            return;
        }
        float power = FlameMastery.of(player, flame.get().value());
        CombatQi.spend(player, QI);
        fighter.setTemper(new WeaponTemper(flame.get(), power, player.getMainHandItem().getItem(), player.level().getGameTime() + TICKS));
        CTDNetworking.sendNear(player.serverLevel(), player.position(), SEEN, payload(player));
        player.level().playSound(null, player.blockPosition(), SoundEvents.FIRECHARGE_USE, player.getSoundSource(), 0.7f, 0.8f);
    }

    /** What the clients are told of the flame on what someone holds, or nothing if there is none. */
    @Nullable
    static WeaponTemperPayload payload(LivingEntity body) {
        WeaponTemper temper = on(body);
        return temper == null ? null : new WeaponTemperPayload(body.getId(), temper.flame.key().location(), temper.power, (int) (temper.until - body.level().getGameTime()));
    }

    /** How much more the blows of someone weigh on a posture. */
    static float pressure(LivingEntity body) {
        WeaponTemper temper = on(body);
        return temper == null ? 1 : 1 + temper.effect().pressure() * temper.power;
    }

    /** The flame touches whoever the weapon has just hurt. */
    static void touch(LivingEntity striker, LivingEntity target) {
        WeaponTemper temper = on(striker);
        if (temper != null) {
            temper.effect().touch(striker, target, temper.power);
        }
    }

    private FlameTemper effect() {
        return flame.value().carried().map(AlchemyFlame.Carried::temper).orElse(FlameTemper.PLAIN);
    }
}
