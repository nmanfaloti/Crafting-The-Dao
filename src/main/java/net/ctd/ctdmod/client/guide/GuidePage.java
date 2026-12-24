package net.ctd.ctdmod.client.guide;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** One page of the guide. To add one: write a class implementing it, and list it in {@link GuideContents}. */
public interface GuidePage {
    /** What the links and the bookmark call it. */
    ResourceLocation id();

    Component title();

    /** Writes what comes under the title. Called each time the page is opened. */
    void write(GuideWriter writer);
}
