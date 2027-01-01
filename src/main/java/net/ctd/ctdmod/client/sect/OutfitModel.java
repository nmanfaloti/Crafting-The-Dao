package net.ctd.ctdmod.client.sect;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.StreamSupport;

import org.jetbrains.annotations.Nullable;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import net.ctd.ctdmod.CTDMod;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;

/** The volumes of an outfit, from {@code assets/<namespace>/outfits/}: made by {@code tools/outfits/sects/export.py}, and read when first seen. */
final class OutfitModel {
    private static final Map<EquipmentSlot, String> NAMES = Map.of(EquipmentSlot.HEAD, "head", EquipmentSlot.CHEST, "chest", EquipmentSlot.LEGS, "legs", EquipmentSlot.FEET, "feet");
    /** The hair and the beard of whoever was born in it. */
    private static final String PERSON = "person";
    private static final Map<ResourceLocation, Optional<OutfitModel>> READ = new HashMap<>();

    private final Map<EquipmentSlot, OutfitPiece> pieces = new EnumMap<>(EquipmentSlot.class);
    @Nullable
    private final OutfitPiece person;

    private OutfitModel(JsonObject json) {
        float size = GsonHelper.getAsFloat(json, "size");
        List<OutfitFloat> floats = StreamSupport.stream(GsonHelper.getAsJsonArray(json, "floats", new JsonArray()).spliterator(), false).map(each -> OutfitFloat.read(each.getAsJsonObject())).toList();
        OutfitCape cape = json.has("cape") ? new OutfitCape(GsonHelper.getAsFloat(json, "cape")) : null;
        NAMES.forEach((slot, name) -> {
            if (json.has(name)) {
                pieces.put(slot, new OutfitPiece(GsonHelper.getAsJsonArray(json, name), size, floats, slot == EquipmentSlot.CHEST ? cape : null));
            }
        });
        person = json.has(PERSON) ? new OutfitPiece(GsonHelper.getAsJsonArray(json, PERSON), size, floats, null) : null;
    }

    static void register(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) resources -> {
            READ.values().forEach(model -> model.ifPresent(OutfitModel::forget));
            READ.clear();
        });
    }

    static Optional<OutfitModel> of(ResourceLocation outfit) {
        return READ.computeIfAbsent(outfit, id -> read(Minecraft.getInstance().getResourceManager(), id));
    }

    private static Optional<OutfitModel> read(ResourceManager resources, ResourceLocation outfit) {
        Optional<Resource> file = resources.getResource(outfit.withPath(path -> "outfits/" + path + ".json"));
        if (file.isEmpty()) {
            CTDMod.LOGGER.error("There is no model for the outfit {}", outfit);
            return Optional.empty();
        }
        try (BufferedReader reader = file.get().openAsReader()) {
            return Optional.of(new OutfitModel(GsonHelper.parse(reader)));
        } catch (IOException | RuntimeException e) {
            CTDMod.LOGGER.error("Could not read the model of the outfit {}", outfit, e);
            return Optional.empty();
        }
    }

    @Nullable
    OutfitPiece piece(EquipmentSlot slot) {
        return pieces.get(slot);
    }

    private void forget() {
        pieces.values().forEach(OutfitPiece::forget);
        if (person != null) {
            person.forget();
        }
    }

    Iterable<OutfitPiece> pieces() {
        return pieces.values();
    }

    @Nullable
    OutfitPiece person() {
        return person;
    }
}
