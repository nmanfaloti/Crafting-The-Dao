package net.ctd.ctdmod.client.season.beast;

import java.util.List;
import java.util.stream.IntStream;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.season.beast.AzureDragon;
import net.ctd.ctdmod.season.beast.SpringBud;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/** What is always around the dragon and its lotuses: clouds that follow it, petals that fall from it, and the life it takes from them. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class DragonBreathing implements WorldEffect {
    private static final int MINT = 0x8FF0C8;
    private static final int GREEN = 0x4FDC9C;
    private static final int PINK = 0xFFB4D0;
    private static final int CLOUD_EVERY = 5;
    private static final int BENDS = 12;

    private final Entity body;
    private final int seed;
    private int age;

    private DragonBreathing(Entity body) {
        this.body = body;
        seed = Math.floorMod(body.getId() * 31, 200);
    }

    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && (event.getEntity() instanceof AzureDragon || event.getEntity() instanceof SpringBud)) {
            WorldEffects.add(new DragonBreathing(event.getEntity()));
        }
    }

    @Override
    public void tick() {
        age++;
        if (body instanceof AzureDragon dragon) {
            List<Vec3> links = dragon.body(1);
            for (int i = 0; i < 2; i++) {
                Vec3 at = links.get(body.level().random.nextInt(links.size()));
                body.level().addAlwaysVisibleParticle(ParticleTypes.CHERRY_LEAVES, true, at.x + body.level().random.nextGaussian(), at.y - 0.8, at.z + body.level().random.nextGaussian(), 0, -0.05, 0);
            }
        }
    }

    @Override
    public boolean isOver() {
        return body.isRemoved();
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float now = age + partialTick;
        if (body instanceof AzureDragon dragon) {
            List<Vec3> links = dragon.body(partialTick);
            for (int i = 2; i < links.size() - 2; i += CLOUD_EVERY) {
                Vec3 at = links.get(i);
                double turn = now * 0.03 + i;
                brush.facing(Effect.CUSHION, at.add(1.3 * Math.cos(turn), -0.9 + 0.3 * Math.sin(turn * 1.7), 1.3 * Math.sin(turn)), 1.5f + 0.3f * (i % 3), 0xDDF7EE, 0.55f, seed + i);
                brush.facing(Effect.GLOW, at, 2.4f, GREEN, 0.16f, seed + i + 1);
            }
            brush.facing(Effect.GLOW, dragon.head(partialTick), 2.8f, MINT, 0.18f, seed);
            brush.facing(Effect.SPARKS, links.getLast(), 2.2f, MINT, 0.9f, seed + 3);
        } else if (body instanceof SpringBud bud) {
            Vec3 heart = bud.getPosition(partialTick).add(0, 0.95, 0);
            brush.facing(Effect.GLOW, heart, 1.8f, PINK, 0.5f, seed);
            brush.flat(Effect.SWIRL, bud.getPosition(partialTick).add(0, 0.08, 0), 2.4f, GREEN, 0.8f, seed);
            if (bud.isAlive() && bud.level().getEntity(bud.dragon()) instanceof AzureDragon dragon) {
                Vec3 to = dragon.head(partialTick);
                Vec3 bent = heart.lerp(to, 0.5).add(2 * Math.cos(seed), 3 + Math.sin(now * 0.06 + seed), 2 * Math.sin(seed));
                List<Vec3> stream = IntStream.rangeClosed(0, BENDS).mapToObj(i -> heart.lerp(bent, i / (double) BENDS).lerp(bent.lerp(to, i / (double) BENDS), i / (double) BENDS)).toList();
                brush.ribbon(Effect.RIBBON, stream, along -> 0.45f, GREEN, along -> 0.85f, seed);
                brush.ribbon(Effect.RIBBON, stream, along -> 0.18f, 0xF0FFE4, along -> 0.8f, seed + 1);
            }
        }
    }

    @Override
    public Vec3 center() {
        return body.position();
    }

    @Override
    public double reach() {
        return 256;
    }
}
