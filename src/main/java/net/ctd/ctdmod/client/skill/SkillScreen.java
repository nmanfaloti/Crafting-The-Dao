package net.ctd.ctdmod.client.skill;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.jetbrains.annotations.Nullable;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.page.PageRow;
import net.ctd.ctdmod.client.page.PageRule;
import net.ctd.ctdmod.client.page.PageScreen;
import net.ctd.ctdmod.client.page.PageSign;
import net.ctd.ctdmod.client.ui.UiAnchor;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.ctd.ctdmod.network.EquipSkillPayload;
import net.ctd.ctdmod.skill.PlayerSkills;
import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.SkillKnowledge;
import net.ctd.ctdmod.skill.Skills;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/** All the skills on the left, what the chosen one does on the right, and under it the slots, where a skill is dragged. */
final class SkillScreen extends PageScreen {
    private static final int MAX_WIDTH = 444;
    private static final int MAX_HEIGHT = 244;
    private static final int GAP = 5;
    private static final int COLUMN_GAP = 14;
    private static final int LINE_GAP = 2;
    private static final int SCROLLBAR = 6;
    private static final int NAMES = 50;
    private static final float LIST_SHARE = 0.43f;
    private static final int SIGN_GAP = 5;
    private static final int LOCK = 9;
    /** How far the mouse goes before the skill follows it, in pixels. */
    private static final double DRAG = 4;
    private static final int DRAGGED = 20;
    /** Over the texts of the screen. */
    private static final float DEPTH = 200;

    private final List<SkillSlot> slots = new ArrayList<>();
    @Nullable
    private ResourceLocation chosen;
    /** Whether the button is down on the chosen skill, and where it went down. */
    private boolean held;
    private double fromX;
    private double fromY;
    private boolean dragging;

    SkillScreen() {
        super(Component.translatable("screen.ctdmod.skills"));
    }

    static Component text(String key, Object... details) {
        return Component.translatable("screen.ctdmod.skills." + key, details);
    }

    private PlayerSkills skills() {
        return SkillKnowledge.of(minecraft.player);
    }

    private RegistryAccess registries() {
        return minecraft.player.registryAccess();
    }

    private int rank(ResourceLocation id, Skill skill) {
        return SkillKnowledge.rank(minecraft.player, id, skill);
    }

    // ------------------------------------------------------------------ what it shows

    @Override
    protected void build() {
        List<ResourceLocation> all = Skills.all(registries());
        if (chosen == null && !all.isEmpty()) {
            chosen = all.stream().filter(skills()::knows).findFirst().orElse(all.getFirst());
        }
        int innerWidth = pageWidth(MAX_WIDTH);
        int innerHeight = pageHeight(MAX_HEIGHT);
        int listWidth = Math.round((innerWidth - COLUMN_GAP) * LIST_SHARE);
        add(UiContainer.row(COLUMN_GAP,
                UiContainer.column(GAP, Page.heading(title, listWidth), list(all, listWidth, innerHeight - Page.HEADING_HEIGHT - GAP)),
                side(innerWidth - COLUMN_GAP - listWidth, innerHeight)), UiAnchor.CENTER, 0);
    }

    private UiElement list(List<ResourceLocation> all, int width, int height) {
        return new UiScrollPanel(height, 0, new UiSpacer(width - SCROLLBAR, 0), new UiLive<>(this::skills, now -> {
            UiContainer rows = UiContainer.column(1);
            for (ResourceLocation id : all) {
                Skills.get(registries(), id).ifPresent(skill -> rows.add(row(id, skill, width - SCROLLBAR), new PageRule(width - SCROLLBAR, UiTheme.SLOT_BORDER)));
            }
            return rows;
        }));
    }

    /** Its sign, its name, and what it costs or what it lacks. */
    private UiElement row(ResourceLocation id, Skill skill, int width) {
        boolean known = skills().knows(id);
        int room = width - PageRow.PADDING * 2 - SkillSign.SIDE - SIGN_GAP;
        UiContainer name = UiContainer.row(LINE_GAP, Page.note(Page.fit(font, Skills.title(id), known ? room : room - LOCK - LINE_GAP))
                .color(() -> id.equals(chosen) ? UiTheme.TEXT_TITLE : known ? UiTheme.TEXT : Page.OFF));
        if (!known) {
            name.add(new PageSign(PageSign.Drawing.of(UiSkin.Motif.LOCK), LOCK, UiTheme.TEXT_HINT));
        }
        Component note = known ? cost(id, skill) : text("unknown", skill.realmName());
        return new PageRow(width, () -> id.equals(chosen), (mouseX, mouseY) -> take(id), UiContainer.row(SIGN_GAP, new SkillSign(id, known),
                UiContainer.column(LINE_GAP, name, Page.note(Page.fit(font, note, room)).color(known ? UiTheme.TEXT_HINT : Page.OFF))).align(UiContainer.Align.CENTER));
    }

