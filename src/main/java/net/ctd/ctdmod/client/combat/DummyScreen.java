package net.ctd.ctdmod.client.combat;

import com.mojang.blaze3d.platform.InputConstants;

import net.ctd.ctdmod.client.ClientConfig;
import net.ctd.ctdmod.client.ui.CTDScreen;
import net.ctd.ctdmod.client.ui.UiAnchor;
import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiButton;
import net.ctd.ctdmod.client.ui.widget.UiChoice;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.client.ui.widget.UiPanel;
import net.ctd.ctdmod.combat.foe.DummyBlows;
import net.ctd.ctdmod.combat.foe.DummyRhythm;
import net.ctd.ctdmod.combat.foe.TrainingDummyBlockEntity;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.network.DummySettingsPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.CommonComponents;
import net.neoforged.neoforge.network.PacketDistributor;

/** How a training dummy strikes: all the choices in sight, what each one trains, and whether redstone wakes it. */
public final class DummyScreen extends CTDScreen {
    private static final int WIDTH = 250;
    private static final int BUTTON = 18;
    private static final int LINES = 4;
    private static final int PARTS = 10;
    private static final int DONE = 80;
    private static final int OPAQUE = 0xFF000000;

    private final TrainingDummyBlockEntity dummy;

    private DummyScreen(TrainingDummyBlockEntity dummy) {
        super(CTDBlocks.TRAINING_DUMMY.block().getName());
        this.dummy = dummy;
    }

    public static void open(BlockPos pos) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level.getBlockEntity(pos) instanceof TrainingDummyBlockEntity dummy) {
            minecraft.setScreen(new DummyScreen(dummy));
        }
    }

    @Override
    protected void build() {
        add(UiPanel.column(PARTS,
                UiContainer.column(LINES, UiLabel.of(title).color(UiTheme.TEXT_TITLE),
                        UiLabel.of(() -> text(dummy.isAwake() ? "awake" : "asleep")).color(() -> dummy.isAwake() ? UiTheme.GOOD_TEXT : UiTheme.WARNING).wrap(WIDTH)),
                UiContainer.column(LINES, UiLabel.of(text("blows")),
                        new UiChoice<>(WIDTH, BUTTON, DummyBlows.values(), DummyBlows::displayName, DummyScreen::color, dummy::blows, blows -> choose(blows, dummy.rhythm())),
                        UiLabel.of(() -> dummy.blows().description()).color(UiTheme.TEXT_HINT).wrap(WIDTH)),
                UiContainer.column(LINES, UiLabel.of(text("rhythm")),
                        new UiChoice<>(WIDTH, BUTTON, DummyRhythm.values(), DummyRhythm::displayName, rhythm -> UiTheme.TEXT, dummy::rhythm, rhythm -> choose(dummy.blows(), rhythm))),
                new UiButton(DONE, BUTTON, CommonComponents.GUI_DONE, this::onClose)), UiAnchor.CENTER, 0);
    }

    private static Component text(String key) {
        return Component.translatable("combat.ctdmod.dummy." + key);
    }

    /** That of the signal that announces them. */
    private static int color(DummyBlows blows) {
        return switch (blows) {
            case RED -> OPAQUE | ClientConfig.rgb(ClientConfig.DEFLECT_COLOR);
            case GOLD -> OPAQUE | ClientConfig.rgb(ClientConfig.DODGE_COLOR);
            default -> UiTheme.TEXT;
        };
    }

    /** Known here at once: a second choice made before the server answers must not undo the first. */
    private void choose(DummyBlows blows, DummyRhythm rhythm) {
        dummy.set(blows, rhythm);
        PacketDistributor.sendToServer(new DummySettingsPayload(dummy.getBlockPos(), blows, rhythm));
    }

    @Override
    public void tick() {
        super.tick();
        if (dummy.isRemoved() || !minecraft.player.isAlive()) {
            onClose();
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (super.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        if (minecraft.options.keyInventory.isActiveAndMatches(InputConstants.getKey(keyCode, scanCode))) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
