package net.ctd.ctdmod.formation.journal;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.CTDMod;
import net.ctd.ctdmod.formation.teleportation.TeleportationInsight;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/** The formations to which something happened while their owner was offline. They are told once, when they are back. */
@EventBusSubscriber(modid = CTDMod.MODID)
public final class MissedAlerts extends SavedData {
    private static final String FILE = "ctdmod_formation_missed_alerts";
    private static final String TAG = "Owners";
    private static final String MESSAGE = "message.ctdmod.formation.missed";
    /** Formations named in the message. The others are only counted. */
    private static final int MAX_NAMED = 10;

    private record Place(GlobalPos core, Component name) {
        static final Codec<Place> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                GlobalPos.CODEC.fieldOf("core").forGetter(Place::core),
                ComponentSerialization.CODEC.fieldOf("name").forGetter(Place::name)
        ).apply(instance, Place::new));
    }

    private static final Codec<Map<UUID, List<Place>>> CODEC =
            Codec.unboundedMap(UUIDUtil.STRING_CODEC, Place.CODEC.listOf());

    /** Names of the formations of each owner, by their centre. */
    private final Map<UUID, Map<GlobalPos, Component>> byOwner = new HashMap<>();

    public static MissedAlerts of(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(new Factory<>(MissedAlerts::new, MissedAlerts::load), FILE);
    }

    public void add(UUID owner, GlobalPos core, Component name) {
        byOwner.computeIfAbsent(owner, key -> new LinkedHashMap<>()).put(core, name);
        setDirty();
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            of(player.server).tell(player);
        }
    }

    private void tell(ServerPlayer owner) {
        Map<GlobalPos, Component> missed = byOwner.remove(owner.getUUID());
        if (missed == null) {
            return;
        }
        setDirty();
        MutableComponent message = Component.translatable(MESSAGE, missed.size());
        missed.entrySet().stream().limit(MAX_NAMED).forEach(entry -> message.append("\n").append(
                Component.translatable(MESSAGE + ".one", entry.getValue(),
                        TeleportationInsight.placeName(entry.getKey()))));
        if (missed.size() > MAX_NAMED) {
            message.append("\n").append(Component.translatable(MESSAGE + ".more", missed.size() - MAX_NAMED));
        }
        owner.sendSystemMessage(message);
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        Map<UUID, List<Place>> saved = new HashMap<>();
        byOwner.forEach((owner, missed) -> saved.put(owner, missed.entrySet().stream()
                .map(entry -> new Place(entry.getKey(), entry.getValue())).toList()));
        tag.put(TAG, CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, registries), saved).getOrThrow());
        return tag;
    }

    private static MissedAlerts load(CompoundTag tag, HolderLookup.Provider registries) {
        MissedAlerts loaded = new MissedAlerts();
        CODEC.parse(RegistryOps.create(NbtOps.INSTANCE, registries), tag.getCompound(TAG)).result()
                .ifPresent(saved -> saved.forEach((owner, places) -> places.forEach(
                        place -> loaded.add(owner, place.core(), place.name()))));
        loaded.setDirty(false);
        return loaded;
    }
}
