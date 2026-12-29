package net.ctd.ctdmod.season.beast;

import javax.annotation.Nullable;
import net.ctd.ctdmod.core.definition.CTDDivineBeasts;
import net.ctd.ctdmod.core.definition.CTDItems;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.herb.HerbEffects;
import net.ctd.ctdmod.items.ItemGrade;
import net.ctd.ctdmod.network.CTDNetworking;
import net.ctd.ctdmod.network.HerbEffectPayload.Kind;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.control.LookControl;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * The divine beast of a season. It flies in circles over a place and comes down to who comes near. It takes an offering and blesses
 * who gives it, or fights who strikes it, see {@link BeastFight}. It cannot be killed: beaten, it bows. The world remembers its visit,
 * not itself: see {@link BeastVisits}.
 */
public abstract class DivineBeast extends Mob {
    /** What it is doing. */
    public enum Mode {
        ROAMS, WATCHES, FIGHTS, BLESSES, BOWS, LEAVES
    }

    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(DivineBeast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(DivineBeast.class, EntityDataSerializers.BOOLEAN);
    private static final int LOOKS = 10;
    private static final int TALLEST_TREE = 40;
    /** How fast one that walks climbs, and comes down. */
    private static final double UP = 0.7;
    private static final double DOWN = 1.3;
    /** It leaves for good after this, even if it did not get high enough. */
    private static final int GONE = 400;

    /** Where it flies, and how fast. */
    private Vec3 way = new Vec3(0, 0, 1);
    private double pace;
    private BlockPos place = BlockPos.ZERO;
    @Nullable
    private Player guest;
    @Nullable
    private BeastFight fight;
    /** Ticks since it began to part, or to leave. */
    private int parting;

    protected DivineBeast(EntityType<? extends DivineBeast> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
        setNoGravity(true);
        setPersistenceRequired();
        // It turns by itself
        lookControl = new LookControl(this) {
            @Override
            public void tick() {
            }
        };
    }

    public abstract DivineKind kind();

    protected abstract BeastFight newFight();

    /** What it gives to who brings it an offering, besides an essence. */
    protected abstract void bless(ServerPlayer giver);

    /** It flies over the land in peace: something happens under it. */
    public abstract void passes();

    /** Whether one can stand on it. */
    boolean isGround() {
        return false;
    }

    /** Whether its parts can be touched. */
    boolean isReachable() {
        return isPickable();
    }

    /** Struck on one of its parts. */
    boolean hurtAt(BeastPart part, DamageSource source, float amount) {
        return hurt(source, amount);
    }

    /** Whether it has them on its back. */
    protected boolean carries(Entity someone) {
        return false;
    }

    /** How far its body goes around it, more than the others. */
    protected double girth() {
        return 0;
    }

    /** What its speed is multiplied by. */
    protected double swiftness() {
        return 1;
    }

    /** How fast one that walks goes up or down a slope this high. */
    protected double climbs(double slope) {
        return Mth.clamp(slope, -DOWN, UP);
    }

    /** How far from who holds an offering it bows. */
    protected double bowsAt() {
        return BeastSettings.BOWS_AT;
    }

    /** Its great voice. */
    protected abstract SoundEvent cry();

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, BeastSettings.HEALTH).add(Attributes.ATTACK_DAMAGE, BeastSettings.DIVE_DAMAGE)
                .add(Attributes.FOLLOW_RANGE, BeastSettings.ARENA).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.ARMOR, 6);
    }

    @Override
    protected BodyRotationControl createBodyControl() {
        return new BodyRotationControl(this) {
            @Override
            public void clientTick() {
            }
        };
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MODE, Mode.ROAMS.ordinal());
        builder.define(OPEN, false);
    }

    /** The place it came for. */
    void settle(BlockPos place) {
        this.place = place;
    }

    public Mode mode() {
        return Mode.values()[Math.floorMod(entityData.get(MODE), Mode.values().length)];
    }

    private void mode(Mode mode) {
        entityData.set(MODE, mode.ordinal());
    }

    /** Whether its jaws are open. */
    public boolean isRoaring() {
        return entityData.get(OPEN);
    }

    void roar(boolean open) {
        entityData.set(OPEN, open);
    }

    /** The middle of its head, or of its body for one that is all of a piece. */
    public Vec3 head() {
        return position().add(0, getBbHeight() / 2, 0);
    }

    public Vec3 head(float partialTick) {
        return getPosition(partialTick).add(0, getBbHeight() / 2, 0);
    }

    // ITS FLIGHT

    /** Flies towards there, turning by no more than this in a tick. */
    void steer(Vec3 goal, double speed, float degrees) {
        Vec3 wanted = towards(goal);
        if (wanted.lengthSqr() > 0.01) {
            way = turned(way, wanted.normalize(), degrees * Mth.DEG_TO_RAD);
        }
        pace += Mth.clamp(speed * swiftness() - pace, -0.06, 0.06);
        setPos(step(position().add(way.scale(pace))));
        face(way, 30);
    }

    /** Whether it goes on the ground, and not through the air. */
    protected boolean walks() {
        return false;
    }

    private Vec3 towards(Vec3 goal) {
        return walks() ? goal.subtract(head()).multiply(1, 0, 1) : goal.subtract(head());
    }

    /** One that walks follows the ground; it comes down to it from the sky as on a slope. */
    private Vec3 step(Vec3 next) {
        return walks() ? new Vec3(next.x, getY() + climbs(ground(next.x, next.z) - getY()), next.z) : next;
    }

    /** Goes there without turning away from what it looks at. */
    void glide(Vec3 goal, double speed, Vec3 looksAt) {
        Vec3 wanted = towards(goal);
        double far = wanted.length();
        pace += Mth.clamp(Math.min(speed * swiftness(), far * 0.15) - pace, -0.05, 0.05);
        setPos(step(far > 0.05 ? position().add(wanted.scale(Math.min(pace, far) / far)) : position()));
        Vec3 look = looksAt.subtract(head());
        if (look.lengthSqr() > 0.01) {
            face(look.normalize(), 7);
        }
        way = getViewVector(1);
    }

    private static Vec3 turned(Vec3 from, Vec3 to, double most) {
        double angle = Math.acos(Mth.clamp(from.dot(to), -1, 1));
        if (angle <= most) {
            return to;
        }
        Vec3 aside = to.subtract(from.scale(from.dot(to)));
        if (aside.lengthSqr() < 1.0e-6) {
            aside = from.cross(new Vec3(0, 1, 0.01));
        }
        return from.scale(Math.cos(most)).add(aside.normalize().scale(Math.sin(most)));
    }

    private void face(Vec3 look, float most) {
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90;
        float pitch = (float) -(Math.asin(Mth.clamp(look.y, -1, 1)) * Mth.RAD_TO_DEG);
        setYRot(Mth.approachDegrees(getYRot(), yaw, most));
        setXRot(Mth.approachDegrees(getXRot(), pitch, most));
        yBodyRot = getYRot();
        yHeadRot = getYRot();
    }

    /** Around there, always the same way. */
    void circle(Vec3 middle, double radius, double speed) {
        Vec3 off = head().subtract(middle);
        double angle = Math.atan2(off.z, off.x) + Math.max(0.5, 5 / radius);
        steer(middle.add(Math.cos(angle) * radius, 2 * Math.sin(tickCount * 0.05), Math.sin(angle) * radius), speed, 5);
    }

    /** Height of the ground there, or that of its place if it is not known. */
    double ground(double x, double z) {
        return ground(level(), x, z);
    }

    private double ground(Level level, double x, double z) {
        BlockPos at = BlockPos.containing(x, 0, z);
        return level.hasChunk(at.getX() >> 4, at.getZ() >> 4) ? level.getHeight(Heightmap.Types.MOTION_BLOCKING, at.getX(), at.getZ()) : place.getY();
    }

    /** The ground itself, under the trees. */
    protected final double soil(double x, double z) {
        double top = ground(level(), x, z);
        BlockPos.MutableBlockPos at = BlockPos.containing(x, top - 1, z).mutable();
        if (!level().hasChunkAt(at)) {
            return top;
        }
        for (int i = 0; i < TALLEST_TREE; i++, at.move(0, -1, 0)) {
            BlockState state = level().getBlockState(at);
            if (!state.is(BlockTags.LEAVES) && !state.is(BlockTags.LOGS) && !state.getCollisionShape(level(), at).isEmpty() || !state.getFluidState().isEmpty()) {
                return at.getY() + 1;
            }
        }
        return top;
    }

    /** Nothing but itself moves it. */
    @Override
    public void travel(Vec3 input) {
        setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public void push(Entity other) {
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity other) {
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    // WHAT IT DOES

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        switch (mode()) {
            case ROAMS -> roam();
            case WATCHES -> watch();
            case FIGHTS -> {
                if (!fight.tick()) {
                    endFight();
                    setHealth(getMaxHealth());
                    mode(Mode.ROAMS);
                }
            }
            case BLESSES, BOWS -> part();
            case LEAVES -> leave();
        }
        if (mode() != Mode.LEAVES && tickCount % LOOKS == 0) {
            BeastVisits.remember((ServerLevel) level(), this);
        }
    }

    private void roam() {
        Vec3 middle = place.getCenter();
        circle(new Vec3(middle.x, Math.max(ground(getX(), getZ()), place.getY()) + BeastSettings.CLOUDS + 5 * Math.sin(tickCount * 0.011), middle.z),
                BeastSettings.ROAMS + 8 * Math.sin(tickCount * 0.004), 0.5);
        if (random.nextInt(BeastSettings.PASSES_EVERY) == 0) {
            passes();
        }
        if (tickCount % LOOKS == 0) {
            guest = nearest(BeastSettings.NOTICES);
            if (guest != null) {
                mode(Mode.WATCHES);
                playSound(getAmbientSound(), 3, 0.7f);
            }
        }
    }

    /** Someone close, as seen from above: it flies high. */
    @Nullable
    private Player nearest(double within) {
        Player nearest = null;
        for (Player player : level().players()) {
            if (!player.isSpectator() && player.isAlive() && flat(player) < within && (nearest == null || flat(player) < flat(nearest))) {
                nearest = player;
            }
        }
        return nearest;
    }

    private double flat(Entity other) {
        return Math.hypot(other.getX() - getX(), other.getZ() - getZ());
    }

    /** It goes round its guest, and bows to who holds an offering. */
    private void watch() {
        if (guest == null || guest.isRemoved() || !guest.isAlive() || guest.isSpectator() || flat(guest) > BeastSettings.FORGETS) {
            guest = null;
            mode(Mode.ROAMS);
            return;
        }
        Vec3 eyes = guest.getEyePosition();
        if (BeastOffering.isHeldBy(guest, kind().season())) {
            Vec3 from = head().subtract(eyes).multiply(1, 0, 1);
            from = from.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : from.normalize();
            glide(eyes.add(from.scale(bowsAt())).add(0, 1.5 + 0.15 * Math.sin(tickCount * 0.08), 0), Mth.clamp(distanceTo(guest) * 0.05, 0.6, 1.3), eyes.add(0, -1.2, 0));
        } else if (carries(guest)) {                                                         // it takes them for a ride
            circle(place.getCenter(), BeastSettings.ROAMS, 0.5);
        } else {
            circle(new Vec3(eyes.x, Math.max(ground(getX(), getZ()), eyes.y) + 5, eyes.z), BeastSettings.CIRCLES + girth(), 0.38);
        }
        if (random.nextInt(BeastSettings.PASSES_EVERY) == 0) {
            passes();
        }
    }

    /** One of these flowers grows somewhere under it, if it may change the land. */
    protected final void sow(Block[] flowers, int rgb) {
        if (!EventHooks.canEntityGrief(level(), this)) {
            return;
        }
        BlockPos under = blockPosition().offset(random.nextInt(9) - 4, 0, random.nextInt(9) - 4);
        BlockPos at = level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, under);
        BlockState flower = flowers[random.nextInt(flowers.length)].defaultBlockState();
        if (level().hasChunkAt(at) && level().getBlockState(at).isAir() && level().getBlockState(at.below()).is(Blocks.GRASS_BLOCK) && flower.canSurvive(level(), at)
                && BlockPos.betweenClosedStream(at.offset(-1, 0, -1), at.offset(1, 0, 1)).allMatch(near -> level().getBlockState(near).isAir())) {
            level().setBlockAndUpdate(at, flower);
            HerbEffects.show(level(), Kind.GROWN, at, rgb);
        }
    }

    // AN OFFERING

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean isCalm = mode() == Mode.ROAMS || mode() == Mode.WATCHES;
        if (!isCalm || !BeastOffering.isWorthy(stack, kind().season(), HerbAge.today(level()))) {
            return InteractionResult.PASS;
        }
        if (player instanceof ServerPlayer giver) {
            stack.consume(1, giver);
            accept(giver);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void accept(ServerPlayer giver) {
        guest = giver;
        parting = 0;
        mode(Mode.BLESSES);
        bless(giver);
        giver.heal(giver.getMaxHealth());
        leaves(CTDDivineBeasts.essence(kind()).stack(1), giver.position().add(0, 1, 0));
        show(BeastArtPayload.Art.BLESSING, giver.position(), giver.position(), 0, BeastSettings.PARTING);
        playSound(getAmbientSound(), 2, 0.6f);
        BeastVisits.end((ServerLevel) level(), kind());
    }

    private void leaves(ItemStack stack, Vec3 at) {
        ItemEntity item = new ItemEntity(level(), at.x, at.y, at.z, stack, 0, 0.15, 0);
        item.setDefaultPickUpDelay();
        level().addFreshEntity(item);
    }

    // THE FIGHT

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        Mode mode = mode();
        return super.isInvulnerableTo(source) || source.getEntity() == null || source.getEntity() == this || mode == Mode.BLESSES || mode == Mode.BOWS || mode == Mode.LEAVES;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && !level().isClientSide && fight == null && source.getEntity() instanceof Player enemy && (mode() == Mode.ROAMS || mode() == Mode.WATCHES)) {
            fight(enemy);
        }
        return hurt;
    }

    public void fight(Player enemy) {
        guest = null;
        fight = newFight();
        setTarget(enemy);
        mode(Mode.FIGHTS);
        playSound(cry(), 5, 0.8f);
    }

    @Nullable
    public BeastFight fight() {
        return fight;
    }

    private void endFight() {
        if (fight != null) {
            fight.end();
            fight = null;
        }
        setTarget(null);
        roar(false);
    }

    /** At the end of its strength it bows instead of dying. */
    @Override
    protected void actuallyHurt(DamageSource source, float amount) {
        super.actuallyHurt(source, amount);
        if (getHealth() <= 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            setHealth(1);
            if (!level().isClientSide && mode() != Mode.BOWS && (fight == null || !fight.outlives())) {
                bow(source.getEntity() instanceof Player player ? player : null);
            }
        }
    }

    protected void bow(@Nullable Player winner) {
        endFight();
        guest = winner;
        parting = 0;
        mode(Mode.BOWS);
        Vec3 ground = new Vec3(getX(), ground(getX(), getZ()), getZ());
        show(BeastArtPayload.Art.DEFEAT, ground, ground, 0, BeastSettings.PARTING);
        playSound(getHurtSound(damageSources().generic()), 5, 0.5f);
        BeastVisits.end((ServerLevel) level(), kind());
    }

    /** After an offering or its defeat, it stays a moment, gives what it owes, and leaves. */
    public void part() {
        Vec3 looksAt = guest != null && !guest.isRemoved() ? guest.getEyePosition().add(0, -1.2, 0) : head().add(way);
        glide(new Vec3(getX(), ground(getX(), getZ()) + 3, getZ()), 0.25, looksAt);
        if (++parting < BeastSettings.PARTING) {
            return;
        }
        if (mode() == Mode.BOWS) {
            leaves(CTDDivineBeasts.essence(kind()).stack(BeastSettings.WON_ESSENCES), head());
            ItemStack crystals = CTDItems.SPIRIT_CRYSTAL.get().ofGrade(ItemGrade.EARTHLY);
            crystals.setCount(BeastSettings.WON_CRYSTALS);
            leaves(crystals, head());
            ExperienceOrb.award((ServerLevel) level(), head(), BeastSettings.WON_EXPERIENCE);
        }
        goAway();
    }

    // IT LEAVES

    /** It stops everything and goes back to the sky. */
    public void goAway() {
        endFight();
        parting = 0;
        mode(Mode.LEAVES);
        playSound(cry(), 4, 0.7f);
    }

    private void leave() {
        circle(new Vec3(getX() - way.x * 6, getY() + 14, getZ() - way.z * 6), 16, 0.9);
        if (++parting > GONE || getY() > ground(getX(), getZ()) + BeastSettings.HEAVEN) {
            discard();
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        super.remove(reason);
        if (!level().isClientSide) {
            if (fight != null) {
                fight.end();
            }
            if (reason == RemovalReason.KILLED) {
                BeastVisits.end((ServerLevel) level(), kind());
            }
        }
    }

    void show(BeastArtPayload.Art art, Vec3 from, Vec3 to, int before, int lasts) {
        CTDNetworking.sendNear((ServerLevel) level(), from, 2 * BeastSettings.ARENA, new BeastArtPayload(kind(), art, getId(), from, to, before, lasts));
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    /** As far as the game shows anything. */
    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return true;
    }

    // SOUNDS

    @Override
    protected abstract SoundEvent getAmbientSound();

    @Override
    protected abstract SoundEvent getHurtSound(DamageSource source);

    @Override
    public float getVoicePitch() {
        return 0.7f + 0.1f * random.nextFloat();
    }

    @Override
    protected float getSoundVolume() {
        return 2;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 300;
    }
}
