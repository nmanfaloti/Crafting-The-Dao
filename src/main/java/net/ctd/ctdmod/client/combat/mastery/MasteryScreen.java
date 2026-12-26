package net.ctd.ctdmod.client.combat.mastery;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.client.combat.hud.Signs;
import net.ctd.ctdmod.client.ui.CTDScreen;
import net.ctd.ctdmod.client.ui.RoundPainter;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.combat.mastery.MasteryLevel;
import net.ctd.ctdmod.combat.mastery.MasteryRules;
import net.ctd.ctdmod.combat.mastery.StyleMastery;
import net.ctd.ctdmod.combat.mastery.StyleProgress;
import net.ctd.ctdmod.combat.mastery.Trial;
import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.combat.style.PlayerStyles;
import net.ctd.ctdmod.combat.style.StyleKnowledge;
import net.ctd.ctdmod.forge.weapon.ForgeWeapons;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** The page of the styles: a weapon above, the sign of its style in the middle, its techniques on the left, and what is to be done on the right. */
public final class MasteryScreen extends CTDScreen {
    /** What it is drawn in, then made as large as the screen, whatever the scale of the interface. */
    private static final int WIDTH = 560;
    private static final int HEIGHT = 306;
    /** Share of the screen it takes: some air is left around. */
    private static final float FILLS = 0.92f;
    private static final int MIDDLE = WIDTH / 2;

    private static final int ROW = 30;
    private static final int SIGN_Y = 168;
    private static final float SIGN_RADIUS = 44;
    private static final float SIGN_SIDE = 62;
    private static final float RING = 54;
    private static final float RING_WIDTH = 3;
    private static final int LEVELS_FROM = 65;
    private static final int GROUND = 0xE10A0E26;
    private static final int HALO = 0xFF5078E6;
    /** The night over the world behind, above and below. */
    private static final int NIGHT_ABOVE = 0xC0101A3C;
    private static final int NIGHT_BELOW = 0xD0060A18;
    /** What is not reached yet. */
    private static final int OFF = 0xFF8C8471;

    private static final int NAME_Y = 240;
    private static final int POINTS_Y = 262;
    private static final int STYLE_ARROWS = 14;

    private static final int LEFT = 16;
    private static final int RIGHT = 410;
    private static final int COLUMN = 134;
    private static final int TOP = 106;
    private static final int RULE = 17;
    private static final int LINE = 11;
    private static final int WORTH_LINE = 14;
    private static final int TECHNIQUE = 43;
    private static final float TECHNIQUE_RADIUS = 14;
    private static final float TECHNIQUE_SIDE = 19;
    private static final float LOCK = 9;
    private static final int KEY_HEIGHT = 13;
    private static final int KEY_MARGIN = 3;
    private static final int KEY_GROUND = 0xC0202A58;

    /** What gives points, those worth the same together. */
    private static final List<List<String>> WORTH = List.of(List.of("defeat"), List.of("deflect", "counter", "dodge"), List.of("break", "execute"), List.of("defeat_disciple", "defeat_expert", "defeat_master"));

    private final LocalPlayer player;
    private WeaponCarousel carousel;
    /** Which of the styles of the weapon is shown. */
    private int which;
    private double scrolled;

    MasteryScreen(LocalPlayer player) {
        super(MasteryWords.of("title"));
        this.player = player;
    }

    @Override
    protected void build() {
        String weapon = carousel != null ? carousel.chosen().weapon() : CombatStyles.of(player.getMainHandItem()).orElse(CombatStyles.SWORD);
        PlayerStyles known = StyleKnowledge.of(player);
        List<WeaponCarousel.Entry> entries = new ArrayList<>();
        int chosen = 0;
        for (var item : ForgeWeapons.ALL) {
            ItemStack icon = item.toStack();
            String kind = CombatStyles.of(icon).orElse(null);
            if (kind == null || entries.stream().anyMatch(one -> one.weapon().equals(kind)) || styles(kind).findAny().isEmpty()) {
                continue;
            }
            // that of the style they fight in, else of the first one they know
            StyleProgress progress = known.progress(Stream.concat(Stream.of(known.of(kind)), styles(kind)).filter(known::knows).findFirst().orElse(kind));
            chosen = kind.equals(weapon) ? entries.size() : chosen;
            entries.add(new WeaponCarousel.Entry(kind, MasteryWords.weapon(kind), icon, progress, styles(kind).anyMatch(known::knows)));
        }
        carousel = new WeaponCarousel(entries, chosen, MIDDLE, ROW);
        which = first();
    }

