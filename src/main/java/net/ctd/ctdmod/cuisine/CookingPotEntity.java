package net.ctd.ctdmod.cuisine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDCuisine;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.herb.HerbItem;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.remedy.RemedyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.joml.Vector3f;

/**
 * Water, then ingredients one by one, until they make a {@link Dish}: then the fire cooks it, and does not wait. The cook keeps
 * the fire as the dish likes it, with a fan or some wood, and turns the ladle before it sticks. All of this shows in the pot. The
 * first bowl taken sets how good the whole pot is.
 */
public class CookingPotEntity extends RemedyBlockEntity {
    /** Blocks that heat a pot from below; those that can be lit must be. */
    public static final TagKey<Block> FIRES = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "cooking_fires"));
    /** Where the broth is, in blocks. */
    public static final float SURFACE = 10.2f / 16;
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1, 0.82f, 0.35f), 0.8f);
    /** Of a dish over the fire it likes. */
    private static final DustParticleOptions SCENT = new DustParticleOptions(new Vector3f(1, 0.95f, 0.72f), 0.5f);
    private static final String KEY = "insight.ctdmod.cooking_pot.";
    private static final String WATER_TAG = "Water";
    private static final String INSIDE_TAG = "Inside";
    private static final String COOKED_TAG = "Cooked";
    private static final String SERVED_TAG = "Served";
    private static final String BOWLS_TAG = "Bowls";
    private static final String HEAT_TAG = "Heat";
    private static final String TENDED_TAG = "Tended";
    private static final String STICKING_TAG = "Sticking";
    private static final String CAUGHT_TAG = "Caught";
    private static final String STIRRED_TAG = "Stirred";
    private static final String SEASONING_TAG = "Seasoning";

    private boolean water;
    private final List<ItemStack> inside = new ArrayList<>();
    private int cooked;
    private float heat = CookingSettings.HEAT_LEAST;
    /** Ticks it cooked over the fire it likes. */
    private int tended;
    /** How near it is to stick to the bottom, from 0 to 1, and how many times it did. */
    private float sticking;
    private int caught;
    /** When the ladle last turned. */
    private long stirred;
    @Nullable
    private Seasoning seasoning;
    /** Set by the first bowl. */
    @Nullable
    private Quality served;
    private int bowls;

    public CookingPotEntity(BlockPos pos, BlockState state) {
        super(CTDBlockEntities.COOKING_POT.get(), pos, state);
    }

    // WHAT IT HOLDS

    public boolean hasWater() {
        return water;
    }

    public List<ItemStack> inside() {
        return Collections.unmodifiableList(inside);
    }

    public Optional<Dish> dish() {
        return Dish.of(inside);
    }

    public Doneness doneness() {
        return Doneness.of(cooked);
    }

    /** From 0, raw, to 1, just right, and more. */
    public float progress() {
        return (float) cooked / CookingSettings.PERFECT;
    }

    public int bowls() {
        return bowls;
    }

    /** From {@link CookingSettings#HEAT_LEAST} to {@link CookingSettings#HEAT_MOST}. */
    public float heat() {
        return heat;
    }

    public float sticking() {
        return sticking;
    }

    public int caught() {
        return caught;
    }

    public long stirred() {
        return stirred;
    }

    public Optional<Seasoning> seasoning() {
        return Optional.ofNullable(seasoning);
    }

    /** Whether the fire is the one the dish likes. */
    public boolean isRight() {
        return dish().filter(dish -> dish.isDubious() || dish.heat() == Heat.of(heat)).isPresent();
    }

    public boolean isHot() {
        BlockState under = level.getBlockState(worldPosition.below());
        return under.is(FIRES) && under.getOptionalValue(BlockStateProperties.LIT).orElse(true);
    }

    public boolean isCooking() {
        return served == null && !inside.isEmpty() && dish().isPresent() && isHot();
    }

    /** That it would have if it were taken off now. */
    private Quality quality() {
        if (dish().filter(Dish::isDubious).isPresent()) {
            return doneness() == Doneness.BURNT ? Quality.BURNT : Quality.BLAND;
        }
        HerbStage youngest = inside.stream().filter(stack -> stack.getItem() instanceof HerbItem).map(CookingPotEntity::stage).min(HerbStage::compareTo).orElse(HerbStage.YOUNG);
        return Quality.of(youngest, doneness(), tended >= cooked * CookingSettings.TENDED, caught);
    }

    /** A soiled herb is worth the stage before its own. */
    private static HerbStage stage(ItemStack herb) {
        HerbAge age = HerbAge.of(herb);
        return age.pure() || age.stage().ordinal() <= HerbStage.YOUNG.ordinal() ? age.stage() : HerbStage.values()[age.stage().ordinal() - 1];
    }

    // THE FIRE

    /** On both sides: the client only guesses between two news. */
    static void tick(Level level, BlockPos pos, BlockState state, CookingPotEntity pot) {
        pot.heat = pot.isHot() ? Math.max(CookingSettings.HEAT_LEAST, pot.heat - CookingSettings.COOLING) : CookingSettings.HEAT_LEAST;
        if (pot.isCooking() && pot.cooked < CookingSettings.BURNT) {
            Doneness before = pot.doneness();
            pot.cooked++;
            pot.stick();
            if (pot.isRight()) {
                pot.tended++;
            }
            pot.setChanged();
            if (!level.isClientSide() && pot.doneness() != before) {
                pot.turned(pot.doneness());
            }
        }
        if (level.isClientSide()) {
            pot.steam(level.getRandom());
        }
    }

    private void stick() {
        sticking += 1f / CookingSettings.STICKS[Heat.of(heat).ordinal()];
        if (sticking >= 1) {
            sticking = 0;
            caught++;
            if (!level.isClientSide()) {
                changed(SoundEvents.LAVA_EXTINGUISH, 1.4f);
            }
        }
    }

    /** What one hears, even with the back turned. */
    private void turned(Doneness now) {
        switch (now) {
            case PERFECT -> changed(SoundEvents.AMETHYST_BLOCK_CHIME, 1.3f);
            case BURNT -> changed(SoundEvents.FIRE_EXTINGUISH, 0.8f);
            default -> changed(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 0.8f);
        }
    }

    /** What tells the cook how the fire is: few bubbles, a white steam, or splashes; and a dark smoke before it sticks. */
    private void steam(RandomSource random) {
        if (!water || !isHot()) {
            return;
        }
        Doneness now = doneness();
        Heat fire = Heat.of(heat);
        boolean cooks = isCooking();
        if (random.nextInt(fire == Heat.GENTLE ? 9 : fire == Heat.STEADY ? 3 : 1) == 0) {
            above(ParticleTypes.BUBBLE_POP, random, 0.03, 0.01);
        }
        if (now == Doneness.BURNT ? random.nextInt(3) == 0 : random.nextInt(fire == Heat.GENTLE ? 14 : fire == Heat.STEADY ? 7 : 3) == 0) {
            above(now == Doneness.BURNT ? ParticleTypes.SMOKE : ParticleTypes.WHITE_SMOKE, random, 0.1, 0.03 + 0.015 * fire.ordinal());
        }
        if (fire == Heat.FIERCE && random.nextInt(4) == 0) {
            above(ParticleTypes.SPLASH, random, 0.15, 0.1);
        }
        if (cooks && isRight() && now != Doneness.PERFECT && now != Doneness.BURNT && random.nextInt(5) == 0) {
            above(SCENT, random, 0.1, 0.03);
        }
        if (cooks && sticking > CookingSettings.WARNING && now != Doneness.BURNT) {
            if (random.nextInt(3) == 0) {
                above(ParticleTypes.SMOKE, random, 0.05, 0.02);
            }
            if (random.nextInt(12) == 0) {
                level.playLocalSound(worldPosition, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.12f, 1.8f, false);
            }
        }
        if (now == Doneness.PERFECT && served == null && random.nextInt(2) == 0) {
            above(GOLD, random, 0.15 + random.nextDouble() * 0.5, 0.04);
        }
        if (random.nextInt(50 - 15 * fire.ordinal()) == 0) {
            level.playLocalSound(worldPosition, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.BLOCKS, 0.25f + 0.1f * fire.ordinal(), 0.8f + random.nextFloat() * 0.3f, false);
        }
    }

    private void above(ParticleOptions what, RandomSource random, double high, double rises) {
        level.addParticle(what, worldPosition.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5, worldPosition.getY() + SURFACE + high,
                worldPosition.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5, 0, rises, 0);
    }

    // WHAT PLAYERS DO

    boolean accepts(ItemStack stack) {
        if (stack.is(Items.WATER_BUCKET)) {
            return !water;
        }
        if (stack.is(Items.BOWL)) {
            return dish().isPresent() && doneness() != Doneness.RAW;
        }
        if (isPlatter(stack)) {
            return dish().isPresent() && doneness() != Doneness.RAW && doneness() != Doneness.BURNT && served == null;
        }
        if (stack.is(CTDCuisine.LADLE.get())) {
            return water && !inside.isEmpty();
        }
        if (stack.is(CTDCuisine.FAN.get())) {
            return isHot();
        }
        if (dish().isPresent()) {
            boolean seasons = seasoning == null && served == null && doneness() != Doneness.BURNT && !dish().get().isDubious() && Seasoning.of(stack).isPresent();
            return seasons || isWood(stack) && isHot() && heat < CookingSettings.HEAT_MOST;
        }
        return water && isIngredient(stack) || isWood(stack) && isHot() && heat < CookingSettings.HEAT_MOST;
    }

    private static boolean isPlatter(ItemStack stack) {
        return stack.is(CTDBlocks.FEAST.block().asItem()) && !stack.has(CTDDataComponents.FEAST.get());
    }

    static boolean isIngredient(ItemStack stack) {
        return !stack.isEmpty() && Dish.isStart(List.of(stack));
    }

    private static boolean isWood(ItemStack stack) {
        return stack.is(ItemTags.COALS) || stack.is(ItemTags.LOGS_THAT_BURN) && !isIngredient(stack);
    }

    private void wake(float more) {
        heat = Math.min(CookingSettings.HEAT_MOST, heat + more);
        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.FLAME, worldPosition.getX() + 0.5, worldPosition.getY() - 0.1, worldPosition.getZ() + 0.5, 6 + 6 * Heat.of(heat).ordinal(), 0.35, 0.05, 0.35, 0.01);
        }
    }

    /** Only for what it {@link #accepts}. */
    public void use(ItemStack stack, Player player) {
        if (stack.is(Items.WATER_BUCKET)) {
            water = true;
            give(player, stack, new ItemStack(Items.BUCKET));
            changed(SoundEvents.BUCKET_EMPTY, 1);
        } else if (stack.is(Items.BOWL)) {
            Dish dish = dish().orElseThrow();
            serve(player);
            give(player, stack, CTDCuisine.dish(dish).of(new Meal(dish, served, seasoning())));
            bowls--;
            if (bowls == 0) {
                empty();
            }
            changed(SoundEvents.BOTTLE_FILL, 0.8f);
        } else if (isPlatter(stack)) {
            Dish dish = dish().orElseThrow();
            ItemStack feast = CTDBlocks.FEAST.stack();
            serve(player);
            feast.set(CTDDataComponents.FEAST.get(), Feast.of(new Meal(dish, served, seasoning())));
            empty();
            give(player, stack, feast);
            changed(SoundEvents.BOTTLE_FILL, 0.6f);
        } else if (stack.is(CTDCuisine.LADLE.get())) {
            sticking = 0;
            stirred = level.getGameTime();
            changed(SoundEvents.PLAYER_SWIM, 1.3f);
        } else if (stack.is(CTDCuisine.FAN.get())) {
            wake(CookingSettings.WAVE);
            player.getCooldowns().addCooldown(stack.getItem(), CookingSettings.FAN_COOLDOWN);
            changed(SoundEvents.BLAZE_SHOOT, 0.6f + 0.2f * heat);
        } else if (dish().isPresent() && seasoning == null && Seasoning.of(stack).isPresent()) {
            seasoning = Seasoning.of(stack).get();
            takeOne(stack, player);
            changed(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f);
        } else if (dish().isPresent() || !isIngredient(stack)) {
            stack.consume(1, player);
            wake(CookingSettings.WOOD);
            changed(SoundEvents.CAMPFIRE_CRACKLE, 1);
        } else {
            inside.add(HerbAge.settle(stack.copyWithCount(1), HerbAge.today(level)));
            takeOne(stack, player);
            // It sounds dull when it leads nowhere
            changed(SoundEvents.GENERIC_SPLASH, Dish.isStart(inside) ? 1.6f : 0.7f);
        }
    }

    /** From the hand, which keeps the bottle. */
    private static void takeOne(ItemStack stack, Player player) {
        ItemStack left = stack.getCraftingRemainingItem();
        stack.consume(1, player);
        if (!left.isEmpty() && !player.hasInfiniteMaterials()) {
            ItemHandlerHelper.giveItemToPlayer(player, left);
        }
    }

    private static void give(Player player, ItemStack used, ItemStack made) {
        used.consume(1, player);
        ItemHandlerHelper.giveItemToPlayer(player, made);
    }

    private void serve(Player cook) {
        if (served != null) {
            return;
        }
        served = quality();
        bowls = CookingSettings.BOWLS;
        Dish dish = dish().orElseThrow();
        if (served != Quality.BURNT) {
            KnownDishes.learn(cook, dish);
        }
        if (served == Quality.HEAVENLY && level instanceof ServerLevel server) {
            // It looks at who made it
            HeavenlyDishPayload.show(server, Vec3.atBottomCenterOf(worldPosition).add(0, SURFACE, 0), dish, cook.getYRot() + 180);
        }
    }

    private void empty() {
        water = false;
        inside.clear();
        served = null;
        bowls = 0;
        forgetFire();
    }

    private void forgetFire() {
        cooked = 0;
        tended = 0;
        sticking = 0;
        caught = 0;
        stirred = 0;
        seasoning = null;
    }

    private boolean isWhole() {
        return cooked < CookingSettings.REGRET && seasoning == null;
    }

    /** Takes the last thing back, as long as the fire has hardly begun; or throws away what is burnt. */
    void takeBack(Player player) {
        if (doneness() == Doneness.BURNT) {
            empty();
            changed(SoundEvents.BUCKET_EMPTY, 0.7f);
        } else if (!inside.isEmpty() && isWhole()) {
            forgetFire();
            ItemHandlerHelper.giveItemToPlayer(player, inside.removeLast());
            changed(SoundEvents.ITEM_PICKUP, 1);
        }
    }

    /** What is cooked is lost: only what is still whole falls. */
    @Override
    protected Iterable<ItemStack> contents() {
        return isWhole() ? List.copyOf(inside) : List.of();
    }

    // WHAT IT TELLS

    /** What it is waiting for. */
    Component state() {
        if (!water) {
            return Component.translatable(KEY + "empty");
        }
        if (served != null) {
            return Component.translatable(KEY + "bowls", bowls);
        }
        if (dish().isEmpty()) {
            return Component.translatable(KEY + (inside.isEmpty() ? "water" : "more"));
        }
        return Component.translatable(KEY + (isHot() || doneness() == Doneness.BURNT ? doneness().key() : "cold"));
    }

    @Override
    public void addInsight(InsightTooltip tooltip, InsightContext context) {
        dish().ifPresent(dish -> tooltip.status(dish.displayName()));
        tooltip.nextStep(state());
    }

    // SAVED AND SENT

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean(WATER_TAG, water);
        ListTag list = new ListTag();
        inside.forEach(stack -> list.add(stack.save(registries)));
        tag.put(INSIDE_TAG, list);
        tag.putInt(COOKED_TAG, cooked);
        tag.putFloat(HEAT_TAG, heat);
        tag.putInt(TENDED_TAG, tended);
        tag.putFloat(STICKING_TAG, sticking);
        tag.putInt(CAUGHT_TAG, caught);
        tag.putLong(STIRRED_TAG, stirred);
        if (seasoning != null) {
            tag.putString(SEASONING_TAG, seasoning.getSerializedName());
        }
        if (served != null) {
            tag.putString(SERVED_TAG, served.getSerializedName());
            tag.putInt(BOWLS_TAG, bowls);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        water = tag.getBoolean(WATER_TAG);
        inside.clear();
        tag.getList(INSIDE_TAG, Tag.TAG_COMPOUND).forEach(one -> ItemStack.parse(registries, one).ifPresent(inside::add));
        cooked = tag.getInt(COOKED_TAG);
        heat = Math.max(CookingSettings.HEAT_LEAST, tag.getFloat(HEAT_TAG));
        tended = tag.getInt(TENDED_TAG);
        sticking = tag.getFloat(STICKING_TAG);
        caught = tag.getInt(CAUGHT_TAG);
        stirred = tag.getLong(STIRRED_TAG);
        seasoning = tag.contains(SEASONING_TAG) ? Seasoning.CODEC.parse(NbtOps.INSTANCE, tag.get(SEASONING_TAG)).result().orElse(null) : null;
        served = tag.contains(SERVED_TAG) ? Quality.CODEC.parse(NbtOps.INSTANCE, tag.get(SERVED_TAG)).result().orElse(null) : null;
        bowls = tag.getInt(BOWLS_TAG);
    }
}
