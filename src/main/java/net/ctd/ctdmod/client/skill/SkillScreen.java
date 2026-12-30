package net.ctd.ctdmod.client.skill;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.ctd.ctdmod.client.page.ModPage;
import net.ctd.ctdmod.client.page.Page;
import net.ctd.ctdmod.client.page.PagePips;
import net.ctd.ctdmod.client.page.PageScreen;
import net.ctd.ctdmod.client.page.PageSides;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiRoots;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLive;
import net.ctd.ctdmod.client.ui.widget.UiScrollPanel;
import net.ctd.ctdmod.client.ui.widget.UiSpacer;
import net.ctd.ctdmod.client.render.formation.FormationSigns;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.formation.Formation;
import net.ctd.ctdmod.network.ChooseForSkillPayload;
import net.ctd.ctdmod.network.EquipSkillPayload;
import net.ctd.ctdmod.skill.PlayerSkills;
import net.ctd.ctdmod.skill.Skill;
import net.ctd.ctdmod.skill.SkillEffect;
import net.ctd.ctdmod.skill.SkillKnowledge;
import net.ctd.ctdmod.skill.Skills;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The skills the player learned, by sect, on the left, the chosen one and those at hand on the right, and the player between them.
 * The arrows choose a skill, the key that casts from a slot puts it there, and the numbers go from one set to another.
 */
final class SkillScreen extends PageScreen {
    private static final int MARGIN = 8;
    private static final int PADDING = 8;
    /** Seven skills in a row: no sect has more. */
    private static final int MAX_WIDTH = 190;
    /** Of the screen, for each panel: the player stays in sight. */
    private static final float SHARE = 0.35f;
    private static final int PANEL = 0xD0080C1E;
    private static final int UNDER_NAV = 0xC0080C1E;
    private static final int GAP = 5;
    private static final int GROUP_GAP = 8;
    private static final int LINE_GAP = 2;
    private static final int SCROLLBAR = 6;
    private static final int NAMES = 52;
    private static final int CELL = 24;
    private static final float RADIUS = 9.5f;
    private static final int BIG = 34;
    private static final float BIG_RADIUS = 15;
    /** What is seen above a skill the keys go to: the name of its sect. */
    private static final int ABOVE = 20;
    /** How far the mouse goes before the skill follows it, in pixels. */
    private static final double DRAG = 4;
    /** Over the texts of the screen. */
    private static final float DEPTH = 200;

    private final List<SkillOrb> slots = new ArrayList<>();
    private final Map<ResourceLocation, SkillOrb> orbs = new HashMap<>();
    /** The skills as they are seen, for the arrows. */
    private final List<List<ResourceLocation>> rows = new ArrayList<>();
    private UiScrollPanel list;
    @Nullable
    private ResourceLocation chosen;
    /** Whether the list must scroll to the chosen skill, once it is placed. */
    private boolean reveal = true;
    /** Whether the button is down on the chosen skill, and where it went down. */
    private boolean held;
    private double fromX;
    private double fromY;
    private boolean dragging;
    /** How the player saw before, if the screen changed it. */
    @Nullable
    private CameraType before;

    SkillScreen() {
        super(Component.translatable("screen.ctdmod.skills"), ModPage.SKILLS);
    }

    static Component text(String key, Object... details) {
        return Component.translatable("screen.ctdmod.skills." + key, details);
    }

    private PlayerSkills skills() {
        return SkillKnowledge.of(minecraft.player);
    }

    /** The set that is shown: it is the one at hand once the page is closed. */
    private int set() {
        return SkillSets.chosen(minecraft.player);
    }

    private List<Optional<ResourceLocation>> atHand() {
        return skills().sets().get(set());
    }

    private RegistryAccess registries() {
        return minecraft.player.registryAccess();
    }

    private int rank(ResourceLocation id, Skill skill) {
        return SkillKnowledge.rank(minecraft.player, id, skill);
    }

    // ------------------------------------------------------------------ the player between the panels

