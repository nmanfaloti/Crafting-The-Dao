package net.ctd.ctdmod.client.skill;

import java.util.List;
import java.util.stream.IntStream;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.client.forge.weapon.WeaponClient;
import net.ctd.ctdmod.client.vfx.MeditationClient;
import net.ctd.ctdmod.combat.CombatCue;
import net.ctd.ctdmod.network.CastSkillPayload;
import net.ctd.ctdmod.network.LetGoSkillPayload;
import net.ctd.ctdmod.skill.PlayerSkills;
import net.ctd.ctdmod.skill.SkillCaster;
import net.ctd.ctdmod.skill.SkillGesture;
import net.ctd.ctdmod.skill.SkillManualItem;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

/** The keys that cast the skills at hand, one for each slot, and the one that opens their screen. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class SkillKeys {
    private static final int[] USUAL = {InputConstants.KEY_C, InputConstants.KEY_I, InputConstants.KEY_Y};
    static final List<KeyMapping> CAST = IntStream.range(0, PlayerSkills.SLOTS)
            .mapToObj(slot -> key("key.ctdmod.skill_" + (slot + 1), USUAL[slot])).toList();
    static final KeyMapping SCREEN = key(SkillManualItem.SCREEN_KEY, InputConstants.KEY_U);

    private static final KeyMapping NEXT_SET = key("key.ctdmod.skill_set", InputConstants.KEY_H);
    private static final int NOTHING = -1;
    /** The slot whose gesture lasts as long as its key is held. */
    private static int held = NOTHING;

    private SkillKeys() {
    }

    private static KeyMapping key(String name, int usual) {
        return new KeyMapping(name, KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, usual, "key.categories.ctdmod");
    }

    public static void register(RegisterKeyMappingsEvent event) {
        CAST.forEach(event::register);
        event.register(NEXT_SET);
        event.register(SCREEN);
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new SkillScreen());
    }

    /** The key that casts the skill of a slot. */
    public static Component castKey(int slot) {
        return CAST.get(slot).getTranslatedKeyMessage();
    }

    /** The one that takes the next set. */
    public static Component setKey() {
        return NEXT_SET.getTranslatedKeyMessage();
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        while (NEXT_SET.consumeClick()) {
            if (player != null) {
                SkillSets.next(player);
            }
        }
        SkillSets.tick(player);
        for (int slot = 0; slot < CAST.size(); slot++) {
            while (CAST.get(slot).consumeClick()) {
                if (player != null) {
                    cast(player, slot);
                }
            }
        }
        if (held != NOTHING) {
            hold(player);
        }
        while (SCREEN.consumeClick()) {
            if (player != null) {
                open();
            }
        }
    }

    /** The player sees the gesture at once; the server goes through the same, and decides. */
    private static void cast(LocalPlayer player, int slot) {
        SkillCaster caster = SkillCaster.of(player);
        var refusal = caster.refusal(slot);
        if (refusal.isPresent()) {
            (refusal.get() == SkillCaster.Refusal.WEAPON ? SkillCaster.inSlot(player, slot).map(skill -> skill.effect().lack(player))
                    : refusal.get().message(SCREEN.getTranslatedKeyMessage())).ifPresent(told -> player.displayClientMessage(told, true));
            return;
        }
        if (MeditationClient.assise(player) > 0 || WeaponClient.casts(player) || !caster.cast(slot, way(player))) {
            return;
        }
        CombatAnimator.play(player, caster.cue());
        PacketDistributor.sendToServer(new CastSkillPayload(slot, caster.way()));
        held = caster.isHeld() ? slot : NOTHING;
    }

    /** Lets go with the key, or as soon as the gesture itself does. */
    private static void hold(@Nullable LocalPlayer player) {
        SkillCaster caster = player == null ? null : SkillCaster.of(player);
        if (caster == null || !caster.isCasting()) {
            if (player != null) {
                CombatAnimator.play(player, CombatCue.stay(SkillGesture.STYLE, CombatCue.STANCE));
                // the server may not know yet that something ended it
                PacketDistributor.sendToServer(LetGoSkillPayload.INSTANCE);
            }
            held = NOTHING;
            return;
        }
        if (!CAST.get(held).isDown()) {
            caster.letGo();
        }
        if (!caster.isHeld()) {
            CombatAnimator.play(player, CombatCue.release(SkillGesture.STYLE));
            PacketDistributor.sendToServer(LetGoSkillPayload.INSTANCE);
            held = NOTHING;
        }
    }

    /** Where the keys that walk lead, in degrees to the right of where the player looks. */
    private static float way(LocalPlayer player) {
        return (float) Mth.atan2(-player.input.leftImpulse, player.input.forwardImpulse) * Mth.RAD_TO_DEG;
    }

    /** One walks slower while casting, with a weapon or without. */
    @SubscribeEvent
    static void onMove(MovementInputUpdateEvent event) {
        float pace = SkillCaster.of(event.getEntity()).pace();
        event.getInput().forwardImpulse *= pace;
        event.getInput().leftImpulse *= pace;
    }
}
