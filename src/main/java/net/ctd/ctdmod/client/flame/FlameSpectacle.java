package net.ctd.ctdmod.client.flame;

import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.alchemy.AlchemyFlame;
import net.ctd.ctdmod.alchemy.flame.FlameAttack;
import net.ctd.ctdmod.alchemy.flame.FlameField;
import net.ctd.ctdmod.client.fx.FxBrush;
import net.ctd.ctdmod.client.fx.WorldEffect;
import net.ctd.ctdmod.client.fx.WorldEffects;
import net.ctd.ctdmod.client.vfx.Aura.Effect;
import net.ctd.ctdmod.items.ItemGrade;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

/**
 * What an attack does to the world around it: it shakes, flashes, darkens the sky and lights the ground. The higher the
 * rank of the flame and the bigger the attack, the stronger.
 */
@EventBusSubscriber(modid = CTDMod.MODID, value = Dist.CLIENT)
final class FlameSpectacle implements WorldEffect {
    /**
     * What a rank allows.
     *
     * @param might  how much it shakes and flashes, 0 to 1
     * @param sparks lights thrown up all over the place
     * @param reach  how far it is felt, compared to the radius of the attack
     */
    private record Grandeur(float might, int sparks, float reach) {
    }

    private static final Grandeur NONE = new Grandeur(0.10f, 0, 2);
    private static final Map<ItemGrade, Grandeur> RANKS = new EnumMap<>(Map.of(
            ItemGrade.MORTAL, new Grandeur(0.18f, 2, 2.5f),
            ItemGrade.EARTHLY, new Grandeur(0.40f, 6, 3),
            ItemGrade.HEAVENLY, new Grandeur(0.75f, 12, 4),
            ItemGrade.DIVINE, new Grandeur(1.10f, 22, 5)));
    /** The violence above which the whole view is lit. */
    private static final float BLINDING = 0.6f;
    private static final float FLASH = 0.55f;

    private final FlameField field;

    private FlameSpectacle(FlameField field) {
        this.field = field;
    }

    @SubscribeEvent
    static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof FlameField field) {
            WorldEffects.add(new FlameSpectacle(field));
        }
    }

    private Optional<FlameField.Attack> attack() {
        return field.attack(FlameField.Attack.class);
    }

    private Grandeur rank() {
        return field.flame().flatMap(flame -> flame.value().carried()).flatMap(AlchemyFlame.Carried::grade).map(RANKS::get).orElse(NONE);
    }

    private float violence(float partialTick) {
        return attack().map(attack -> attack.violence(field.tickCount + partialTick)).orElse(0f) * rank().might * field.size();
    }

    @Override
    public void tick() {
    }

    @Override
    public boolean isOver() {
        return field.isRemoved();
    }

    @Override
    public void render(FxBrush brush, float partialTick) {
        attack().ifPresent(attack -> field.flame().ifPresent(flame -> {
            float age = field.tickCount + partialTick;
            float radius = attack.radius() * field.size();
            float shown = Mth.clamp(Math.min(age / 10, (attack.duration() - age) / 10), 0, 1);
            int seed = field.getId() & 0x3F;
            for (int i = 0; i < rank().sparks; i++) {
                float life = Mth.frac(age * 0.018f + i * 0.618f);
                double angle = i * 2.4 + seed;
                double far = radius * Math.sqrt((i + 0.5) / rank().sparks);
                Vec3 at = field.position().add(Math.cos(angle) * far, 0.6 + 2.5 * life, Math.sin(angle) * far);
                brush.facing(i % 3 == 0 ? Effect.EMBERS : Effect.SPARKS, at, 1.5f, i % 2 == 0 ? flame.value().color() : FlamePainter.accent(flame.value()),
                        0.7f * shown * Mth.sin(life * Mth.PI), seed + i);
            }
        }));
    }

    @Override
    public Vec3 center() {
        return field.position();
    }

    @Override
    public double reach() {
        return Math.max(16, attack().map(FlameAttack::radius).orElse(0f) * field.size() * rank().reach);
    }

    @Override
    public float shake(float partialTick) {
        return Math.min(1.5f, violence(partialTick));
    }

    @Override
    public float flash(float partialTick) {
        return Math.min(FLASH, Math.max(0, violence(partialTick) - BLINDING));
    }

    @Override
    public float gloom(float partialTick) {
        return Math.min(1, attack().map(attack -> attack.gloom(field.tickCount + partialTick)).orElse(0f) * Math.min(1, rank().might * 1.4f) * 1.3f);
    }
}
