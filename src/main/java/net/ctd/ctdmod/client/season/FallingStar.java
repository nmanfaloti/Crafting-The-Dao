package net.ctd.ctdmod.client.season;

import java.util.List;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.core.definition.CTDSeasons;
import net.ctd.ctdmod.season.FallingStarPayload;
import net.ctd.ctdmod.season.SeasonSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A star that comes down, bursts on the ground, and shines there until someone picks up what is left of it. */
public final class FallingStar implements WorldEffect {
    private static final int BLUE = 0x7FB0FF;
    private static final int PALE = 0xDCEBFF;
    private static final int VIOLET = 0xB08CFF;
    private static final int FALLS = SeasonSettings.STAR_FALLS;
    private static final int BURST = 22;
    /** Ticks left to the shard to appear, for a server that is late, and those its light takes to go. */
    private static final int WAITED = 100;
    private static final int GOES = 20;
    private static final double SHARD = 4;
    private static final double SEEN = 220;

    private final ClientLevel level;
    private final Vec3 from;
    private final Vec3 to;
    private final int seed;
    private Vec3 rests;
    private int age;
    /** Whether the shard has come. */
    private boolean isThere;
    /** Since when nothing is left to pick up. */
    private int gone;

    private FallingStar(FallingStarPayload told, ClientLevel level) {
        this.level = level;
        from = told.from();
        to = told.to();
        rests = to;
        seed = Math.floorMod(to.hashCode(), 200);
    }

    public static void play(FallingStarPayload told) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            WorldEffects.add(new FallingStar(told, level));
            WorldEffects.sound(told.to(), SoundEvents.FIREWORK_ROCKET_LAUNCH, 5, 0.6f);
        }
    }

    @Override
    public void tick() {
        age++;
        if (age == FALLS) {
            WorldEffects.sound(to, SoundEvents.AMETHYST_CLUSTER_BREAK, 5, 0.6f);
            WorldEffects.sound(to, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST_FAR, 4, 0.8f);
        }
        if (age > FALLS) {
            List<ItemEntity> left = level.getEntitiesOfClass(ItemEntity.class, AABB.ofSize(rests, SHARD, 2 * SHARD, SHARD), item -> item.getItem().is(CTDSeasons.STAR_SHARD.get()));
            if (!left.isEmpty()) {
                isThere = true;
                rests = left.getFirst().position();
            } else if (isThere || age > FALLS + WAITED) {
                gone++;
            }
        }
    }

    @Override
    public boolean isOver() {
        return gone > GOES || Minecraft.getInstance().level != level;
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        float now = age + partialTick;
        if (now < FALLS) {
            falls(brush, now / FALLS);
        } else {
            burst(brush, (now - FALLS) / BURST);
            shines(brush, now, Math.min(1, (now - FALLS) / BURST) * (gone == 0 ? 1 : Mth.clamp(1 - (gone + partialTick) / GOES, 0, 1)));
        }
    }

    private void falls(FxBrush brush, float part) {
        Vec3 head = from.lerp(to, part);
        float comes = Math.min(1, part * 4);
        trail(brush, head, part, 0.55f, 1.7f, BLUE, comes);
        trail(brush, head, part, 0.35f, 0.7f, PALE, comes);
        brush.facing(Effect.GLOW, head, 5, BLUE, 0.8f * comes, seed);
        brush.facing(Effect.RAYS, head, 4, PALE, 0.7f * comes, seed + 1);
        brush.facing(Effect.GLOW, head, 1.4f, 0xFFFFFF, comes, seed + 2);
        brush.facing(Effect.SPARKS, from.lerp(to, Math.max(0, part - 0.06)), 4, VIOLET, comes, seed + 3);
    }

    private void trail(FxBrush brush, Vec3 head, float part, float length, float width, int rgb, float strength) {
        Vec3 tail = from.lerp(to, Math.max(0, part - length));
        brush.ribbon(Effect.RIBBON, List.of(tail, tail.lerp(head, 0.35), tail.lerp(head, 0.7), head), along -> width * (0.05f + 0.95f * along), rgb, along -> strength * along * along, seed);
    }

    private void burst(FxBrush brush, float part) {
        if (part >= 1) {
            return;
        }
        float left = (1 - part) * (1 - part);
        float open = 1 - left;
        Vec3 ground = to.add(0, 0.1, 0);
        brush.flat(Effect.WAVE, ground, 1 + 9 * open, PALE, left, seed);
        brush.flat(Effect.WAVE, ground, 1 + 5 * open, BLUE, left, seed + 1);
        brush.facing(Effect.RAYS, to.add(0, 1, 0), 3 + 5 * open, PALE, left, seed + 2);
        brush.facing(Effect.GLOW, to.add(0, 1, 0), 6, BLUE, left, seed + 3);
        brush.facing(Effect.SPARKS, to.add(0, 1.5, 0), 2 + 4 * open, PALE, 1 - part, seed + 4);
    }

    /** Seen from afar: it shows where to go. */
    private void shines(FxBrush brush, float now, float strength) {
        float beats = 0.8f + 0.2f * Mth.sin(now * 0.12f);
        brush.beam(rests, 26, 0.5f, BLUE, 0.55f * strength * beats, seed);
        brush.beam(rests, 18, 0.16f, PALE, 0.6f * strength, seed + 1);
        brush.flat(Effect.SWIRL, rests.add(0, 0.08, 0), 1.5f, VIOLET, 0.8f * strength, seed);
        brush.facing(Effect.GLOW, rests.add(0, 0.4, 0), 1.3f, BLUE, 0.6f * strength * beats, seed + 2);
        brush.facing(Effect.SPARKS, rests.add(0, 1, 0), 1.4f, PALE, strength, seed + 3);
    }

    @Override
    public Vec3 center() {
        return to;
    }

    @Override
    public double reach() {
        return SEEN;
    }

    @Override
    public float flash(float partialTick) {
        float since = age + partialTick - FALLS;
        return since < 0 ? 0 : 0.10f * Mth.clamp(1 - since / 5, 0, 1);
    }

    @Override
    public float shake(float partialTick) {
        float since = age + partialTick - FALLS;
        return since < 0 ? 0 : 0.25f * Mth.clamp(1 - since / 10, 0, 1);
    }
}