    private Component cost(ResourceLocation id, Skill skill) {
        return text("cost.value", SkillEffect.Fact.number(100 * skill.cost(rank(id, skill))));
    }

    private UiElement side(int width, int height) {
                slots.clear();
        UiContainer places = UiContainer.row(GAP);
        int slotWidth = (width - GAP * (PlayerSkills.SLOTS - 1)) / PlayerSkills.SLOTS;
        for (int i = 0; i < PlayerSkills.SLOTS; i++) {
            int place = i;
            SkillSlot slot = new SkillSlot(slotWidth, SkillKeys.CAST.get(place), () -> shown(place), () -> dragging, button -> press(place, button));
            slots.add(slot);
            places.add(slot);
        }
        UiElement atHand = Page.section(text("slots"), width, UiContainer.column(GAP, places, Page.hint(text("hint")).wrap(width)));
        atHand.measure(font);
        return UiContainer.column(GAP, new UiScrollPanel(height - atHand.height() - GAP, 0, new UiSpacer(width - SCROLLBAR, 0),
                new UiLive<>(() -> new Shown(chosen, skills()), now -> detail(width - SCROLLBAR))), atHand);
    }

    /** What the detail is made from. */
    private record Shown(@Nullable ResourceLocation skill, PlayerSkills skills) {
    }

    /** What is in a slot, if a datapack did not take it away. */
    private Optional<ResourceLocation> shown(int slot) {
        return skills().at(slot).filter(id -> Skills.get(registries(), id).isPresent());
    }

    private UiElement detail(int width) {
        Skill skill = chosen == null ? null : Skills.get(registries(), chosen).orElse(null);
        UiContainer all = UiContainer.column(GAP);
        if (skill == null) {
            return all;
        }
        all.add(Page.heading(Page.bigTitle(Skills.title(chosen)).wrap(width), width), Page.note(Skills.description(chosen)).wrap(width));
        int rank = rank(chosen, skill);
        UiContainer facts = UiContainer.column(LINE_GAP, fact(text("cost"), Page.note(cost(chosen, skill))));
        for (SkillEffect.Fact fact : skill.effect().facts(minecraft.player, rank, skill.mastery().costAt(rank))) {
            facts.add(fact(fact.name(), Page.note(fact.value()).wrap(width - NAMES)));
        }
        if (skills().knows(chosen)) {
            int ranks = skill.mastery().ranks();
            facts.add(fact(text("mastery"), UiContainer.row(GAP, new SkillPips(rank, ranks), Page.note(text("mastery.value", rank, ranks)))));
        } else {
            facts.add(Page.note(text("unknown.tip", skill.realmName())).color(UiTheme.WARNING).wrap(width));
        }
        return all.add(Page.section(text("effects"), width, facts));
    }

    private static UiElement fact(Component name, UiElement value) {
        return UiContainer.row(0, Page.hint(name).wrap(NAMES), value);
    }

    // ------------------------------------------------------------------ what the player does

    private void take(ResourceLocation skill) {
        chosen = skill;
        held = skills().knows(skill);
    }

    private void press(int slot, int button) {
        if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
            equip(slot, Optional.empty());
        } else if (button == InputConstants.MOUSE_BUTTON_LEFT && chosen != null && skills().knows(chosen)) {
            equip(slot, Optional.of(chosen));
        }
    }

    private void equip(int slot, Optional<ResourceLocation> skill) {
        if (!skill.equals(skills().at(slot))) {
            PacketDistributor.sendToServer(new EquipSkillPayload(slot, skill));
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        fromX = mouseX;
        fromY = mouseY;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        boolean dropped = button == InputConstants.MOUSE_BUTTON_LEFT && dragging;
        for (int slot = 0; dropped && slot < slots.size(); slot++) {
            if (slots.get(slot).isMouseOver(mouseX, mouseY)) {
                equip(slot, Optional.of(chosen));
            }
        }
        held = false;
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button) || dropped;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        dragging |= held && Math.hypot(mouseX - fromX, mouseY - fromY) >= DRAG;
        super.render(graphics, mouseX, mouseY, partialTick);
        if (dragging) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, DEPTH);
            SkillIcon.draw(graphics, chosen, mouseX - DRAGGED / 2, mouseY - DRAGGED / 2, DRAGGED, SkillIcon.KNOWN);
            graphics.pose().popPose();
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (super.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        InputConstants.Key key = InputConstants.getKey(keyCode, scanCode);
        if (minecraft.options.keyInventory.isActiveAndMatches(key) || SkillKeys.SCREEN.getKey().equals(key)) {
            onClose();
            return true;
        }
        return false;
    }
}
