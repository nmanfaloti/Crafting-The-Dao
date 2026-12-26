package net.ctd.ctdmod.formation.fusion;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import com.mojang.authlib.GameProfile;

import java.util.List;
import java.util.Optional;

/** What someone looks like, to show another one like them. Written on one side and read on the client. */
public final class EntityLook {
    private static final String TAG_PLAYER = "Player";
    private static final String TAG_NAME = "PlayerName";
    /** What says nothing of how a creature looks. */
    private static final List<String> USELESS = List.of("UUID", "Brain", "Passengers", "leash", "HandItems",
            "Inventory", "Items", "Offers", "Gossips", "active_effects", "attributes", "neoforge:attachments",
            "NeoForgeData", "DeathTime", "HurtTime", "Health", "CustomName");

    private EntityLook() {
    }

    public static CompoundTag of(LivingEntity entity) {
        CompoundTag look = new CompoundTag();
        if (entity instanceof Player player) {
            look.putUUID(TAG_PLAYER, player.getUUID());
            look.putString(TAG_NAME, player.getGameProfile().getName());
            return look;
        }
        entity.saveWithoutId(look);
        USELESS.forEach(look::remove);
        look.putString(Entity.ID_TAG, EntityType.getKey(entity.getType()).toString());
        return look;
    }

    /** The player it is the look of, if it is one. */
    public static Optional<GameProfile> playerOf(CompoundTag look) {
        return look.hasUUID(TAG_PLAYER)
                ? Optional.of(new GameProfile(look.getUUID(TAG_PLAYER), look.getString(TAG_NAME))) : Optional.empty();
    }
}
