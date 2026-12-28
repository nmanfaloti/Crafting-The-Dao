package net.ctd.ctdmod.cuisine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.insight.InsightContext;
import net.ctd.ctdmod.insight.InsightTooltip;
import net.ctd.ctdmod.core.definition.CTDBlockEntities;
import net.ctd.ctdmod.core.definition.CTDBlocks;
import net.ctd.ctdmod.core.definition.CTDCuisine;
import net.ctd.ctdmod.core.definition.CTDDataComponents;
import net.ctd.ctdmod.herb.HerbAge;
import net.ctd.ctdmod.herb.HerbStage;
import net.ctd.ctdmod.remedy.Remedy;
import net.ctd.ctdmod.remedy.RemedyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.items.ItemHandlerHelper;
import org.joml.Vector3f;

/**
 * Water, then ingredients one by one, until they make a {@link Dish}: then the fire cooks it, and does not wait. The first bowl
 * taken sets how good the whole pot is.
 */
public class CookingPotEntity extends RemedyBlockEntity {
    /** Blocks that heat a pot from below; those that can be lit must be. */
    public static final TagKey<Block> FIRES = TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "cooking_fires"));
    /** Where the broth is, in blocks. */
    public static final float SURFACE = 10.2f / 16;
    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1, 0.82f, 0.35f), 0.8f);
    private static final String KEY = "insight.ctdmod.cooking_pot.";
    private static final String WATER_TAG = "Water";
    private static final String INSIDE_TAG = "Inside";
    private static final String COOKED_TAG = "Cooked";
    private static final String SERVED_TAG = "Served";
    private static final String BOWLS_TAG = "Bowls";

    private boolean water;
    private final List<ItemStack> inside = new ArrayList<>();
    private int cooked;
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

    public boolean isHot() {
        BlockState under = level.getBlockState(worldPosition.below());
        return under.is(FIRES) && under.getOptionalValue(BlockStateProperties.LIT).orElse(true);
    }

    private boolean isCooking() {
        return served == null && !inside.isEmpty() && dish().isPresent() && isHot();
    }

    /** That it would have if it were taken off now. */
    private Quality quality() {
        HerbStage youngest = inside.stream().flatMap(stack -> Remedy.of(stack).stream()).map(Remedy::stage).min(HerbStage::compareTo).orElse(HerbStage.YOUNG);
        return Quality.of(youngest, doneness());
    }

    // THE FIRE

    /** On both sides: the client only guesses between two news. */
    static void tick(Level level, BlockPos pos, BlockState state, CookingPotEntity pot) {
        if (pot.isCooking() && pot.cooked < CookingSettings.BURNT) {
            Doneness before = pot.doneness();
            pot.cooked++;
            pot.setChanged();
            if (!level.isClientSide() && pot.doneness() != before) {
                pot.turned(pot.doneness());
            }
        }
        if (level.isClientSide()) {
            pot.steam(level.getRandom());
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

    private void steam(RandomSource random) {
        if (!water || !isHot()) {
            return;
        }
        double x = worldPosition.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
        double y = worldPosition.getY() + SURFACE;
        double z = worldPosition.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5;
        Doneness now = doneness();
        if (random.nextInt(6) == 0) {
            level.addParticle(ParticleTypes.BUBBLE_POP, x, y + 0.03, z, 0, 0.01, 0);
        }
        if (random.nextInt(now == Doneness.BURNT ? 3 : 9) == 0) {
            level.addParticle(now == Doneness.BURNT ? ParticleTypes.SMOKE : ParticleTypes.WHITE_SMOKE, x, y + 0.1, z, 0, 0.03, 0);
        }
        if (now == Doneness.PERFECT && served == null && random.nextInt(2) == 0) {
            level.addParticle(GOLD, x, y + 0.15 + random.nextDouble() * 0.5, z, 0, 0.04, 0);
        }
        if (random.nextInt(50) == 0) {
            level.playLocalSound(worldPosition, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, net.minecraft.sounds.SoundSource.BLOCKS, 0.25f, 0.8f + random.nextFloat() * 0.3f, false);
        }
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
        return water && isIngredient(stack) && Dish.isStart(with(stack));
    }

    private static boolean isPlatter(ItemStack stack) {
        return stack.is(CTDBlocks.FEAST.block().asItem()) && !stack.has(CTDDataComponents.FEAST.get());
    }

    static boolean isIngredient(ItemStack stack) {
        return !stack.isEmpty() && Dish.isStart(List.of(stack));
    }

    private List<ItemStack> with(ItemStack stack) {
        List<ItemStack> all = new ArrayList<>(inside);
        all.add(stack);
        return all;
    }

    /** Only for what it {@link #accepts}. */
    public void use(ItemStack stack, Player player) {
        if (stack.is(Items.WATER_BUCKET)) {
            water = true;
            give(player, stack, new ItemStack(Items.BUCKET));
            changed(SoundEvents.BUCKET_EMPTY, 1);
        } else if (stack.is(Items.BOWL)) {
            Dish dish = dish().orElseThrow();
            serve();
            give(player, stack, CTDCuisine.dish(dish).of(served));
            bowls--;
            if (bowls == 0) {
                empty();
            }
            changed(SoundEvents.BOTTLE_FILL, 0.8f);
        } else if (isPlatter(stack)) {
            Dish dish = dish().orElseThrow();
            ItemStack feast = CTDBlocks.FEAST.stack();
            feast.set(CTDDataComponents.FEAST.get(), Feast.of(new Meal(dish, quality())));
            empty();
            give(player, stack, feast);
            changed(SoundEvents.BOTTLE_FILL, 0.6f);
        } else {
            ItemStack left = stack.getCraftingRemainingItem();
            inside.add(HerbAge.settle(stack.copyWithCount(1), HerbAge.today(level)));
            stack.consume(1, player);
            if (!left.isEmpty() && !player.hasInfiniteMaterials()) {
                ItemHandlerHelper.giveItemToPlayer(player, left);
            }
            changed(SoundEvents.GENERIC_SPLASH, 1.6f);
        }
    }

    private static void give(Player player, ItemStack used, ItemStack made) {
        used.consume(1, player);
        ItemHandlerHelper.giveItemToPlayer(player, made);
    }

    private void serve() {
        if (served == null) {
            served = quality();
            bowls = CookingSettings.BOWLS;
        }
    }

    private void empty() {
        water = false;
        inside.clear();
        cooked = 0;
        served = null;
        bowls = 0;
    }

    /** Takes the last thing back, as long as the fire has not begun; or throws away what is burnt. */
    void takeBack(Player player) {
        if (doneness() == Doneness.BURNT) {
            empty();
            changed(SoundEvents.BUCKET_EMPTY, 0.7f);
        } else if (!inside.isEmpty() && cooked == 0) {
            ItemHandlerHelper.giveItemToPlayer(player, inside.removeLast());
            changed(SoundEvents.ITEM_PICKUP, 1);
        }
    }

    /** What is cooked is lost: only what is still whole falls. */
    @Override
    protected Iterable<ItemStack> contents() {
        return cooked == 0 ? List.copyOf(inside) : List.of();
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
        served = tag.contains(SERVED_TAG) ? Quality.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, tag.get(SERVED_TAG)).result().orElse(null) : null;
        bowls = tag.getInt(BOWLS_TAG);
    }
}
