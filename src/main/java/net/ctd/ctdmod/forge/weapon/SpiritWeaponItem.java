package net.ctd.ctdmod.forge.weapon;

import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.Holder;
import net.ctd.ctdmod.CTDMod;
import java.util.List;
import java.util.Optional;

import javax.annotation.Nullable;

import net.ctd.ctdmod.combat.style.CombatStyles;
import net.ctd.ctdmod.forge.Forge;
import net.ctd.ctdmod.forge.ForgeElement;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A forged weapon of one kind and one rank. Its power is cast with the key of the martial arts. */
public class SpiritWeaponItem extends Item {
    /** The key that casts the power of a weapon that follows a combat style. */
    public static final String ART_KEY = "key.ctdmod.martial_art";
    /** Metal gives no effect, but strength. */
    private static final float METAL_BONUS = 0.1f;
    private static final ResourceLocation FORGED = ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "forged");

    private final WeaponKind kind;
    private final WeaponRank rank;
    /** Damage of one strike. */
    private final float strike;
    private final int make;

    public SpiritWeaponItem(WeaponKind kind, WeaponRank rank, Properties properties) {
        this(kind, rank, rank.damage(), 0, properties);
    }

    /** @param damage what a sword as good as this weapon hurts, @param make which one it is among those of its kind and rank */
    protected SpiritWeaponItem(WeaponKind kind, WeaponRank rank, float damage, int make, Properties properties) {
        super(properties.stacksTo(1).attributes(attributes(kind, Math.round(damage * kind.strength()), 0)));
        this.kind = kind;
        this.rank = rank;
        this.strike = Math.round(damage * kind.strength());
        this.make = make;
    }

    private static ItemAttributeModifiers attributes(WeaponKind kind, float strike, float bonus) {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, strike * (1 + bonus) - 1,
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
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, attributes(kind, strike, whole));
            stack.set(Forge.BONUS.get(), whole);
        }
        if (element != null) {
            stack.set(Forge.ELEMENT.get(), element);
        }
        return stack;
    }

    /** This weapon as it leaves the forge, with what the hands of the smith gave it. */
    public ItemStack forged(@Nullable ForgeElement element, Workmanship work) {
        ItemStack stack = forged(element, 0);
        float bonus = work.damage() + (element == ForgeElement.METAL ? METAL_BONUS : 0);
        ItemAttributeModifiers.Builder all = ItemAttributeModifiers.builder();
        add(all, Attributes.ATTACK_DAMAGE, BASE_ATTACK_DAMAGE_ID, strike * (1 + bonus) - 1, AttributeModifier.Operation.ADD_VALUE);
        add(all, Attributes.ATTACK_SPEED, BASE_ATTACK_SPEED_ID, kind.speed() * (1 + work.speed()) - 4, AttributeModifier.Operation.ADD_VALUE);
        add(all, Attributes.ARMOR, FORGED, work.guard() + work.value(Inscription.BULWARK), AttributeModifier.Operation.ADD_VALUE);
        add(all, Attributes.MAX_HEALTH, FORGED, work.value(Inscription.VIGOUR), AttributeModifier.Operation.ADD_VALUE);
        add(all, Attributes.ATTACK_KNOCKBACK, FORGED, work.value(Inscription.CRUSHING), AttributeModifier.Operation.ADD_VALUE);
        add(all, Attributes.MOVEMENT_SPEED, FORGED, work.value(Inscription.SWIFTNESS), AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        stack.set(DataComponents.ATTRIBUTE_MODIFIERS, all.build().withTooltip(false));   // the sheet of the weapon says it all
        stack.set(Forge.BONUS.get(), bonus);
        stack.set(Forge.WORK.get(), work);
        return stack;
    }

    private static void add(ItemAttributeModifiers.Builder all, Holder<Attribute> attribute, ResourceLocation id, float amount, AttributeModifier.Operation how) {
        if (amount != 0) {
            all.add(attribute, new AttributeModifier(id, amount, how), EquipmentSlotGroup.MAINHAND);
        }
    }

    /** Damage of one strike. */
    float strike() {
        return strike;
    }

    /** Which model and which power. */
    public int code() {
        return code(kind, rank, make);
    }

    public static int code(WeaponKind kind, WeaponRank rank) {
        return code(kind, rank, 0);
    }

    /** @param make which one among those of this kind and rank: 0 for that of the forge */
    public static int code(WeaponKind kind, WeaponRank rank, int make) {
        return (make * WeaponKind.values().length + kind.ordinal()) * WeaponRank.values().length + rank.ordinal();
    }

    public static WeaponKind kind(int code) {
        return WeaponKind.values()[code / WeaponRank.values().length % WeaponKind.values().length];
    }

    public static WeaponRank rank(int code) {
        return WeaponRank.values()[code % WeaponRank.values().length];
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
        if (CombatStyles.of(stack).isPresent()) {                                   // the right button guards
            return InteractionResultHolder.pass(stack);
        }
        if (WeaponPowers.of(code()).isEmpty()) {
            return InteractionResultHolder.pass(stack);
        }
        if (player instanceof ServerPlayer caster) {
            castPower(caster);
        }
        return InteractionResultHolder.consume(stack);
    }

    /** Part of the usual time its power takes to be back. */
    private static float recharging(ItemStack stack) {
        Workmanship work = stack.get(Forge.WORK.get());
        return work == null ? 1 : work.recharging();
    }

    /** Casts the power of this weapon, if it has one and it is ready. */
    public void castPower(ServerPlayer caster) {
        Optional<Power> power = WeaponPowers.of(code());
        if (power.isPresent() && !caster.getCooldowns().isOnCooldown(this) && WeaponPowers.cast(caster, this, power.get())) {
            caster.getCooldowns().addCooldown(this, caster.hasInfiniteMaterials() ? rank.powerTicks() : Math.round(rank.cooldownSeconds() * 20 * recharging(caster.getMainHandItem())));
        }
    }

    @Override
    public boolean canAttackBlock(BlockState state, Level level, BlockPos pos, Player player) {
        return !player.isCreative();
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("weapon.ctdmod.name", Component.translatable("weapon.ctdmod." + kind.id()), rank.displayName());
    }

    private void describePower(ItemStack stack, List<Component> tooltip) {
        String power = "power.ctdmod." + kind.id() + "." + rank.id();
        Component name = Component.translatable(power).withStyle(ChatFormatting.WHITE);
        tooltip.add((CombatStyles.of(stack).isPresent() ? Component.translatable("weapon.ctdmod.power_art", Component.keybind(ART_KEY), name)
                : Component.translatable("weapon.ctdmod.power", name)).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable(power + ".desc").withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (WeaponPowers.of(code()).isPresent()) {
            describePower(stack, tooltip);
        }
        ForgeElement element = stack.get(Forge.ELEMENT.get());
        if (element != null) {
            tooltip.add(Component.translatable("forge.ctdmod.weapon.element", element.displayName(), element.effect()));
        }
        Workmanship work = stack.get(Forge.WORK.get());
        if (work != null) {
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable("forge.ctdmod.weapon.quality", work.grade().displayName(), Math.round(work.quality() * 100)).withStyle(ChatFormatting.GRAY));
            for (Workmanship.Line line : work.lines(kind, rank, stack.getOrDefault(Forge.BONUS.get(), 0f))) {
                tooltip.add(Component.empty().withStyle(ChatFormatting.GRAY).append(line.label()).append(" ")
                        .append(Component.literal(line.value()).withStyle(ChatFormatting.WHITE)).append(" ")
                        .append(Component.literal(line.letter()).withStyle(ChatFormatting.GOLD)));
            }
            work.engravings().forEach(engraving -> tooltip.add(engraving.inscription().describe(engraving.value())));
            work.flame().ifPresent(flame -> tooltip.add(Component.translatable("forge.ctdmod.weapon.flame", Component.translatable(flame.toLanguageKey("alchemy_flame"))).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC)));
            tooltip.add(Component.translatable("forge.ctdmod.weapon.smith", work.smith()).withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        } else if (stack.has(Forge.BONUS.get())) {
            tooltip.add(Component.translatable("forge.ctdmod.weapon.bonus", Math.round(stack.get(Forge.BONUS.get()) * 100)).withStyle(ChatFormatting.GRAY));
        }
    }
}
