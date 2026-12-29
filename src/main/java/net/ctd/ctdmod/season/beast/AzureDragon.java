package net.ctd.ctdmod.season.beast;

import java.util.List;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/** The Azure Dragon, the beast of spring: a head that flies, and a long body that goes where it went. Flowers grow under it. */
public class AzureDragon extends DivineBeast {
    private static final Block[] FLOWERS = {Blocks.PINK_TULIP, Blocks.AZURE_BLUET, Blocks.CORNFLOWER, Blocks.LILY_OF_THE_VALLEY, Blocks.OXEYE_DAISY, Blocks.ALLIUM};
    private static final int GREEN = 0x5FE8A0;
    private static final int PARTS = 8;
    /** Links from one of its parts to the next, and how high over the ground its body stays. */
    private static final int EVERY = 4;
    private static final double OVER = 1.7;

    private final BeastPart[] parts = new BeastPart[PARTS];
    private final Spine spine = new Spine(DragonSettings.NECK, DragonSettings.RING, DragonSettings.RINGS + 2, OVER, this::ground);

    public AzureDragon(EntityType<? extends AzureDragon> type, Level level) {
        super(type, level);
        for (int i = 0; i < PARTS; i++) {
            parts[i] = new BeastPart(this, 2.6f, 2.4f);
        }
        setId(ENTITY_COUNTER.getAndAdd(PARTS + 1) + 1);                  // its parts have the numbers that follow, on both sides
    }

    @Override
    public DivineKind kind() {
        return DivineKind.AZURE_DRAGON;
    }

    @Override
    protected BeastFight newFight() {
        return new DragonFight(this);
    }

    @Override
    protected void bless(ServerPlayer giver) {
        giver.addEffect(new MobEffectInstance(CTDMobEffects.AZURE_BLESSING, BeastSettings.BLESSING_TICKS, 0, false, false, true));
    }

    // ITS BODY

    /** Where the links of its body are. */
    public List<Vec3> body(float partialTick) {
        if (spine.links(1).isEmpty()) {                                       // drawn before its first tick
            spine.follow(head(), getViewVector(1));
        }
        return spine.links(partialTick);
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; parts != null && i < PARTS; i++) {
            if (parts[i] != null) {
                parts[i].setId(id + i + 1);
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    @Override
    public void tick() {
        super.tick();
        spine.follow(head(), getViewVector(1));
        List<Vec3> links = spine.links(1);
        for (int i = 0; i < PARTS; i++) {
            parts[i].place(links.get(1 + i * EVERY));
        }
    }

    @Override
    public void passes() {
        sow(FLOWERS, GREEN);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate((DragonSettings.RINGS + 6) * DragonSettings.RING);
    }

    @Override
    protected SoundEvent cry() {
        return SoundEvents.ENDER_DRAGON_GROWL;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.ENDER_DRAGON_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.ENDER_DRAGON_HURT;
    }
}
