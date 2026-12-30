package net.ctd.ctdmod.client.guide;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** The page where the guide opens the first time: how many formations are discovered, then another page. */
record WelcomePage(DiscoveryPage discovery, GuidePage page) implements GuidePage {
    @Override
    public ResourceLocation id() {
        return page.id();
    }

    @Override
    public Component title() {
        return page.title();
    }

    @Override
    public void write(GuideWriter writer) {
        writer.paragraph(discovery.count());
        writer.link(GuideWriter.text("discovery.link"), discovery.id());
        page.write(writer);
    }
}
