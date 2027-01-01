package net.ctd.ctdmod.client.combat.foe;

import java.util.Optional;

import net.ctd.ctdmod.client.combat.FighterRenderer;
import net.ctd.ctdmod.client.combat.LockOn;
import net.ctd.ctdmod.client.sect.RaiderLayer;
import net.ctd.ctdmod.client.sect.SectMemberLayer;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.sect.Sect;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** A cultivator in the outfit of their sect, or of their path and skill; their name tells both when one comes near. */
public final class CultivatorRenderer extends FighterRenderer<WanderingCultivator> {
    /** From how near their name is read, in blocks. */
    private static final double NAMED = 16;

    public CultivatorRenderer(EntityRendererProvider.Context context) {
        super(context, CultivatorRenderer::outfit);
        addLayer(new WideHatLayer(this));
        addLayer(new SectMemberLayer(this));
        addLayer(new RaiderLayer(this));
    }

    private static ResourceLocation outfit(WanderingCultivator one) {
        Optional<ResourceLocation> sect = one.member().flatMap(place -> place.rules(one.registryAccess())).map(Sect.Member::outfit).map(SectMemberLayer::skin);
        return sect.or(() -> RaiderLayer.skin(one)).orElseGet(() -> one.pathId().withPath(path -> "textures/entity/combat/cultivator/" + path + "_" + one.skill().getSerializedName() + ".png"));
    }

    @Override
    protected boolean shouldShowName(WanderingCultivator one) {
        Minecraft minecraft = Minecraft.getInstance();
        // the bar of the one that is locked already tells it
        return Minecraft.renderNames() && one != LockOn.target() && !one.isInvisibleTo(minecraft.player) && entityRenderDispatcher.distanceToSqr(one) < NAMED * NAMED
                && minecraft.player.hasLineOfSight(one);
    }
}
