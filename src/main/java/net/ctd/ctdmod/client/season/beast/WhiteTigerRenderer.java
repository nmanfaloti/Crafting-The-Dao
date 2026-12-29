package net.ctd.ctdmod.client.season.beast;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.WeakHashMap;
import net.ctd.ctdmod.season.beast.DivineBeast;
import net.ctd.ctdmod.season.beast.TigerSettings;
import net.ctd.ctdmod.season.beast.WhiteTiger;
import net.ctd.ctdmod.season.beast.WhiteTiger.Act;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The White Tiger: white in peace, and dark while it fights and nothing can wound it. Its stride comes from how far it goes, the rest from what it does. */
public class WhiteTigerRenderer extends EntityRenderer<WhiteTiger> {
    private static final int OWN_LIGHT = 8;
    /** Blocks it goes in one stride when it walks, then when it runs. */
    private static final float WALK = 5;
    private static final float RUN = 11;
    /** How long its dark coat takes to cover it, and to go out. */
    private static final float DARKENS = 22;
    private static final float PALES = 9;

    /** What is kept from one image to the next. */
    private static final class Manner {
        private float seen = Float.NaN;
        private Act act = Act.NONE;
        private float since;
        private float stride;
        private float runs;
        private float climbs;
        private float crouch;
        private float bows;
        private float leaps;
        private float lies;
        private float roars;
        private float ghost;
        private Vec3[] eyes = {};
    }

    private static final Map<WhiteTiger, Manner> MANNERS = new WeakHashMap<>();

    public WhiteTigerRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 3.1f;
    }

    /** Where its eyes were last drawn; nothing if they were not. */
    static Vec3[] eyes(WhiteTiger tiger) {
        Manner manner = MANNERS.get(tiger);
        return manner == null ? new Vec3[0] : manner.eyes;
    }

    private static Manner manner(WhiteTiger tiger, float now) {
        Manner manner = MANNERS.computeIfAbsent(tiger, first -> new Manner());
        float passed = Float.isNaN(manner.seen) ? 0 : Mth.clamp(now - manner.seen, 0, 4);
        manner.seen = now;
        if (tiger.act() != manner.act) {
            manner.act = tiger.act();
            manner.since = 0;
        }
        manner.since += passed;
        Vec3 moved = tiger.position().subtract(tiger.xo, tiger.yo, tiger.zo);
        float far = (float) moved.horizontalDistance();
        boolean isBowing = far < 0.12f && tiger.mode() != DivineBeast.Mode.FIGHTS && tiger.mode() != DivineBeast.Mode.LEAVES;
        float quick = 1 - (float) Math.pow(0.78, passed);
        float slow = 1 - (float) Math.pow(0.88, passed);
        manner.runs += (Math.min(1, far / 0.85f) - manner.runs) * slow;
        manner.stride += passed * far / Mth.lerp(manner.runs, WALK, RUN) * Mth.TWO_PI;
        float slope = far < 0.05f ? 0 : (float) -(Mth.atan2(moved.y, far) * Mth.RAD_TO_DEG);
        manner.climbs += (Mth.clamp(slope, -50, 50) * (manner.act == Act.LEAPS ? 0.8f : 0.7f) - manner.climbs) * slow;
        manner.crouch += ((manner.act == Act.CROUCHES ? 0.95f : 0) - manner.crouch) * slow;
        manner.bows += ((isBowing ? 1 : 0) - manner.bows) * slow;
        manner.leaps += ((manner.act == Act.LEAPS ? 1 : 0) - manner.leaps) * quick;
        manner.lies += ((manner.act == Act.LIES ? 1 : 0) - manner.lies) * quick;
        manner.roars += ((tiger.isRoaring() ? 1 : 0) - manner.roars) * quick;
        boolean isGhost = tiger.mode() == DivineBeast.Mode.FIGHTS && tiger.isArmoured();
        manner.ghost = Mth.clamp(manner.ghost + (isGhost ? passed / DARKENS : -passed / PALES), 0, 1);
        return manner;
    }

    /** Its paw goes up, stays, then falls at once. */
    private static float raised(Manner manner) {
        if (manner.act != Act.STRIKES) {
            return 0;
        }
        float t = manner.since;
        return t < 6 ? Mth.sin(t / 6 * Mth.HALF_PI) : t < 8 ? 1 : t < 11 ? 1 - 2 * (t - 8) / 3 : Math.min(0, -1 + (t - 11) / 10);
    }

    @Override
    public void render(WhiteTiger tiger, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float now = tiger.tickCount + partialTick;
        Manner manner = manner(tiger, now);
        int lit = LightTexture.pack(Math.max(OWN_LIGHT, LightTexture.block(light)), LightTexture.sky(light));
        Vector3f[] eyes = new TigerPainter(pose, buffers, lit, LivingEntityRenderer.getOverlayCoords(tiger, 0)).tiger(new TigerPainter.Stance(tiger.getViewYRot(partialTick),
                tiger.getViewXRot(partialTick), manner.climbs, manner.stride, 16 / TigerSettings.SCALE * Mth.lerp(manner.runs, WALK, RUN), manner.runs, manner.crouch, manner.bows, manner.leaps, manner.lies, raised(manner), manner.roars, manner.ghost), now);
        Vec3 eye = entityRenderDispatcher.camera.getPosition();
        manner.eyes = new Vec3[] {new Vec3(eyes[0]).add(eye), new Vec3(eyes[1]).add(eye)};
        super.render(tiger, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(WhiteTiger tiger) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
