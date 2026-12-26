package net.ctd.ctdmod.client.combat;

import net.ctd.ctdmod.combat.Opening;
import java.util.Optional;

import net.ctd.ctdmod.combat.CombatQi;
import net.ctd.ctdmod.combat.Posture;
import net.ctd.ctdmod.combat.style.TechniqueProfile;
import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.combat.hud.QiShortage;
import net.ctd.ctdmod.combat.CombatInput;
import net.ctd.ctdmod.combat.Fighter;
import net.ctd.ctdmod.combat.Fighter.Shown;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.mastery.StyleMastery;
import net.ctd.ctdmod.combat.style.CombatStyle;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.forge.weapon.SpiritWeaponItem;
import net.ctd.ctdmod.forge.weapon.WeaponPowers;
import net.ctd.ctdmod.network.CombatInputPayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

/** The buttons of the fight. The player sees what they ask for at once; the server goes through the same, and decides of what it does. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class CombatControls {
    private static final String CATEGORY = "key.categories.ctdmod";
    private static final KeyMapping DODGE = new KeyMapping("key.ctdmod.dodge", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_LALT, CATEGORY);
    private static final KeyMapping ART = new KeyMapping(SpiritWeaponItem.ART_KEY, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_V, CATEGORY);
    private static final KeyMapping TEMPER = new KeyMapping("key.ctdmod.temper", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_B, CATEGORY);
    /** Ticks the button is held before the blow becomes a heavy one. */
    private static final int HEAVY = 4;
    /** Ticks the key of the technique is held before it is the secret one. */
    private static final int SECRET = 6;
    /** That key is up, or has already done its work until it is. */
    private static final int UP = -1;
    private static final int DONE = -2;
    /** Someone this near ahead, in blocks, is struck even if the player looks at the ground. */
    private static final double NEAR = 3.5;
    private static final double AHEAD = 0.5;

    /** Whether the press under way is a blow, and since when; the others belong to the game. */
    private static boolean striking;
    private static int heldFor;
    private static boolean guarding;
    private static boolean pressed;
    /** Ticks the key of the technique has been down for. */
    private static int artFor = UP;

    private CombatControls() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(DODGE);
        event.register(ART);
        event.register(TEMPER);
    }

    // ------------------------------------------------------------------ the left button

    @SubscribeEvent
    static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!event.isAttack() || minecraft.player == null) {
            return;
        }
        boolean fresh = pressed || !striking;
        if (!fresh || CombatAnimator.canFight(minecraft.player) && !minecraft.gameMode.isDestroying() && !leaves(minecraft)) {
            event.setCanceled(true);
            event.setSwingHand(false);
            if (fresh) {
                striking = true;
                heldFor = 0;
                ask(minecraft.player, CombatInput.STRIKE);
            }
        } else {
            striking = false;
        }
        pressed = false;
    }

    /** The game also tells that the button is still held as if it were a click: only these are clicks. */
    @SubscribeEvent
    static void onMouse(InputEvent.MouseButton.Pre event) {
        pressed |= event.getAction() == InputConstants.PRESS && Minecraft.getInstance().options.keyAttack.matchesMouse(event.getButton());
    }

    @SubscribeEvent
    static void onKey(InputEvent.Key event) {
        pressed |= event.getAction() == InputConstants.PRESS && Minecraft.getInstance().options.keyAttack.matches(event.getKey(), event.getScanCode());
    }

    /** Whether what the player looks at is not for a weapon: a block to break, with nobody to fight before it, or a thing that is not alive. */
    private static boolean leaves(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        if (minecraft.hitResult instanceof EntityHitResult hit) {
            return !(hit.getEntity() instanceof LivingEntity);
        }
        if (minecraft.hitResult == null || minecraft.hitResult.getType() != HitResult.Type.BLOCK) {
            return false;
        }
        BlockHitResult hit = (BlockHitResult) minecraft.hitResult;
        BlockState state = minecraft.level.getBlockState(hit.getBlockPos());
        return player.getMainHandItem().getItem().canAttackBlock(state, minecraft.level, hit.getBlockPos(), player) && !facesSomeone(player);
    }

    private static boolean facesSomeone(LocalPlayer player) {
        return !player.level().getEntities(player, player.getBoundingBox().inflate(NEAR), other -> other instanceof LivingEntity && other.isPickable() && other.isAlive()
                && other.position().subtract(player.position()).multiply(1, 0, 1).normalize().dot(player.getLookAngle().multiply(1, 0, 1).normalize()) > AHEAD
                && player.hasLineOfSight(other)).isEmpty();
    }

    private static void release(LocalPlayer player) {
        striking = false;
        heldFor = 0;
        ask(player, CombatInput.RELEASE);
    }

    // ------------------------------------------------------------------ the right one

    /** The right button is pressed with nothing to use ahead. Tells whether it guards. */
    public static boolean guards(Player player) {
        Minecraft minecraft = Minecraft.getInstance();
        if (player != minecraft.player || !CombatAnimator.canFight(player)
                || minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && player.getOffhandItem().getItem() instanceof BlockItem) {
            return false;
        }
        if (!guarding) {
            guarding = true;
            ask(minecraft.player, CombatInput.GUARD);
        }
        return true;
    }

    // ------------------------------------------------------------------ time

    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.isPaused()) {
            striking = false;
            guarding = false;
            artFor = UP;
            return;
        }
        boolean playing = minecraft.screen == null;
        if (striking) {
            if (!playing || !minecraft.options.keyAttack.isDown()) {
                release(player);
            } else if (++heldFor == HEAVY) {
                ask(player, CombatInput.HEAVY);
            }
        }
        if (guarding && (!playing || !minecraft.options.keyUse.isDown())) {
            guarding = false;
            ask(player, CombatInput.UNGUARD);
        }
        while (DODGE.consumeClick()) {
            ask(player, way(player.input));
        }
        while (ART.consumeClick()) {
            artFor = artFor == UP ? 0 : artFor;
        }
        holdArt(player, playing);
        while (TEMPER.consumeClick()) {
            PacketDistributor.sendToServer(new CombatInputPayload(CombatInput.TEMPER));
        }
        Fighter fighter = Fighter.of(player);
        fighter.tick(CombatAnimator.canFight(player));
        for (Shown shown = fighter.nextShown(); shown != null; shown = fighter.nextShown()) {
            CombatAnimator.play(player, shown.cue());
        }
    }

    /** A press is the technique, a longer one the secret of those who have one. */
    private static void holdArt(LocalPlayer player, boolean playing) {
        if (artFor >= 0 && playing) {
            boolean waits = ART.isDown() && !player.isShiftKeyDown() && secret(player).isPresent();
            if (!waits || ++artFor >= SECRET) {
                useArt(player, waits ? CombatInput.SECRET : CombatInput.TECHNIQUE, waits ? secret(player) : rules(player).flatMap(CombatStyle::technique));
                artFor = DONE;
            }
        }
        if (!ART.isDown() || !playing) {
            artFor = UP;
            if (Fighter.of(player).holdsArt()) {
                ask(player, CombatInput.LOOSE);
            }
        }
    }

    private static Optional<CombatStyle> rules(LocalPlayer player) {
        return CombatStyles.of(player).map(style -> CombatStyles.get(player.registryAccess(), style));
    }

    private static Optional<TechniqueProfile> secret(LocalPlayer player) {
        return rules(player).flatMap(rules -> StyleMastery.secret(player, CombatStyles.of(player).orElseThrow(), rules));
    }

    /** The technique of the style; the power of a weapon that has one, for someone who sneaks or fights plainly. */
    private static void useArt(LocalPlayer player, CombatInput input, Optional<TechniqueProfile> technique) {
        Fighter fighter = Fighter.of(player);
        if (technique.isEmpty() || player.isShiftKeyDown()) {
            if (player.getMainHandItem().getItem() instanceof SpiritWeaponItem weapon && WeaponPowers.of(weapon.code()).isPresent()) {
                PacketDistributor.sendToServer(new CombatInputPayload(CombatInput.ART));
            } else if (!player.isShiftKeyDown() && CombatStyles.of(player).isPresent()) {
                player.displayClientMessage(Component.translatable("message.ctdmod.combat.no_technique"), true);
            }
        } else if (input == CombatInput.SECRET && !StyleMastery.opensSecret(player, CombatStyles.of(player).orElseThrow())) {
            player.displayClientMessage(Component.translatable("message.ctdmod.mastery.locked", MasteryLevel.MASTER.title()), true);
        } else if (input == CombatInput.SECRET && fighter.boon() != null && fighter.boon().takes(fighter, input)) {
            PacketDistributor.sendToServer(new CombatInputPayload(input));              // it ends what it began
        } else if (fighter.tired(technique.get()) > 0) {
            player.displayClientMessage(Component.translatable("weapon.ctdmod.wait", (fighter.tired(technique.get()) + 19) / 20), true);
        } else if (!CombatQi.canPay(player, technique.get().qi())) {
            player.displayClientMessage(Component.translatable("message.ctdmod.combat.no_qi"), true);
            QiShortage.tell(technique.get().qi());
        } else {
            ask(player, input);
        }
    }

    /** Whether they fight, or have just done: their posture is worn, or they are in the middle of a movement. */
    static boolean isFighting(Player player) {
        Fighter fighter = Fighter.of(player);
        return CombatAnimator.isAlert(player) || fighter.action() != null || fighter.posture().value() < Posture.MAX;
    }

    /** Where the walking keys go; back without any. */
    private static CombatInput way(Input input) {
        if (input.left != input.right) {
            return input.left ? CombatInput.DODGE_LEFT : CombatInput.DODGE_RIGHT;
        }
        return input.up && !input.down ? CombatInput.DODGE_FRONT : CombatInput.DODGE_BACK;
    }

    private static void ask(LocalPlayer player, CombatInput input) {
        if (Fighter.of(player).press(input)) {
            PacketDistributor.sendToServer(new CombatInputPayload(input));
        }
    }

    /** One walks slower while fighting. */
    @SubscribeEvent
    static void onMove(MovementInputUpdateEvent event) {
        Fighter fighter = Fighter.of(event.getEntity());
        if (event.getInput().jumping && fighter.openings().has(Opening.CHASE) && event.getEntity() instanceof LocalPlayer player) {
            event.getInput().jumping = false;
            ask(player, CombatInput.CHASE);
        }
        float pace = fighter.pace();
        event.getInput().forwardImpulse *= pace;
        event.getInput().leftImpulse *= pace;
    }
}