    @Override
    public void added() {
        super.added();
        // The screen does not know the game yet
        Options options = Minecraft.getInstance().options;
        if (options.getCameraType().isFirstPerson()) {
            before = options.getCameraType();
            options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
    }

    @Override
    public void removed() {
        super.removed();
        // Something else may have changed it since
        if (before != null && minecraft.options.getCameraType() == CameraType.THIRD_PERSON_BACK) {
            minecraft.options.setCameraType(before);
        }
        before = null;
    }

    private int panelWidth() {
        return Math.min(MAX_WIDTH, Math.round(width * SHARE));
    }

    private int panelTop() {
        return navRoom() + MARGIN;
    }

    /** Only the panels are dark: the world stays clear. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fillGradient(0, 0, width, navRoom(), UNDER_NAV, UNDER_NAV);
        graphics.fill(MARGIN, panelTop(), MARGIN + panelWidth(), height - MARGIN, PANEL);
        graphics.fill(width - MARGIN - panelWidth(), panelTop(), width - MARGIN, height - MARGIN, PANEL);
    }

    // ------------------------------------------------------------------ what it shows

    @Override
    protected void build() {
        List<ResourceLocation> all = Skills.all(registries()).stream().filter(skills()::knows).toList();
        if (chosen == null && !all.isEmpty()) {
            chosen = atHand().stream().flatMap(Optional::stream).filter(all::contains).findFirst().orElse(all.getFirst());
        }
        int inner = panelWidth() - PADDING * 2;
        int innerHeight = height - MARGIN - panelTop() - PADDING * 2;
        // How many there are, where there is room for it
        boolean narrow = font.width(UiSkin.grandTitre(title)) + GAP + font.width(Page.small(count(all))) > inner;
        UiElement left = UiContainer.column(GAP,
                Page.heading(narrow ? Page.bigTitle(title) : new PageSides(inner, Page.bigTitle(title), Page.note(count(all)).color(UiTheme.TEXT_HINT)), inner), list(all, inner, innerHeight - Page.HEADING_HEIGHT - GAP));
        add(left, (UiRoots.Placement) (panel, screenWidth, screenHeight) -> panel.setPosition(MARGIN + PADDING, panelTop() + PADDING));
        add(side(inner, innerHeight), (UiRoots.Placement) (panel, screenWidth, screenHeight) ->
                panel.setPosition(screenWidth - MARGIN - panelWidth() + PADDING, panelTop() + PADDING));
        reveal = true;
    }

    private static Component count(List<ResourceLocation> some) {
        return Component.literal(String.valueOf(some.size()));
    }

    private UiElement list(List<ResourceLocation> all, int width, int height) {
        orbs.clear();
        rows.clear();
        int room = width - SCROLLBAR;
        UiContainer groups = UiContainer.column(GROUP_GAP);
        if (all.isEmpty()) {
            groups.add(Page.note(text("none")).color(UiTheme.TEXT_HINT).wrap(room));
        }
        // Those of no sect have an empty name, which comes first
        all.stream().collect(Collectors.groupingBy(id -> Skills.get(registries(), id).flatMap(Skill::sect).map(ResourceLocation::toString).orElse(""), TreeMap::new, Collectors.toList()))
                .values().forEach(group -> groups.add(group(group, room)));
        list = new UiScrollPanel(height, 0, new UiSpacer(room, 0), groups);
        return list;
    }

    private UiElement group(List<ResourceLocation> skills, int width) {
        UiContainer all = UiContainer.column(LINE_GAP, new PageSides(width, Page.title(sect(skills.getFirst())).color(SkillIcon.color(skills.getFirst())),
                Page.note(count(skills)).color(UiTheme.TEXT_HINT)));
        int columns = Math.max(1, width / CELL);
        for (int from = 0; from < skills.size(); from += columns) {
            List<ResourceLocation> row = skills.subList(from, Math.min(skills.size(), from + columns));
            rows.add(row);
            UiContainer line = UiContainer.row(0);
            row.forEach(id -> line.add(orb(id)));
            all.add(line);
        }
        return all;
    }

    private Component sect(ResourceLocation skill) {
        return Skills.get(registries(), skill).flatMap(Skill::sect).<Component>map(id -> Component.translatableWithFallback(id.toLanguageKey("sect", "name"), id.getPath())).orElse(text("free"));
    }

    private SkillOrb orb(ResourceLocation id) {
        SkillOrb orb = new SkillOrb(CELL, RADIUS, () -> Optional.of(id), () -> true)
                .chosenWhen(() -> id.equals(chosen)).atHandWhen(() -> atHand().contains(Optional.of(id))).onPress(button -> take(id, button));
        orb.tooltip(Skills.title(id));
        orbs.put(id, orb);
        return orb;
    }

    /** The chosen skill, and under it the slots. */
    private UiElement side(int width, int height) {
        slots.clear();
        UiContainer places = UiContainer.row((width - BIG * PlayerSkills.SLOTS) / (PlayerSkills.SLOTS + 1));
        places.add(new UiSpacer(0, 0));
        for (int i = 0; i < PlayerSkills.SLOTS; i++) {
            int place = i;
            SkillOrb slot = new SkillOrb(BIG, BIG_RADIUS, () -> shown(place), () -> true)
                    .chosenWhen(() -> chosen != null && shown(place).equals(Optional.of(chosen))).onPress(button -> press(place, button));
            slot.tooltip(() -> List.of(shown(place).map(Skills::title).orElse(text("empty"))));
            slots.add(slot);
            places.add(UiContainer.column(0, slot, Page.note(Page.fit(font, SkillKeys.castKey(place), BIG)).color(UiTheme.TEXT_TITLE)).align(UiContainer.Align.CENTER));
        }
        UiContainer sets = UiContainer.row(0);
        for (int i = 0; i < PlayerSkills.SETS; i++) {
            int one = i;
            SetTab tab = new SetTab(one, () -> set() == one, () -> skills().isEmpty(one), () -> SkillSets.choose(one));
            tab.tooltip(text("set", one + 1));
            sets.add(tab);
        }
        UiElement atHand = UiContainer.column(GAP, Page.heading(new PageSides(width, Page.title(Page.fit(font, text("slots"), width - SetTab.WIDTH * PlayerSkills.SETS - GAP, UiSkin::texte)), sets), width), UiContainer.column(GAP, places, Page.note(() -> Page.fit(font, hint(), width)).color(UiTheme.TEXT_HINT)));
        atHand.measure(font);
        return UiContainer.column(GAP, new UiScrollPanel(height - atHand.height() - GAP, 0, new UiSpacer(width - SCROLLBAR, 0),
                new UiLive<>(() -> new Shown(chosen, skills(), choice()), now -> detail(width - SCROLLBAR))), atHand);
    }

    /** What the keys of the slots would do. */
    private Component hint() {
        if (chosen == null) {
            return Component.empty();
        }
        int place = atHand().indexOf(Optional.of(chosen));
        return place >= 0 ? text("hint.remove", SkillKeys.castKey(place))
                : text("hint.equip", IntStream.range(0, PlayerSkills.SLOTS).mapToObj(slot -> SkillKeys.castKey(slot).getString()).collect(Collectors.joining(" · ")));
    }

    /** What the detail is made from. */
    private record Shown(@Nullable ResourceLocation skill, PlayerSkills skills, Optional<ResourceLocation> choice) {
    }

    /** The formation that the chosen skill draws, if it is one of those that offer some. */
    private Optional<ResourceLocation> choice() {
        return Optional.ofNullable(chosen).flatMap(id -> Skills.get(registries(), id)).flatMap(skill -> skill.effect().choice(minecraft.player));
    }

    /** What is in a slot, if a datapack did not take it away. */
    private Optional<ResourceLocation> shown(int slot) {
        return atHand().get(slot).filter(id -> Skills.get(registries(), id).isPresent());
    }

    private UiElement detail(int width) {
        ResourceLocation id = chosen;
        Skill skill = id == null ? null : Skills.get(registries(), id).orElse(null);
        UiContainer all = UiContainer.column(GAP);
        if (skill == null) {
            return all;
        }
        int beside = width - BIG - GAP;
        all.add(UiContainer.row(GAP, new SkillOrb(BIG, BIG_RADIUS, () -> Optional.of(id), () -> true), UiContainer.column(LINE_GAP,
                Page.title(Skills.title(id)).wrap(beside), Page.note(sect(id)).color(SkillIcon.color(id)), Page.hint(skill.realmName()).wrap(beside))).align(UiContainer.Align.CENTER));
        all.add(Page.note(Skills.description(id)).wrap(width));
        List<ResourceLocation> choices = skill.effect().choices(minecraft.player);
        if (!choices.isEmpty()) {
            all.add(Page.section(text("formation"), width, choices(id, choices, width)));
        }
        int rank = rank(id, skill);
        UiContainer facts = UiContainer.column(LINE_GAP, fact(text("cost"), Page.note(text("cost.value", SkillEffect.Fact.number(100 * skill.cost(minecraft.player, rank))))));
        for (SkillEffect.Fact fact : skill.effect().facts(minecraft.player, rank, skill.mastery().costAt(rank))) {
            facts.add(fact(fact.name(), Page.note(fact.value()).wrap(width - NAMES)));
        }
        all.add(Page.section(text("effects"), width, facts));
        int ranks = skill.mastery().ranks();
        int uses = skills().uses(id);
        UiContainer mastery = UiContainer.column(LINE_GAP, Page.note(text("mastery.value", rank, ranks)), new PagePips(rank, ranks));
        skill.mastery().next(uses).ifPresent(needed -> mastery.add(Page.hint(text("mastery.next", uses, needed)).wrap(width)));
        all.add(Page.section(text("mastery"), width, mastery));
        return all;
    }

    /** The formations that a skill offers, with the name of the one it draws. */
    private UiElement choices(ResourceLocation skill, List<ResourceLocation> some, int width) {
        UiContainer all = UiContainer.column(LINE_GAP);
        choice().ifPresent(now -> all.add(Page.note(nameOf(now)).wrap(width)));
        int columns = Math.max(1, width / ChoiceButton.SIDE);
        for (int from = 0; from < some.size(); from += columns) {
            UiContainer line = UiContainer.row(0);
            for (ResourceLocation one : some.subList(from, Math.min(some.size(), from + columns))) {
                ChoiceButton button = new ChoiceButton(FormationSigns.texture(registries().registryOrThrow(CTDRegistries.FORMATION).getOrThrow(formation(one)).look()),
                        () -> choice().equals(Optional.of(one)), () -> PacketDistributor.sendToServer(new ChooseForSkillPayload(skill, one)));
                button.tooltip(nameOf(one));
                line.add(button);
            }
            all.add(line);
        }
        return all;
    }

    private static ResourceKey<Formation> formation(ResourceLocation id) {
        return ResourceKey.create(CTDRegistries.FORMATION, id);
    }

    private static Component nameOf(ResourceLocation formation) {
        return Formation.displayName(formation(formation));
    }

    private static UiElement fact(Component name, UiElement value) {
        return UiContainer.row(0, Page.hint(name).wrap(NAMES), value);
    }

    // ------------------------------------------------------------------ what the player does

    private void take(ResourceLocation skill, int button) {
        chosen = skill;
        held = button == InputConstants.MOUSE_BUTTON_LEFT;
    }

    private void press(int slot, int button) {
        if (button == InputConstants.MOUSE_BUTTON_RIGHT) {
            equip(slot, Optional.empty());
        } else if (button == InputConstants.MOUSE_BUTTON_LEFT && chosen != null) {
            equip(slot, Optional.of(chosen));
        }
    }

    private void equip(int slot, Optional<ResourceLocation> skill) {
        if (!skill.equals(atHand().get(slot))) {
            PacketDistributor.sendToServer(new EquipSkillPayload(set(), slot, skill));
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        for (int slot = 0; slot < PlayerSkills.SLOTS; slot++) {
            if (SkillKeys.CAST.get(slot).matches(keyCode, scanCode)) {
                if (chosen != null) {
                    equip(slot, atHand().get(slot).equals(Optional.of(chosen)) ? Optional.empty() : Optional.of(chosen));
                }
                return true;
            }
        }
        if (keyCode >= InputConstants.KEY_1 && keyCode < InputConstants.KEY_1 + PlayerSkills.SETS) {
            SkillSets.choose(keyCode - InputConstants.KEY_1);
            return true;
        }
        switch (keyCode) {
            case InputConstants.KEY_LEFT -> step(-1);
            case InputConstants.KEY_RIGHT -> step(1);
            case InputConstants.KEY_UP -> climb(-1);
            case InputConstants.KEY_DOWN -> climb(1);
            default -> {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
        }
        return true;
    }

    /** To the next skill, in the next row after the last one. */
    private void step(int by) {
        List<ResourceLocation> all = rows.stream().flatMap(List::stream).toList();
        go(all, all.indexOf(chosen) + by);
    }

    /** To the next row, in the same column if it is long enough. */
    private void climb(int by) {
        for (int row = 0; row < rows.size(); row++) {
            int column = rows.get(row).indexOf(chosen);
            if (column >= 0) {
                if (row + by >= 0 && row + by < rows.size()) {
                    List<ResourceLocation> next = rows.get(row + by);
                    go(next, Math.min(column, next.size() - 1));
                }
                return;
            }
        }
    }

    private void go(List<ResourceLocation> some, int index) {
        if (index >= 0 && index < some.size()) {
            chosen = some.get(index);
            reveal = true;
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
        if (reveal) {
            ui().layout(font, width, height);
            Optional.ofNullable(orbs.get(chosen)).ifPresent(orb -> list.show(orb, ABOVE));
            reveal = false;
        }
        super.render(graphics, mouseX, mouseY, partialTick);
        if (dragging) {
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, DEPTH);
            SkillOrb.draw(graphics, Optional.of(chosen), mouseX, mouseY, RADIUS, SkillIcon.color(chosen), UiTheme.TEXT_TITLE, 1);
            graphics.pose().popPose();
        }
    }
}
