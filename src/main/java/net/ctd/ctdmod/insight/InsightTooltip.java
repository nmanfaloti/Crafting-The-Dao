package net.ctd.ctdmod.insight;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.network.chat.Component;

/**
 * The lines an {@link InsightProvider} fills in for the block a player looks at. Providers add
 * every line; which ones are shown depends on the {@link InsightLineKind} and the viewer.
 */
public class InsightTooltip {
    public record Line(InsightLineKind kind, Component text) {
    }

    private final List<Line> lines = new ArrayList<>();

    public InsightTooltip add(InsightLineKind kind, Component text) {
        lines.add(new Line(kind, text));
        return this;
    }

    public InsightTooltip status(Component text) {
        return add(InsightLineKind.STATUS, text);
    }

    public InsightTooltip problem(Component text) {
        return add(InsightLineKind.PROBLEM, text);
    }

    public InsightTooltip nextStep(Component text) {
        return add(InsightLineKind.NEXT_STEP, text);
    }

    public InsightTooltip missing(Component text) {
        return add(InsightLineKind.MISSING, text);
    }

    public InsightTooltip detail(Component text) {
        return add(InsightLineKind.DETAIL, text);
    }

    public List<Line> lines() {
        return Collections.unmodifiableList(lines);
    }

    /** The lines a viewer sees, in the order they were added. */
    public List<Line> visibleLines(boolean hasInsight, boolean sneaking) {
        return lines.stream().filter(line -> line.kind().isVisible(hasInsight, sneaking)).toList();
    }
}
