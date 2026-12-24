package net.ctd.ctdmod.alchemy.manual;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;

/**
 * The Ender Dragon never rolls its loot table, and what falls where it dies goes through the portal: its
 * spoils go straight to the players around instead. The other bosses use loot modifiers.
 */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class DragonSpoils {
    private static final ResourceKey<LootTable> SPOILS = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "bosses/ender_dragon"));
    /** Reaches the whole main island. */
    private static final double RANGE = 192;

    private DragonSpoils() {
    }

    @SubscribeEvent
    public static void onDragonGone(EntityLeaveLevelEvent event) {
        if (event.getEntity() instanceof EnderDragon dragon && event.getLevel() instanceof ServerLevel level
                && dragon.getRemovalReason() == Entity.RemovalReason.KILLED
                && level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && player.closerThan(dragon, RANGE)) {
                    reward(level, player);
                }
            }
        }
    }

    private static void reward(ServerLevel level, ServerPlayer player) {
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, player.position())
                .withParameter(LootContextParams.THIS_ENTITY, player)
                .create(LootContextParamSets.GIFT);
        level.getServer().reloadableRegistries().getLootTable(SPOILS).getRandomItems(params)
                .forEach(player.getInventory()::placeItemBackInInventory);
    }
}
