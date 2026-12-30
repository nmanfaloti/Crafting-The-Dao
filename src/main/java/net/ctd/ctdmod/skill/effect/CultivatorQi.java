package net.ctd.ctdmod.skill.effect;

import java.util.Map;
import java.util.WeakHashMap;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.data.CultivationSettings;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

/**
 * The Qi of the creatures that cultivate, for whoever drinks it. It fills again by itself as the reserve of a player does. Only what is
 * missing is known, and only while the creature is loaded: the others cost nothing.
 */
public final class CultivatorQi {
    static final TagKey<EntityType<?>> HOLDS_QI = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "holds_qi"));

    private static final Map<LivingEntity, Missing> MISSING = new WeakHashMap<>();

    /** @param since the game time at which it was last drunk */
    public record Missing(float qi, long since) {
        public float at(long now, float whole) {
            long filling = now - since - CultivationSettings.RESERVE_PAUSE_TICKS;
            return Math.max(0, qi - Math.max(0, filling) * whole / CultivationSettings.RESERVE_TICKS_REPOS);
        }
    }

    private CultivatorQi() {
    }

    static boolean isIn(LivingEntity body) {
        return body.getType().is(HOLDS_QI);
    }

    /** Takes as much of it as there is, up to this. @param reserves how much each rank holds */
    public static float take(LivingEntity body, float wanted, Map<DuelSkill, Float> reserves) {
        float whole = reserves.getOrDefault(body instanceof WanderingCultivator cultivator ? cultivator.skill() : DuelSkill.DISCIPLE, 0f);
        long now = body.level().getGameTime();
        Missing before = MISSING.get(body);
        float missing = before == null ? 0 : before.at(now, whole);
        float taken = Math.min(wanted, whole - missing);
        if (taken <= 0) {
            return 0;
        }
        MISSING.put(body, new Missing(missing + taken, now));
        return taken;
    }
}
