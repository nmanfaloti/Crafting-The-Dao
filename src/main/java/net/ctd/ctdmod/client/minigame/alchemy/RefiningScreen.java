package net.ctd.ctdmod.client.minigame.alchemy;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.alchemy.FusionOrder.Floating;
import net.ctd.ctdmod.alchemy.FusionOrder.Step;
import net.ctd.ctdmod.alchemy.RefiningGame.Stage;
import net.ctd.ctdmod.alchemy.RefiningGame.State;
import net.ctd.ctdmod.blockentity.alchemy.AlchemyCauldronEntity;
import net.ctd.ctdmod.client.alchemy.FusionCircle;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiContainer.Align;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiPanel;
import net.ctd.ctdmod.client.ui.widget.UiSteps;
import net.ctd.ctdmod.minigame.MiniGameInput;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * Screen of the refining mini-game: a skill check, so nothing to read. One block under the cauldron holds the steps as
 * signs, the one gauge of the moment and the key that acts on it; colours and throbbing tell what to do.
 */
public class RefiningScreen extends HeatScreen<State> {
    private static final String KEY = "minigame.ctdmod.alchemy_refining";
    /** Plant, mingling essences, pill, open cauldron: one per {@link Stage}. */
    private static final List<UiSkin.Motif> STAGE_SIGNS = List.of(
            UiSkin.Motif.LEAF, UiSkin.Motif.ESSENCES, UiSkin.Motif.PILL, UiSkin.Motif.CAULDRON);

    public RefiningScreen(int sessionId, State initialState) {
        super(Component.translatable(KEY), sessionId, initialState, State::opening);
    }

    /** The ingredients of the Fusion float over the cauldron itself. */
    @Override
    protected boolean isPlayedInWorld() {
        return state().stage() == Stage.FUSION;
    }

    /** Sends back the ingredient the player aims at. */
    @Override
    protected boolean onWorldClick() {
        Optional<Floating> aimed = aimedIngredient();
        aimed.ifPresent(item -> sendInput(MiniGameInput.choose(item.place())));
        return aimed.isPresent();
    }

    // LAYOUT

    @Override
    protected void build() {
        add(UiPanel.column(6,
                new UiSteps(STAGE_SIGNS, () -> state().stage().ordinal(), this::stageProgress),
                heatPart().visibleWhen(() -> state().stage().isHeated()),
                fusionPart().visibleWhen(() -> state().stage() == Stage.FUSION),
                needlePart(new UiPills(() -> state().opening().pills(), () -> state().opening().maxPills())).visibleWhen(() -> state().stage() == Stage.OPENING))
                .backdrop(UiSkin.Fond.ALCHIMIE).align(Align.CENTER), HeatScreen::overHotbar);
        add(UiLabel.of(this::aimedName).color(this::aimedColor).shadow(), RefiningScreen::underCrosshair);
    }

    private static void underCrosshair(UiElement label, int screenWidth, int screenHeight) {
        label.setPosition((screenWidth - label.width()) / 2, screenHeight / 2 + 12);
    }

    /** Fusion: the ingredients in order (or "?"), the next one lit. */
    private UiElement fusionPart() {
        UiContainer steps = UiContainer.row(4);
        for (int i = 0; i < AlchemyCauldronEntity.MAX_FLOATING; i++) {
            int index = i;
            steps.add(new UiFusionStep(() -> state().fusion().steps().get(index), () -> index == nextIndex())
                    .visibleWhen(() -> index < state().fusion().steps().size()));
        }
        return steps;
    }

    // WHERE THE REFINING IS

    /** Each heating is half of the refining. */
    private float stageProgress() {
        float progress = lerp(previousState().progress(), state().progress());
        return switch (state().stage()) {
            case EXTRACTION -> progress * 2;
            case CONDENSATION -> progress * 2 - 1;
            case FUSION -> {
                List<Step> steps = state().fusion().steps();
                yield steps.isEmpty() ? 0 : (float) steps.stream().filter(Step::added).count() / steps.size();
            }
            case OPENING -> 0;
        };
    }

    // FUSION

    /** The first ingredient not sent back yet, or -1. */
    private int nextIndex() {
        List<Step> steps = state().fusion().steps();
        for (int i = 0; i < steps.size(); i++) {
            if (!steps.get(i).added()) {
                return i;
            }
        }
        return -1;
    }

    private Optional<Floating> aimedIngredient() {
        return state().stage() == Stage.FUSION ? FusionCircle.aimed(state().fusion().pos(), 1f) : Optional.empty();
    }

    /** "Apple", or "2 × Apple". */
    private Component aimedName() {
        return aimedIngredient().map(Floating::stack).map(stack -> stack.getCount() == 1 ? stack.getHoverName()
                : Component.translatable("insight.ctdmod.alchemy_cauldron.count", stack.getCount(), stack.getHoverName()))
                .orElse(Component.empty());
    }

    /** Green on the ingredient whose turn it is, for who knows the recipe. */
    private int aimedColor() {
        int next = nextIndex();
        boolean right = next >= 0 && aimedIngredient().filter(item ->
                ItemStack.isSameItemSameComponents(item.stack(), state().fusion().steps().get(next).stack())).isPresent();
        return right ? UiTheme.GOOD_TEXT : UiTheme.TEXT;
    }
}