    private Stream<String> styles(String weapon) {
        return CombatStyles.learnable(player.registryAccess()).filter(style -> CombatStyles.weapon(style).equals(weapon));
    }

    private List<String> styles() {
        return styles(carousel.chosen().weapon()).toList();
    }

    /** The one they fight in comes first. */
    private int first() {
        return Math.max(0, styles().indexOf(StyleKnowledge.of(player).of(carousel.chosen().weapon())));
    }

    // ------------------------------------------------------------------ what is asked

    private float fit() {
        return FILLS * Math.min((float) width / WIDTH, (float) height / HEIGHT);
    }

    private double pageX(double mouseX) {
        return (mouseX - (width - WIDTH * fit()) / 2) / fit();
    }

    private double pageY(double mouseY) {
        return (mouseY - (height - HEIGHT * fit()) / 2) / fit();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = pageX(mouseX), y = pageY(mouseY);
        if (carousel.click(x, y)) {
            which = first();
            return true;
        }
        if (styles().size() > 1 && Math.abs(y - NAME_Y - LINE / 2f) < LINE && Math.abs(x - MIDDLE) < LEVELS_FROM * 2) {
            which = Math.floorMod(which + (x < MIDDLE ? -1 : 1), styles().size());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scrolled += scrollY;
        int by = (int) scrolled;
        if (by != 0) {
            scrolled -= by;
            turn(-by);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (key == InputConstants.KEY_LEFT || key == InputConstants.KEY_RIGHT) {
            turn(key == InputConstants.KEY_LEFT ? -1 : 1);
            return true;
        }
        if (MasteryKeys.PAGE.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    private void turn(int by) {
        carousel.turn(by);
        which = first();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ------------------------------------------------------------------ how it looks

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        MasteryRules rules = MasteryRules.of(player.registryAccess());
        String style = styles().get(which);
        PlayerStyles known = StyleKnowledge.of(player);
        StyleProgress progress = known.progress(style);
        boolean learned = known.knows(style);
        graphics.pose().pushPose();
        graphics.pose().translate((width - WIDTH * fit()) / 2, (height - HEIGHT * fit()) / 2, 0);
        UiSkin.avecEchelle(graphics, fit(), () -> {
            drawSign(graphics, rules, style, progress, learned);
            drawTechniques(graphics, style, progress, learned);
            drawTrial(graphics, rules, style, progress, learned);
            drawWorth(graphics, rules);
            carousel.render(graphics, rules);
        });
        graphics.pose().popPose();
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fillGradient(0, 0, width, height, NIGHT_ABOVE, NIGHT_BELOW);
    }

    private void drawSign(GuiGraphics graphics, MasteryRules rules, String style, StyleProgress progress, boolean learned) {
        UiSkin.motif(graphics, UiSkin.Motif.GLOW, MIDDLE, SIGN_Y, SIGN_RADIUS * 5.5f, SIGN_RADIUS * 5.5f, UiSkin.fade(HALO, 0.4f));
        RoundPainter painter = new RoundPainter(graphics, MIDDLE, SIGN_Y);
        painter.disc(SIGN_RADIUS, GROUND, GROUND);
        painter.band(SIGN_RADIUS, SIGN_RADIUS + 0.8f, 0, 1, UiTheme.BORDER, UiTheme.BORDER);
        LevelRing.draw(painter, RING, RING_WIDTH, rules, learned ? progress : StyleProgress.NONE, 1);
        painter.finish();
        Signs.draw(graphics, Signs.of(Optional.of(style)), MIDDLE, SIGN_Y, SIGN_SIDE, learned ? UiTheme.TEXT_TITLE : OFF);
        int count = MasteryLevel.values().length;
        for (MasteryLevel level : MasteryLevel.values()) {
            float turn = -0.25f + (level.ordinal() + 0.5f) / count;
            float x = painter.x(LEVELS_FROM, turn);
            Component name = UiSkin.titre(level.title());
            int color = learned && progress.level().reaches(level) ? UiTheme.TEXT_TITLE : OFF;
            write(graphics, name, x < MIDDLE ? x - font.width(name) : x, painter.y(LEVELS_FROM, turn) - 4, color);
        }
        Component title = UiSkin.titreDePage(CombatStyles.title(style));
        middle(graphics, title, MIDDLE, NAME_Y, learned ? UiTheme.TEXT_TITLE : OFF);
        if (styles().size() > 1) {
            float aside = font.width(title) / 2f + STYLE_ARROWS;
            middle(graphics, UiSkin.grandTitre(Component.literal("‹")), MIDDLE - aside, NAME_Y, UiTheme.BORDER);
            middle(graphics, UiSkin.grandTitre(Component.literal("›")), MIDDLE + aside, NAME_Y, UiTheme.BORDER);
        }
        MasteryLevel next = progress.level().next();
        Component points = !learned ? MasteryWords.of("unknown") : next == null ? progress.level().title() : MasteryWords.of("points", progress.level().title(), progress.points(), rules.asks(next));
        middle(graphics, UiSkin.titre(points), MIDDLE, POINTS_Y, learned ? UiTheme.TEXT : UiTheme.TEXT_HINT);
    }

    private void drawTechniques(GuiGraphics graphics, String style, StyleProgress progress, boolean learned) {
        int y = heading(graphics, MasteryWords.of("techniques"), LEFT, TOP) + (int) TECHNIQUE_RADIUS + 5;
        boolean sooner = learned && progress.level().reaches(MasteryLevel.ADEPT);
        boolean open = learned && progress.level().reaches(MasteryLevel.MASTER);
        drawTechnique(graphics, style, Signs.TECHNIQUE, MasteryWords.technique(style), sooner ? MasteryWords.of("sooner", MasteryWords.sooner()) : Component.empty(), y, learned);
        drawTechnique(graphics, style, Signs.SECRET, MasteryWords.secret(style), open ? MasteryWords.of("kept") : MasteryWords.of("kept.from", MasteryLevel.MASTER.title()), y + TECHNIQUE, open);
        boolean whole = learned && progress.level() == MasteryLevel.UNITY;
        int top = y + 2 * TECHNIQUE - 8;
        write(graphics, UiSkin.titre(MasteryLevel.UNITY.title()), LEFT, top, whole ? UiTheme.TEXT_TITLE : OFF);
        paragraph(graphics, MasteryWords.opens(style, MasteryLevel.UNITY), LEFT, top + LINE + 2, whole ? UiTheme.TEXT : UiTheme.TEXT_HINT);
    }

    private void drawTechnique(GuiGraphics graphics, String style, String sign, Component name, Component how, int y, boolean open) {
        float x = LEFT + TECHNIQUE_RADIUS + 1;
        RoundPainter painter = new RoundPainter(graphics, x, y);
        int edge = open ? UiTheme.BORDER : OFF;
        painter.disc(TECHNIQUE_RADIUS, GROUND, GROUND);
        painter.band(TECHNIQUE_RADIUS, TECHNIQUE_RADIUS + 0.7f, 0, 1, edge, edge);
        painter.finish();
        Signs.draw(graphics, Signs.of(style, sign), x, y, TECHNIQUE_SIDE, open ? UiTheme.TEXT : OFF);
        if (!open) {
            UiSkin.motif(graphics, UiSkin.Motif.LOCK, x + TECHNIQUE_RADIUS * 0.75f, y + TECHNIQUE_RADIUS * 0.75f, LOCK, LOCK, UiTheme.TEXT_HINT);
        }
        int text = LEFT + 2 * (int) TECHNIQUE_RADIUS + 9;
        write(graphics, UiSkin.titre(name), text, y - 10, open ? UiTheme.TEXT : OFF);
        int after = key(graphics, MasteryWords.button(), text, y + 2);
        write(graphics, UiSkin.noteDePage(how), after + KEY_MARGIN + 1, y + 4, UiTheme.TEXT_HINT);
    }

    /** A key as it is on a keyboard; tells where it ends. */
    private int key(GuiGraphics graphics, Component name, int x, int y) {
        Component text = UiSkin.noteDePage(name);
        int end = x + Math.max(KEY_HEIGHT, font.width(text) + 2 * KEY_MARGIN);
        graphics.fill(x, y, end, y + KEY_HEIGHT, KEY_GROUND);
        graphics.renderOutline(x, y, end - x, KEY_HEIGHT, UiTheme.BORDER_FAINT);
        middle(graphics, text, (x + end) / 2f, y + 3, UiTheme.TEXT);
        return end;
    }

    private void drawTrial(GuiGraphics graphics, MasteryRules rules, String style, StyleProgress progress, boolean learned) {
        MasteryLevel next = learned ? progress.level().next() : MasteryLevel.ADEPT;
        if (next == null) {
            paragraph(graphics, MasteryWords.of("whole"), RIGHT, heading(graphics, progress.level().title(), RIGHT, TOP), UiTheme.TEXT);
            return;
        }
        if (!learned) {
            paragraph(graphics, MasteryWords.of("unknown.how"), RIGHT, heading(graphics, MasteryWords.of("unknown"), RIGHT, TOP), UiTheme.TEXT);
            return;
        }
        Trial trial = CombatStyles.get(player.registryAccess(), style).mastery().trials().get(next);
        int y = heading(graphics, trial == null ? MasteryWords.of("next", next.title()) : MasteryWords.trial(next), RIGHT, TOP);
        y = paragraph(graphics, trial == null ? MasteryWords.opens(style, next) : MasteryWords.trial(style, next), RIGHT, y, UiTheme.TEXT) + 2;
        boolean waits = StyleMastery.trial(player, style).isPresent();
        Component how = waits ? MasteryWords.of("trial.open", MasteryNews.done(style), trial.count()) : MasteryWords.of("from", rules.asks(next));
        write(graphics, UiSkin.noteDePage(how), RIGHT, y, waits ? LevelRing.LIT : UiTheme.TEXT_HINT);
    }

    private void drawWorth(GuiGraphics graphics, MasteryRules rules) {
        int y = heading(graphics, MasteryWords.of("worth"), RIGHT, TOP + 84);
        for (List<String> deeds : WORTH) {
            int least = deeds.stream().mapToInt(rules::worth).min().orElse(0);
            int most = deeds.stream().mapToInt(rules::worth).max().orElse(0);
            Component points = UiSkin.nombreMoyen(least == most ? MasteryWords.of("worth.points", most) : MasteryWords.of("worth.between", least, most));
            write(graphics, UiSkin.noteDePage(MasteryWords.of("worth." + deeds.getFirst())), RIGHT, y, UiTheme.TEXT);
            write(graphics, points, RIGHT + COLUMN - font.width(points), y, LevelRing.LIT);
            y += WORTH_LINE;
        }
        paragraph(graphics, MasteryWords.of("worth.vary"), RIGHT, y + 2, UiTheme.TEXT_HINT);
    }

    // ------------------------------------------------------------------ writing

    /** Tells where what follows starts. */
    private int heading(GuiGraphics graphics, Component text, int x, int y) {
        write(graphics, UiSkin.grandTitre(text), x, y, UiTheme.TEXT_TITLE);
        graphics.fill(x, y + RULE, x + COLUMN, y + RULE + 1, UiTheme.BORDER_FAINT);
        return y + RULE + 7;
    }

    private int paragraph(GuiGraphics graphics, Component text, int x, int y, int color) {
        for (FormattedCharSequence line : font.split(UiSkin.noteDePage(text), COLUMN)) {
            graphics.drawString(font, line, x, y, color, true);
            y += LINE;
        }
        return y;
    }

    private void write(GuiGraphics graphics, Component text, float x, float y, int color) {
        graphics.drawString(font, text.getVisualOrderText(), x, y, color, true);
    }

    private void middle(GuiGraphics graphics, Component text, float x, float y, int color) {
        write(graphics, text, x - font.width(text) / 2f, y, color);
    }
}
