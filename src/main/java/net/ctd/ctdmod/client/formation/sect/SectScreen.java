package net.ctd.ctdmod.client.formation.sect;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.client.formation.FormationKeys;
import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.page.PageScreen;
import net.ctd.ctdmod.client.page.PageTabs;
import net.ctd.ctdmod.client.ui.UiAnchor;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.formation.FormationAction;
import net.ctd.ctdmod.formation.sect.SectEdit;
import net.ctd.ctdmod.formation.sect.SectLine;
import net.ctd.ctdmod.network.SectActionPayload;
import net.ctd.ctdmod.network.SectDetailPayload;
import net.ctd.ctdmod.network.SectEditPayload;
import net.ctd.ctdmod.network.SectGuestsPayload;
import net.ctd.ctdmod.network.SectPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.PacketDistributor;

/** What the player owns: their formations and their guests, each in a tab. The server sends them while it is open. */
public class SectScreen extends PageScreen implements SectTab.Fields {
    private static final int MAX_WIDTH = 444;
    private static final int MAX_HEIGHT = 244;
    private static final int GAP = SectColumns.GAP;
    /** Room under the tab for why something was not done. */
    private static final int NOTICE_HEIGHT = 9;

    private final FormationsTab formations = new FormationsTab();
    private final GuestsTab guests = new GuestsTab();
    private final List<SectTab> tabs = List.of(formations, guests);
    private final List<EditBox> boxes = new ArrayList<>();
    private SectTab tab = formations;
    private Component notice = Component.empty();

    public SectScreen() {
        super(text("title"));
    }

    static Component text(String key, Object... args) {
        return SectEdit.text(key, args);
    }

    // THE SERVER

    /** What the server sent. */
    public static void handle(SectPayload payload) {
        if (Minecraft.getInstance().screen instanceof SectScreen screen) {
            screen.formations.update(payload);
            screen.guests.updateCount(payload.guests());
            payload.notice().ifPresent(told -> screen.notice = told);
        }
    }

    public static void handle(SectDetailPayload payload) {
        if (Minecraft.getInstance().screen instanceof SectScreen screen) {
            screen.formations.update(payload);
        }
    }

    public static void handle(SectGuestsPayload payload) {
        if (Minecraft.getInstance().screen instanceof SectScreen screen) {
            screen.guests.update(payload.guests());
            payload.notice().ifPresent(told -> screen.notice = told);
        }
    }

    static void send(SectEdit edit, SectEdit.Args args) {
        send(new SectEditPayload(edit, args));
    }

    static void act(SectLine line, FormationAction action) {
        send(new SectActionPayload(line.core(), action));
    }

    /** Asks for a change. What was told about the one before does not matter any more. */
    static void send(CustomPacketPayload change) {
        if (Minecraft.getInstance().screen instanceof SectScreen screen) {
            screen.notice = Component.empty();
        }
        PacketDistributor.sendToServer(change);
    }

    @Override
    public void tick() {
        tab.tick();
    }

    // LAYOUT

    private void open(SectTab opened) {
        tab = opened;
        notice = Component.empty();
        opened.open();
        rebuildWidgets();
    }

    @Override
    protected void build() {
        boxes.clear();
        int innerWidth = pageWidth(MAX_WIDTH);
        int innerHeight = pageHeight(MAX_HEIGHT);
        List<PageTabs.Tab> names = tabs.stream()
                .map(one -> new PageTabs.Tab(one.name(), one::count, () -> tab == one, () -> open(one))).toList();
        add(UiContainer.column(GAP, new PageTabs(innerWidth, names),
                tab.build(font, innerWidth, innerHeight - PageTabs.HEIGHT - NOTICE_HEIGHT - GAP * 2, this),
                Page.note(() -> notice).color(UiTheme.WARNING).wrap(innerWidth)), UiAnchor.CENTER, 0);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        tab.update(mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, partialTick);
        tab.renderOver(graphics, font, mouseX, mouseY);
    }

    // FIELDS

    @Override
    public void add(EditBox box) {
        boxes.add(addWidget(box));
    }

    @Override
    public void focus(EditBox box) {
        setFocused(box);
    }

    // INPUT

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (boxes.stream().noneMatch(box -> box.isMouseOver(mouseX, mouseY))) {
            setFocused(null);
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean dropped = button == InputConstants.MOUSE_BUTTON_LEFT && tab.release(mouseX, mouseY);
        return super.mouseReleased(mouseX, mouseY, button) || dropped;
    }

    /** While something is written, the keys only write: they do not close the screen. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == InputConstants.KEY_ESCAPE && tab.cancel()) {
            return true;
        }
        if (getFocused() instanceof EditBox box && box.isFocused() && keyCode != InputConstants.KEY_ESCAPE) {
            if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
                tab.enter(box);
            } else {
                box.keyPressed(keyCode, scanCode, modifiers);
            }
            return true;
        }
        if (super.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        InputConstants.Key key = InputConstants.getKey(keyCode, scanCode);
        if (minecraft.options.keyInventory.isActiveAndMatches(key) || FormationKeys.SECT.getKey().equals(key)) {
            onClose();
            return true;
        }
        return false;
    }
}
