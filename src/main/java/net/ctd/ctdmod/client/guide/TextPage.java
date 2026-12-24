package net.ctd.ctdmod.client.guide;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** A page of plain text. */
record TextPage(ResourceLocation id, Component title, List<Section> sections) implements GuidePage {
    record Section(Component heading, List<Component> lines) {
    }

    @Override
    public void write(GuideWriter writer) {
        for (Section section : sections) {
            writer.heading(section.heading());
            section.lines().forEach(writer::line);
        }
    }
}
