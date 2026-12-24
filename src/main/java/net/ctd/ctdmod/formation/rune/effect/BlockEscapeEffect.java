package net.ctd.ctdmod.formation.rune.effect;

import com.mojang.serialization.MapCodec;
import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.core.definition.CTDMobEffects;
import net.ctd.ctdmod.formation.ActiveFormation;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/** The players brought back by a labyrinth cannot use what teleports for a moment, as after they used it. */
public record BlockEscapeEffect(float seconds) implements ReturnEffect {
    private static final TagKey<Item> BLOCKED = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "blocked_by_labyrinth"));
    public static final MapCodec<BlockEscapeEffect> CODEC = ExtraCodecs.POSITIVE_FLOAT.fieldOf("seconds")
            .xmap(BlockEscapeEffect::new, BlockEscapeEffect::seconds);

    @Override
    public MapCodec<BlockEscapeEffect> codec() {
        return CODEC;
    }

    @Override
    public Component describe(float strength) {
        return RuneEffect.line("block_escape", RuneEffect.number(seconds * strength));
    }

    @Override
    public void onReturn(ActiveFormation formation, LivingEntity enemy, float strength) {
        if (enemy instanceof Player player) {
            int ticks = CTDMobEffects.ticks(seconds * strength * formation.efficiency());
            BuiltInRegistries.ITEM.getTagOrEmpty(BLOCKED)
                    .forEach(item -> player.getCooldowns().addCooldown(item.value(), ticks));
        }
    }
}
