package net.ctd.ctdmod.client.page;

import java.util.UUID;

import net.ctd.ctdmod.client.ui.UiContext;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;

/** The head of a player in a thin frame, dark when they are not online. Then their skin is not known. */
public final class PageHead extends UiElement {
    private static final float DARK = 0.45f;

    private final UUID player;

    /** @param side of the head, without its frame */
    public PageHead(UUID player, int side) {
        this.player = player;
        size(side + 2, side + 2);
    }

    @Override
    public void render(UiContext context) {
        PlayerInfo online = Minecraft.getInstance().getConnection().getPlayerInfo(player);
        float light = online == null ? DARK : 1;
        context.graphics().renderOutline(x(), y(), width, height, online == null ? Page.OFF : UiTheme.BORDER);
        // What is under it may still wait to be drawn
        context.graphics().flush();
        context.graphics().setColor(light, light, light, 1);
        PlayerFaceRenderer.draw(context.graphics(), online == null ? DefaultPlayerSkin.get(player) : online.getSkin(),
                x() + 1, y() + 1, width - 2);
        context.graphics().setColor(1, 1, 1, 1);
    }
}
