package net.ctd.ctdmod.client.skill;

import java.util.HashMap;
import java.util.Map;

import org.jetbrains.annotations.Nullable;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.client.combat.anim.CombatAnimator;
import net.ctd.ctdmod.skill.effect.LightningImage;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.util.TriState;

/** What each image that someone left looks like. While there are some, nothing tells their owner from them: neither a name, nor their body in the middle of a leap. */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
public final class LikenessKeeper {
    /** Ticks after which an image that is not in the world is not awaited any more. */
    private static final int AWAITED = 20;
    /** Ticks a name stays hidden after the last image. */
    private static final int NAMELESS = 2;
    /** Ticks before a double takes the looks of its author: the smoke is thick by then. */
    static final int STANDS_UP = 3;

    private record Kept(Likeness likeness, long since) {
    }

    private static final Map<Integer, Kept> IMAGES = new HashMap<>();
    /** When each owner was last seen with an image. */
    private static final Map<Integer, Long> NAMES = new HashMap<>();
    /** Until when each body is nowhere. */
    private static final Map<Integer, Long> NOWHERE = new HashMap<>();
    /** Whether someone is being drawn aside. */
    private static boolean taking;

    private LikenessKeeper() {
    }

    private static long now() {
        return Minecraft.getInstance().level.getGameTime();
    }

    /** Keeps what a body looks like at this instant, for an image of it. */
    public static void take(LivingEntity body, int image, float partialTick) {
        IMAGES.entrySet().removeIf(entry -> entry.getValue().since + AWAITED < now() && Minecraft.getInstance().level.getEntity(entry.getKey()) == null);
        taking = true;
        try {
            IMAGES.put(image, new Kept(Likeness.of(body, partialTick), now()));
        } finally {
            taking = false;
        }
    }

    /** What an image looks like. One whose owner was not seen leaving it takes their looks of now. */
    @Nullable
    static Likeness of(LightningImage image, float partialTick) {
        Kept kept = IMAGES.get(image.getId());
        if (kept == null && image.tickCount > (image.isShadow() ? STANDS_UP : 1) && image.level().getEntity(image.owner()) instanceof LivingEntity owner) {
            if (image.isShadow()) {
                // it stands at ease, whatever gesture its author has not finished
                CombatAnimator.impose(owner, null, () -> take(owner, image.getId(), partialTick));
            } else {
                take(owner, image.getId(), partialTick);
            }
            kept = IMAGES.get(image.getId());
        }
        return kept == null ? null : kept.likeness;
    }

    /** What an image that is no more looked like. */
    @Nullable
    static Likeness last(int image) {
        Kept kept = IMAGES.get(image);
        return kept == null ? null : kept.likeness;
    }

    /** At each tick of an image. */
    public static void stands(LightningImage image) {
        NAMES.put(image.owner(), now());
    }

    public static boolean isOwn(LightningImage image) {
        return Minecraft.getInstance().player != null && Minecraft.getInstance().player.getId() == image.owner();
    }

    /** A body is not seen for this many ticks. */
    public static void hide(LivingEntity body, int ticks) {
        NOWHERE.put(body.getId(), now() + ticks);
    }

    @SubscribeEvent
    static void onBody(RenderPlayerEvent.Pre event) {
        Long until = taking || NOWHERE.isEmpty() ? null : NOWHERE.get(event.getEntity().getId());
        if (until != null && now() < until) {
            event.setCanceled(true);
        } else if (until != null) {
            NOWHERE.remove(event.getEntity().getId());
        }
    }

    @SubscribeEvent
    static void onName(RenderNameTagEvent event) {
        Long seen = NAMES.isEmpty() ? null : NAMES.get(event.getEntity().getId());
        if (taking || seen != null && now() - seen <= NAMELESS) {
            event.setCanRender(TriState.FALSE);
        } else if (seen != null) {
            NAMES.remove(event.getEntity().getId());
        }
    }

    @SubscribeEvent
    static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        IMAGES.clear();
        NAMES.clear();
        NOWHERE.clear();
    }
}
