package net.ctd.ctdmod.forge.weapon;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

import javax.annotation.Nullable;

import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.forge.Forge;
import net.ctd.ctdmod.forge.ForgeElement;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A forged weapon of one kind and one rank. Right-click casts its power; a bow is drawn that way, and casts while sneaking. */
public class SpiritWeaponItem extends Item {
    /** The key that casts the power of a weapon that follows a combat style. */
    public static final String ART_KEY = "key.ctdmod.martial_art";
    private static final int DRAW_TICKS = 72000;
    private static final float ARROW_SPEED = 3;
    /** Metal gives no effect, but strength. */
    private static final float METAL_BONUS = 0.1f;
    /** When the power of the bow of each player is ready again. */
    private static final Map<Player, Long> BOW_READY = new WeakHashMap<>();

    private final WeaponKind kind;
    private final WeaponRank rank;

    public SpiritWeaponItem(WeaponKind kind, WeaponRank rank, Properties properties) {
        super(properties.stacksTo(1).attributes(attributes(kind, rank, 0)));
        this.kind = kind;
        this.rank = rank;
    }

    private static ItemAttributeModifiers attributes(WeaponKind kind, WeaponRank rank, float bonus) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, strike(kind, rank) * (1 + bonus) - 1,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, kind.speed() - 4,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .build();
    }

    /**
     * This weapon as it leaves the anvil.
     *
     * @param bonus what it hits harder than another of its rank (0.1 = 10 %)
     */
    public ItemStack forged(@Nullable ForgeElement element, float bonus) {
        ItemStack stack = new ItemStack(this);
        float whole = bonus + (element == ForgeElement.METAL ? METAL_BONUS : 0);
        if (whole > 0) {
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes(kind, rank, whole));
            stack.set(Forge.BONUS.get(), whole);
        }
        if (element != null) {
            stack.set(Forge.ELEMENT.get(), element);
        }
        return stack;
    }

    /** Damage of one strike. */
    static float strike(WeaponKind kind, WeaponRank rank) {
        return Math.round(rank.damage() * kind.strength());
    }

    /** Which model and which power: six ranks per kind. */
    public int code() {
        return kind.ordinal() * 6 + rank.ordinal();
    }

    public WeaponKind kind() {
        return kind;
    }

    public WeaponRank rank() {
        return rank;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResultHolder.pass(stack);
        }
        if (kind == WeaponKind.BOW) {
            if (!player.isShiftKeyDown()) {
                player.startUsingItem(hand);
            } else if (player instanceof ServerPlayer caster) {
                castFromBow(caster);
            }
            return InteractionResultHolder.consume(stack);
        }
        if (CombatStyles.of(stack).isPresent()) {                                   // the right button guards
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer caster) {
            castPower(caster);
        }
        return InteractionResultHolder.consume(stack);
    }

    /** Casts the power of this weapon, unless it is not ready. */
    public void castPower(ServerPlayer caster) {
        if (kind == WeaponKind.BOW) {
            castFromBow(caster);
        } else if (!caster.getCooldowns().isOnCooldown(this) && WeaponPowers.cast(caster, this)) {
            caster.getCooldowns().addCooldown(this, caster.hasInfiniteMaterials() ? rank.powerTicks() : rank.cooldownSeconds() * 20);
        }
    }

    /** The usual cooldown would also forbid to shoot, so a bow counts by itself. */
    private void castFromBow(ServerPlayer caster) {
        long now = caster.level().getGameTime();
        long wait = caster.hasInfiniteMaterials() ? 0 : BOW_READY.getOrDefault(caster, 0L) - now;
        if (wait > 0) {
            caster.displayClientMessage(Component.translatable("weapon.ctdmod.wait", (wait + 19) / 20), true);
        } else if (WeaponPowers.cast(caster, this)) {
            BOW_READY.put(caster, now + rank.cooldownSeconds() * 20L);
        }
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return kind == WeaponKind.BOW ? UseAnim.BOW : UseAnim.NONE;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return kind == WeaponKind.BOW ? DRAW_TICKS : 0;
    }

    /** Shoots an arrow made of energy: none is taken, none can be picked up. */
    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity shooter, int timeLeft) {
        float pull = BowItem.getPowerForTime(DRAW_TICKS - timeLeft);
        if (kind != WeaponKind.BOW || pull < 0.1f) {
            return;
        }
        if (!level.isClientSide) {
            ItemStack ammo = new ItemStack(Items.TIPPED_ARROW);
            ammo.set(DataComponents.POTION_CONTENTS, new PotionContents(Optional.empty(), Optional.of(rank.color()), List.of()));
            Arrow arrow = new Arrow(level, shooter, ammo, stack);
            arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
            arrow.setBaseDamage(rank.damage() * (1 + stack.getOrDefault(Forge.BONUS.get(), 0f)) / ARROW_SPEED);
            arrow.setCritArrow(pull >= 1);
            arrow.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0, pull * ARROW_SPEED, 0.5f);
            level.addFreshEntity(arrow);
        }
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS,
                1, 0.8f + 0.4f * pull);
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !player.isCreative();
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("weapon.ctdmod.name", Component.translatable("weapon.ctdmod." + kind.id()), rank.displayName());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String power = "power.ctdmod." + kind.id() + "." + rank.id();
        Component name = Component.translatable(power).withStyle(ChatFormatting.WHITE);
        tooltip.add((CombatStyles.of(stack).isPresent() ? Component.translatable("weapon.ctdmod.power_art", Component.keybind(ART_KEY), name)
                : Component.translatable(kind == WeaponKind.BOW ? "weapon.ctdmod.power_bow" : "weapon.ctdmod.power", name)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(power + ".desc").withStyle(ChatFormatting.DARK_GRAY));
        ForgeElement element = stack.get(Forge.ELEMENT.get());
        if (element != null) {
            tooltip.add(Component.translatable("forge.ctdmod.weapon.element", element.displayName(), element.effect()));
        }
        if (stack.has(Forge.BONUS.get())) {
            tooltip.add(Component.translatable("forge.ctdmod.weapon.bonus", Math.round(stack.get(Forge.BONUS.get()) * 100)).withStyle(ChatFormatting.GRAY));
        }
    }
}
