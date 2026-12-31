package net.ctd.ctdmod.client.village;

import java.util.List;

import org.lwjgl.glfw.GLFW;

import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.village.murim.talk.AnswerPayload;
import net.ctd.ctdmod.village.murim.talk.SpeechPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FastColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;

/** Someone talks to the player: what they say on the left, what can be answered on the right, over the bottom of the world that goes on. */
final class TalkScreen extends Screen {
    private static final int NIGHT = 0x080B20;
    private static final int DARK = 215;
    /** Above the band the dark comes little by little. */
    private static final int FADE = 22;
    private static final int LINE = 12;
    private static final int ROW = 18;
    /** With the reason why it cannot be chosen, under it. */
    private static final int REFUSED = 28;
    private static final int GAP = 2;
    private static final int PADDING = 10;
    private static final int HEAD = 26;
    private static final int LEAST = 92;
    private static final int ICON = 16;
    /** Of the width of the screen: where what is said and the answers begin, and where they end. */
    private static final float LEFT = 0.0625f;
    private static final float MIDDLE = 0.52f;
    private static final float RIGHT = 0.956f;
    /** Letters in a tick. */
    private static final float SPEED = 1.8f;
    private static final int BLINK = 8;

    private SpeechPayload speech;
    private List<FormattedCharSequence> lines = List.of();
    private int letters;
    private float time;
    private int chosen;

    TalkScreen(SpeechPayload speech) {
        super(speech.name());
        this.speech = speech;
    }

    void hear(SpeechPayload next) {
        speech = next;
        time = 0;
        chosen = 0;
        init();
    }

    static void leave(int page) {
        PacketDistributor.sendToServer(new AnswerPayload(page, AnswerPayload.LEAVES));
    }

    @Override
    protected void init() {
        lines = font.split(speech.line(), middle() - left() - PADDING);
        letters = lines.stream().mapToInt(TalkScreen::count).sum();
    }

    private static int count(FormattedCharSequence line) {
        int[] count = {0};
        line.accept((at, style, letter) -> {
            count[0]++;
            return true;
        });
        return count[0];
    }

    private int left() {
        return Math.round(width * LEFT);
    }

    private int middle() {
        return Math.round(width * MIDDLE);
    }

    private int right() {
        return Math.round(width * RIGHT);
    }

    private int top() {
        return height - Math.max(LEAST, Math.max(HEAD + lines.size() * LINE, rows(0)) + PADDING);
    }

    private int row(int number) {
        return height - PADDING - rows(number);
    }

    /** How high all those from this one are. */
    private int rows(int first) {
        return speech.options().stream().skip(first).mapToInt(option -> tall(option) + GAP).sum();
    }

    private static int tall(SpeechPayload.Option option) {
        return option.refusal().isPresent() ? REFUSED : ROW;
    }

