package net.ctd.ctdmod.client.minigame.alchemy;

import java.util.List;

import net.ctd.ctdmod.alchemy.repair.RepairGame.Stage;
import net.ctd.ctdmod.alchemy.repair.RepairGame.State;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiContainer.Align;
import net.ctd.ctdmod.client.ui.UiSkin;
import net.ctd.ctdmod.client.ui.widget.UiItem;
import net.ctd.ctdmod.client.ui.widget.UiPanel;
import net.ctd.ctdmod.client.ui.widget.UiSteps;
import net.minecraft.network.chat.Component;

/** Screen of the repair of a cauldron: melt, seal, and see the durability come back. */
public class RepairScreen extends HeatScreen<State> {
    /** Molten metal, whole cauldron: one per {@link Stage}. */
    private static final List<UiSkin.Motif> STAGE_SIGNS = List.of(UiSkin.Motif.ESSENCES, UiSkin.Motif.CAULDRON);

    public RepairScreen(int sessionId, State initialState) {
        super(Component.translatable("minigame.ctdmod.cauldron_repair"), sessionId, initialState, State::seal);
    }

    @Override
    protected void build() {
        add(UiPanel.column(6,
                new UiSteps(STAGE_SIGNS, () -> state().stage().ordinal(),
                        () -> state().stage() == Stage.MELTING ? lerp(previousState().melted(), state().melted()) : 0),
                heatPart().visibleWhen(() -> state().stage() == Stage.MELTING),
                needlePart(new UiPills(() -> state().seal().pills(), () -> state().seal().maxPills()))
                        .visibleWhen(() -> state().stage() == Stage.SEALING),
                UiContainer.row(6,
                        new UiItem(() -> state().material()),
                        new UiDurability(() -> state().durability(), () -> state().maxDurability())).align(Align.CENTER))
                .backdrop(UiSkin.Fond.ALCHIMIE).align(Align.CENTER), HeatScreen::overHotbar);
    }
}
