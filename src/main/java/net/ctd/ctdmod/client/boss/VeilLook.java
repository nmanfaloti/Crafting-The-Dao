package net.ctd.ctdmod.client.boss;

import java.util.Map;

import org.joml.Vector3f;

import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;

/**
 * What flies before the eyes on the way to a world. A new one only has to be added to {@link #ALL}.
 *
 * @param leaf 0 the petals of a plum tree, 1 long leaves, 2 blots of ink, 3 nothing that flies: black fire closes on a last crown of light
 * @param low  colours of what is behind them all, at the bottom and at the top
 * @param deep and those of each of them
 */
record VeilLook(float leaf, Vector3f low, Vector3f high, Vector3f deep, Vector3f bright, SoundEvent sound) {
    private static final VeilLook PETALS = new VeilLook(0, new Vector3f(0.98f, 0.72f, 0.80f), new Vector3f(1, 0.90f, 0.93f), new Vector3f(0.95f, 0.42f, 0.60f), new Vector3f(1, 0.86f, 0.91f), SoundEvents.CHERRY_LEAVES_BREAK);
    private static final VeilLook LEAVES = new VeilLook(1, new Vector3f(0.02f, 0.05f, 0.06f), new Vector3f(0.06f, 0.13f, 0.16f), new Vector3f(0.07f, 0.20f, 0.12f), new Vector3f(0.40f, 0.58f, 0.32f), SoundEvents.BAMBOO_BREAK);
    private static final VeilLook GOLD = new VeilLook(0, new Vector3f(0.62f, 0.16f, 0.04f), new Vector3f(1, 0.78f, 0.34f), new Vector3f(0.95f, 0.55f, 0.10f), new Vector3f(1, 0.93f, 0.66f), SoundEvents.BELL_RESONATE);
    private static final VeilLook INK = new VeilLook(2, new Vector3f(0.86f, 0.87f, 0.89f), new Vector3f(0.96f, 0.96f, 0.97f), new Vector3f(0.01f, 0.012f, 0.02f), new Vector3f(0.10f, 0.11f, 0.13f), SoundEvents.PLAYER_SPLASH_HIGH_SPEED);
    private static final VeilLook SUNSET = new VeilLook(1, new Vector3f(0.20f, 0.02f, 0.03f), new Vector3f(0.98f, 0.42f, 0.14f), new Vector3f(0.55f, 0.04f, 0.04f), new Vector3f(1, 0.55f, 0.28f), SoundEvents.TRIDENT_RIPTIDE_1.value());
    private static final VeilLook VENOM = new VeilLook(0, new Vector3f(0.03f, 0.02f, 0.07f), new Vector3f(0.10f, 0.05f, 0.18f), new Vector3f(0.24f, 0.08f, 0.38f), new Vector3f(0.30f, 0.86f, 0.50f), SoundEvents.CHORUS_FLOWER_GROW);
    /** Slips of paper, written in cinnabar, in the night. */
    private static final VeilLook TALISMANS = new VeilLook(1, new Vector3f(0.02f, 0.03f, 0.12f), new Vector3f(0.10f, 0.12f, 0.36f), new Vector3f(0.70f, 0.10f, 0.08f), new Vector3f(1, 0.82f, 0.42f), SoundEvents.BOOK_PAGE_TURN);
    private static final VeilLook CLOUDS = new VeilLook(0, new Vector3f(0.30f, 0.56f, 0.94f), new Vector3f(0.86f, 0.94f, 1), new Vector3f(0.42f, 0.66f, 1), new Vector3f(1, 1, 1), SoundEvents.TRIDENT_RIPTIDE_2.value());
    /** Drops of a sea that closes over them. */
    private static final VeilLook TIDE = new VeilLook(0, new Vector3f(0.02f, 0.05f, 0.16f), new Vector3f(0.10f, 0.24f, 0.60f), new Vector3f(0.36f, 0.56f, 1), new Vector3f(0.90f, 0.95f, 1), SoundEvents.PLAYER_SPLASH_HIGH_SPEED);
    /** Black fire closes on them, then only the crown of a black sun is left. */
    private static final VeilLook ECLIPSE = new VeilLook(3, new Vector3f(0.02f, 0.006f, 0.012f), new Vector3f(0.02f, 0.006f, 0.012f), new Vector3f(1, 0.10f, 0.14f), new Vector3f(1, 0.72f, 0.52f), SoundEvents.BEACON_DEACTIVATE);
    static final Map<ResourceKey<Level>, VeilLook> ALL = Map.of(PlumSky.WORLD, PETALS, BambooSky.WORLD, LEAVES, TempleSky.WORLD, GOLD, InkSky.WORLD, INK, SunsetSky.WORLD, SUNSET, GardenSky.WORLD, VENOM, StarSky.WORLD, TALISMANS, AzureSky.WORLD, CLOUDS, MoonSky.WORLD, TIDE, EclipseSky.WORLD, ECLIPSE);

    static VeilLook of(ResourceKey<Level> world) {
        return ALL.getOrDefault(world, PETALS);
    }
}
