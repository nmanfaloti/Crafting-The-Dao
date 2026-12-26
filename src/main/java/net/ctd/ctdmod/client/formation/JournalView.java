package net.ctd.ctdmod.client.formation;

import java.util.List;

import net.ctd.ctdmod.client.ui.UiContainer;
import net.ctd.ctdmod.client.ui.UiElement;
import net.ctd.ctdmod.client.ui.UiTheme;
import net.ctd.ctdmod.client.ui.widget.UiLabel;
import net.ctd.ctdmod.formation.journal.FormationEvent;
import net.minecraft.SharedConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

/** The events of the journal of a formation, one under the other. */
public final class JournalView {
    private static final int LINE_GAP = 3;
    private static final int MINUTES_PER_HOUR = 60;
    private static final int HOURS_PER_DAY = 24;

    private JournalView() {
    }

    public static UiElement of(List<FormationEvent> events, int width) {
        UiContainer list = UiContainer.column(LINE_GAP);
        if (events.isEmpty()) {
            list.add(UiLabel.of(FormationScreen.text("journal.empty")).color(UiTheme.TEXT_HINT).wrap(width));
        }
        events.forEach(event -> list.add(UiContainer.column(1, UiLabel.of(event.describe()).wrap(width),
                UiLabel.of(() -> age(event)).color(UiTheme.TEXT_HINT))));
        return list;
    }

    /** How long ago it happened, in the largest unit that fits. */
    private static Component age(FormationEvent event) {
        long minutes = (Minecraft.getInstance().level.getGameTime() - event.time())
                / SharedConstants.TICKS_PER_MINUTE;
        if (minutes < 1) {
            return FormationScreen.text("ago.now");
        }
        if (minutes < MINUTES_PER_HOUR) {
            return FormationScreen.text("ago.minutes", minutes);
        }
        long hours = minutes / MINUTES_PER_HOUR;
        return hours < HOURS_PER_DAY ? FormationScreen.text("ago.hours", hours)
                : FormationScreen.text("ago.days", hours / HOURS_PER_DAY);
    }
}
