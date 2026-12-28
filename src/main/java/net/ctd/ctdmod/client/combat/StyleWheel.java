package net.ctd.ctdmod.client.combat;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.hud.Signs;
import net.ctd.ctdmod.client.ui.RoundPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.PlayerStyles;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
import net.ctd.ctdmod.data.CTDAttachments;
import net.ctd.ctdmod.network.ChooseStylePayload;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The styles learned for the weapon in hand, around the middle of the screen while a key is held; letting it go takes the one aimed at. The game
 * goes on behind: one still walks and fights, only the look is lent to the wheel.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class StyleWheel {
    private static final KeyMapping KEY = new KeyMapping("key.ctdmod.style_wheel", KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, InputConstants.KEY_X,
            "key.categories.ctdmod");
    private static final int INNER = 30;
    private static final int OUTER = 84;
    /** Between two parts, in turns. */
    private static final float GAP = 0.006f;
    private static final float TOP = -0.25f;
    /** Pixels of the wheel for a degree of look, how far the aim goes, and from where it tells something. */
    private static final float SPEED = 1.6f;
    private static final float FARTHEST = 40;
    private static final float TELLS = 10;
    private static final int OPENING = 3;
    private static final int NIGHT = 0xD00A0E26;
    private static final int AIMED = 0xE0344284;
    private static final int LINE_ROOM = 6;
    /** The sign of a style over its name, and the level under it. */
    private static final int SIGN = 16;
    /** A longer name takes several lines, to stay in its part. */
    private static final int NAME_WIDTH = 72;
    private static final int SIGN_OVER = 10;
    private static final int NAME_UNDER = 4;

    private static List<String> styles = List.of();
    private static float aimX;
    private static float aimY;
    private static float yaw;
    private static float pitch;
    private static int age;

    private StyleWheel() {
    }

    public static void register(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    private static boolean isOpen() {
        return !styles.isEmpty();
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.screen != null) {
            styles = List.of();
            return;
        }
        boolean pressed = false;
        while (KEY.consumeClick()) {
            pressed = true;
        }
        if (isOpen()) {
            age++;
            if (!KEY.isDown()) {
                choose(player);
            } else if (!known(player).equals(styles)) {
                styles = List.of();
            }
        } else if (pressed) {
            open(player);
        }
    }

    /** What the weapon in hand can be fought with: plainly first, then what was learned. */
    private static List<String> known(LocalPlayer player) {
        List<String> all = new ArrayList<>();
        CombatStyles.of(player.getMainHandItem()).ifPresent(weapon -> {
            all.add(weapon);
            StyleKnowledge.of(player).learned().stream()
                    .filter(style -> CombatStyles.weapon(style).equals(weapon) && CombatStyles.get(player.registryAccess(), style) != null).forEach(all::add);
        });
        return all;
    }

    private static void open(LocalPlayer player) {
        List<String> all = known(player);
        if (all.size() < 2) {
            player.displayClientMessage(Component.translatable(all.isEmpty() ? "message.ctdmod.style_wheel.no_weapon" : "message.ctdmod.style_wheel.none"), true);
            return;
        }
        styles = all;
        aimX = aimY = 0;
        age = 0;
        yaw = player.getYRot();
        pitch = player.getXRot();
    }

    /** Known here at once: the next blow must not wait for the server. */
    private static void choose(LocalPlayer player) {
        int aimed = aimed();
        if (aimed >= 0) {
            PlayerStyles now = StyleKnowledge.of(player).using(styles.get(aimed));
            player.setData(CTDAttachments.COMBAT_STYLES, now);
            PacketDistributor.sendToServer(new ChooseStylePayload(styles.get(aimed)));
        }
        styles = List.of();
    }

    /** Which part is aimed at, or -1 near the middle. */
    private static int aimed() {
        if (aimX * aimX + aimY * aimY < TELLS * TELLS) {
            return -1;
        }
        float turn = (float) (Mth.atan2(aimY, aimX) / Mth.TWO_PI) - TOP;
        return Math.floorMod(Math.round(turn * styles.size()), styles.size());
    }

    // ------------------------------------------------------------------ the look, lent to the wheel

    /** Before anything else turns the head: what the mouse did since the last frame goes to the wheel. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    static void onFrame(RenderFrameEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!isOpen() || player == null) {
            return;
        }
        float turned = Mth.wrapDegrees(player.getYRot() - yaw);
        float nodded = player.getXRot() - pitch;
        aimX += turned * SPEED;
        aimY += nodded * SPEED;
        float far = Mth.sqrt(aimX * aimX + aimY * aimY);
        if (far > FARTHEST) {
            aimX *= FARTHEST / far;
            aimY *= FARTHEST / far;
        }
        player.setYRot(player.getYRot() - turned);
        player.yRotO -= turned;
        player.setXRot(pitch);
        player.xRotO -= nodded;
    }

    /** After all: a locked view may have turned the head by itself. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void afterFrame(RenderFrameEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (isOpen() && player != null) {
            yaw = player.getYRot();
            pitch = player.getXRot();
        }
    }

    // ------------------------------------------------------------------ how it looks

    public static void render(GuiGraphics graphics, int width, int height, float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!isOpen() || player == null) {
            return;
        }
        float open = (float) Mth.smoothstep(Math.min(1, (age + partialTick) / OPENING));
        var font = Minecraft.getInstance().font;
        RoundPainter painter = new RoundPainter(graphics, width / 2f, height / 2f);
        int count = styles.size();
        int aimed = aimed();
        String current = StyleKnowledge.of(player).of(styles.getFirst());
        float outer = INNER + (OUTER - INNER) * open;
        for (int i = 0; i < count; i++) {
            float middle = TOP + (float) i / count;
            float from = middle - 0.5f / count + GAP;
            float to = middle + 0.5f / count - GAP;
            int ground = UiSkin.fade(i == aimed ? AIMED : NIGHT, open);
            painter.band(INNER, outer, from, to, ground, ground);
            boolean lit = i == aimed || styles.get(i).equals(current);
            painter.band(outer, outer + (lit ? 2 : 1), from, to, UiSkin.fade(lit ? UiTheme.BORDER : UiTheme.BORDER_FAINT, open), UiSkin.fade(lit ? UiTheme.BORDER : UiTheme.BORDER_FAINT, open));
        }
        painter.band(0, INNER - 3, 0, 1, UiSkin.fade(NIGHT, open), UiSkin.fade(NIGHT, open));
        float pointer = Mth.sqrt(aimX * aimX + aimY * aimY) / FARTHEST * (INNER - 8);
        float angle = (float) (Mth.atan2(aimY, aimX) / Mth.TWO_PI);
        new RoundPainter(graphics, painter.x(pointer, angle), painter.y(pointer, angle)).disc(3, UiTheme.HIGHLIGHT, UiTheme.BORDER);
        painter.finish();
        if (open < 1) {
            return;
        }
        for (int i = 0; i < count; i++) {
            float at = TOP + (float) i / count;
            int x = Math.round(painter.x((INNER + OUTER) / 2f, at));
            boolean learned = StyleKnowledge.of(player).knows(styles.get(i));
            List<FormattedCharSequence> name = font.split(UiSkin.texte(CombatStyles.title(styles.get(i))), NAME_WIDTH);
            int y = Math.round(painter.y((INNER + OUTER) / 2f, at)) - name.size() * UiTheme.LINE_HEIGHT / 2 + (learned ? NAME_UNDER : 0);
            int color = i == aimed ? UiTheme.HIGHLIGHT : styles.get(i).equals(current) ? UiTheme.TEXT_TITLE : UiTheme.TEXT;
            int under = y;
            for (FormattedCharSequence line : name) {
                graphics.drawCenteredString(font, line, x, under, color);
                under += UiTheme.LINE_HEIGHT;
            }
            if (learned) {
                Signs.draw(graphics, Signs.of(Optional.of(styles.get(i))), x, y - SIGN_OVER, SIGN, color);
                graphics.drawCenteredString(font, UiSkin.texte(StyleKnowledge.of(player).progress(styles.get(i)).level().title()), x, under + 1, UiTheme.TEXT_HINT);
            }
        }
        Component hint = aimed < 0 ? Component.translatable("combat.ctdmod.style_wheel.hint") : Component.translatable("combat.ctdmod.style_wheel.take", CombatStyles.title(styles.get(aimed)));
        graphics.drawCenteredString(font, UiSkin.texte(hint), width / 2, height / 2 - OUTER - LINE_ROOM - UiTheme.LINE_HEIGHT, UiTheme.TEXT_HINT);
    }
}