    // ------------------------------------------------------------------ how it looks
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int full = FastColor.ARGB32.color(DARK, NIGHT);
        graphics.fillGradient(0, top() - FADE, width, top(), NIGHT, full);
        graphics.fill(0, top(), width, height, full);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        time += minecraft.getTimer().getRealtimeDeltaTicks();
        say(graphics);
        for (int i = 0; i < speech.options().size(); i++) {
            answer(graphics, i, speech.options().get(i));
        }
        int over = over(mouseX, mouseY);
        if (over >= 0 && !speech.options().get(over).icon().isEmpty()) {
            graphics.renderTooltip(font, speech.options().get(over).icon(), mouseX, mouseY);
        }
    }

    private void say(GuiGraphics graphics) {
        int x = left();
        int y = top() + 5;
        Component name = speech.name().copy().withStyle(ChatFormatting.BOLD);
        graphics.drawString(font, name, x, y, UiTheme.TEXT_TITLE);
        int role = x + font.width(name) + 8;
        graphics.drawString(font, shorten(speech.role(), middle() - PADDING - role), role, y, UiTheme.TEXT_HINT);
        graphics.fill(x, y + 12, middle() - PADDING, y + 13, UiTheme.BORDER_FAINT);
        graphics.fill(x, y + 12, x + font.width(name) + 4, y + 13, UiTheme.BORDER);
        int left = isSaying() ? Math.round(time * SPEED) : letters;
        for (int i = 0; i < lines.size() && left >= 0; i++) {
            FormattedCharSequence line = lines.get(i);
            int most = left;
            int end = graphics.drawString(font, sink -> {
                int[] count = {0};
                return line.accept((at, style, letter) -> count[0]++ >= most || sink.accept(at, style, letter));
            }, x, top() + HEAD + i * LINE, UiTheme.TEXT);
            left -= count(line);
            if (i == lines.size() - 1 && !isSaying() && (int) time / BLINK % 2 == 0) {
                graphics.fill(end + 4, top() + HEAD + i * LINE + 2, end + 8, top() + HEAD + i * LINE + 6, UiTheme.TEXT_TITLE);
            }
        }
    }

    private void answer(GuiGraphics graphics, int number, SpeechPayload.Option option) {
        boolean isPossible = option.refusal().isEmpty();
        boolean isChosen = isPossible && number == chosen;
        int x = middle();
        int y = row(number);
        UiTheme.drawButton(graphics, x, y, right() - x, tall(option), isChosen, isPossible);
        graphics.drawString(font, String.valueOf(number + 1), x + 7, y + 5, isPossible ? UiTheme.TEXT_TITLE : UiTheme.TEXT_DISABLED);
        int text = x + ICON + 4;
        if (!option.icon().isEmpty()) {
            graphics.renderItem(option.icon(), text - 1, y + 1);
            if (option.icon().getCount() > 1) {
                graphics.renderItemDecorations(font, option.icon(), text - 1, y + 1);
            }
            text += ICON + 4;
        }
        int end = right() - 8;
        if (option.refusal().isPresent()) {
            graphics.drawString(font, shorten(option.refusal().get(), end - text), text, y + 16, UiTheme.DANGER_TEXT);
        }
        if (!option.price().isEmpty()) {
            String count = String.valueOf(option.price().getCount());
            end -= ICON;
            graphics.renderItem(new ItemStack(option.price().getItem()), end + 3, y + 1);
            end -= font.width(count);
            graphics.drawString(font, count, end, y + 5, isPossible ? UiTheme.GOOD_TEXT : UiTheme.TEXT_DISABLED);
        }
        graphics.drawString(font, shorten(option.text(), end - 6 - text), text, y + 5, !isPossible ? UiTheme.TEXT_DISABLED : isChosen ? UiTheme.HIGHLIGHT : UiTheme.TEXT);
    }

    private FormattedCharSequence shorten(Component text, int most) {
        if (font.width(text) <= most) {
            return text.getVisualOrderText();
        }
        return Language.getInstance().getVisualOrder(FormattedText.composite(font.substrByWidth(text, Math.max(0, most - font.width("..."))), FormattedText.of("...")));
    }

    private boolean isSaying() {
        return time * SPEED < letters;
    }

    // ------------------------------------------------------------------ what the player does
    private int over(double mouseX, double mouseY) {
        for (int i = 0; i < speech.options().size(); i++) {
            if (mouseX >= middle() && mouseX < right() && mouseY >= row(i) && mouseY < row(i) + tall(speech.options().get(i))) {
                return i;
            }
        }
        return -1;
    }

    private void choose(int number) {
        if (number >= 0 && number < speech.options().size() && speech.options().get(number).refusal().isEmpty()) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1));
            PacketDistributor.sendToServer(new AnswerPayload(speech.page(), number));
        }
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        int over = over(mouseX, mouseY);
        chosen = over >= 0 ? over : chosen;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int over = over(mouseX, mouseY);
        if (over >= 0) {
            choose(over);
        } else {
            time = Math.max(time, letters / SPEED);
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        move(scrollY > 0 ? -1 : 1);
        return true;
    }

    /** To the next one that can be chosen. */
    private void move(int step) {
        int count = speech.options().size();
        for (int i = 1; i <= count; i++) {
            int next = Math.floorMod(chosen + i * step, count);
            if (speech.options().get(next).refusal().isEmpty()) {
                chosen = next;
                return;
            }
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        switch (key) {
            case GLFW.GLFW_KEY_UP -> move(-1);
            case GLFW.GLFW_KEY_DOWN -> move(1);
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER, GLFW.GLFW_KEY_SPACE -> {
                if (isSaying()) {
                    time = letters / SPEED;
                } else {
                    choose(chosen);
                }
            }
            default -> {
                if (key >= GLFW.GLFW_KEY_1 && key <= GLFW.GLFW_KEY_9) {
                    choose(key - GLFW.GLFW_KEY_1);
                } else if (key >= GLFW.GLFW_KEY_KP_1 && key <= GLFW.GLFW_KEY_KP_9) {
                    choose(key - GLFW.GLFW_KEY_KP_1);
                } else {
                    return super.keyPressed(key, scan, modifiers);
                }
            }
        }
        return true;
    }

    @Override
    public void onClose() {
        leave(speech.page());
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
