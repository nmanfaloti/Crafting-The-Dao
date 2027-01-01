package net.ctd.ctdmod.client.boss;

import java.util.Map;
import java.util.function.Consumer;

import org.joml.Vector3f;

import com.mojang.blaze3d.systems.RenderSystem;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;

/**
 * What is seen on the way to a world. A new one only has to be added to {@link #ALL}.
 *
 * @param shader which draws it, among those of the mod
 * @param tones  sets what is its own in that shader
 * @param solid  what stands before it
 * @param comes  heard as it closes
 * @param goes   heard as it opens on the other world
 */
record VeilLook(String shader, Consumer<ShaderInstance> tones, Solid solid, Cry comes, Cry goes) {
    /** A model that stands before the drawing. */
    @FunctionalInterface
    interface Solid {
        Solid NONE = (wide, cover, leaving) -> {
        };

        /** @param wide the width of the screen over its height @param cover 0 to 1, when nothing else is seen */
        void paint(float wide, float cover, boolean leaving);
    }

    /** A sound, and how high it is. */
    record Cry(SoundEvent sound, float volume, float pitch) {
        private static final Cry NONE = new Cry(SoundEvents.EMPTY, 0, 1);
        static final Cry WIND = new Cry(SoundEvents.ELYTRA_FLYING, 0.25f, 1.4f);
    }

    private static final String FLYING = "petal_veil";

    /**
     * Things that fly before the eyes.
     *
     * @param leaf 0 the petals of a plum tree, 1 long leaves, 2 blots of ink, 3 nothing that flies: black fire closes on a last crown of light
     * @param low  colours of what is behind them all, at the bottom and at the top
     * @param deep and those of each of them
     */
    private static VeilLook flying(float leaf, Vector3f low, Vector3f high, Vector3f deep, Vector3f bright, SoundEvent sound) {
        return new VeilLook(FLYING, shader -> {
            shader.safeGetUniform("Leaf").set(leaf);
            shader.safeGetUniform("Low").set(low);
            shader.safeGetUniform("High").set(high);
            shader.safeGetUniform("Deep").set(deep);
            shader.safeGetUniform("Bright").set(bright);
        }, Solid.NONE, new Cry(sound, 1, 0.5f), Cry.NONE);
    }

    /** A drawing of its own, that bends, tears or hides the image of the game. */
    private static VeilLook drawn(String shader, Solid solid, Cry comes, Cry goes) {
        return new VeilLook(shader, own -> {
        }, solid, comes, goes);
    }

    private static final VeilLook PETALS = flying(0, new Vector3f(0.98f, 0.72f, 0.80f), new Vector3f(1, 0.90f, 0.93f), new Vector3f(0.95f, 0.42f, 0.60f), new Vector3f(1, 0.86f, 0.91f), SoundEvents.CHERRY_LEAVES_BREAK);
    /** Three claws tear the screen. */
    private static final VeilLook CLAWS = drawn("veil_claws", Solid.NONE, new Cry(SoundEvents.RAVAGER_ROAR, 0.7f, 1.2f), new Cry(SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.6f));
    private static final ResourceLocation SIGNS = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "textures/vfx/sutra.png");
    /** Bands of golden sutras close around them, then go as dust. */
    private static final VeilLook SUTRAS = new VeilLook("veil_sutra", shader -> RenderSystem.setShaderTexture(1, SIGNS), Solid.NONE, new Cry(SoundEvents.ENCHANTMENT_TABLE_USE, 1, 0.5f), new Cry(SoundEvents.AMETHYST_BLOCK_RESONATE, 1, 0.8f));
    private static final VeilLook INK = flying(2, new Vector3f(0.86f, 0.87f, 0.89f), new Vector3f(0.96f, 0.96f, 0.97f), new Vector3f(0.01f, 0.012f, 0.02f), new Vector3f(0.10f, 0.11f, 0.13f), SoundEvents.PLAYER_SPLASH_HIGH_SPEED);
    /** The banner of a house of war sweeps the screen. */
    private static final VeilLook BANNER = drawn("veil_banner", Solid.NONE, new Cry(SoundEvents.RAID_HORN.value(), 0.5f, 1), new Cry(SoundEvents.ENDER_DRAGON_FLAP, 0.7f, 1.2f));
    /** A mist of poison, and the eyes go wrong. */
    private static final VeilLook VENOM = drawn("veil_venom", Solid.NONE, new Cry(SoundEvents.CHORUS_FLOWER_GROW, 1, 0.5f), new Cry(SoundEvents.FIRE_EXTINGUISH, 0.5f, 0.6f));
    /** A huge talisman sticks to the screen, then burns. */
    private static final VeilLook TALISMAN = drawn("veil_talisman", Solid.NONE, new Cry(SoundEvents.BOOK_PAGE_TURN, 1, 0.5f), new Cry(SoundEvents.FIRECHARGE_USE, 0.8f, 0.8f));
    /** An azure dragon comes out of a storm, and flies off before them. */
    private static final VeilLook DRAGON = drawn("veil_dragon", DragonVeil::paint, new Cry(SoundEvents.ENDER_DRAGON_GROWL, 0.6f, 1.3f), new Cry(SoundEvents.ENDER_DRAGON_FLAP, 1, 0.7f));
    /** A single stroke of a blade parts the screen on a night of full moon. */
    private static final VeilLook CUT = drawn("veil_cut", Solid.NONE, new Cry(SoundEvents.WARDEN_HEARTBEAT, 1, 0.8f), new Cry(SoundEvents.PLAYER_ATTACK_SWEEP, 1, 1.6f));
    /** Black fire closes on them, then only the crown of a black sun is left. */
    private static final VeilLook ECLIPSE = flying(3, new Vector3f(0.02f, 0.006f, 0.012f), new Vector3f(0.02f, 0.006f, 0.012f), new Vector3f(1, 0.10f, 0.14f), new Vector3f(1, 0.72f, 0.52f), SoundEvents.BEACON_DEACTIVATE);
    static final Map<ResourceKey<Level>, VeilLook> ALL = Map.of(PlumSky.WORLD, PETALS, BambooSky.WORLD, CLAWS, TempleSky.WORLD, SUTRAS, InkSky.WORLD, INK, SunsetSky.WORLD, BANNER, GardenSky.WORLD, VENOM, StarSky.WORLD, TALISMAN, AzureSky.WORLD, DRAGON, MoonSky.WORLD, CUT, EclipseSky.WORLD, ECLIPSE);

    static VeilLook of(ResourceKey<Level> world) {
        return ALL.getOrDefault(world, PETALS);
    }
}
