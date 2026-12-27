package net.ctd.ctdmod.skill;

import java.util.List;
import java.util.Optional;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** The skills of the datapacks, by name. */
public final class Skills {
    private Skills() {
    }

    public static Optional<Skill> get(RegistryAccess registries, ResourceLocation id) {
        return registries.registryOrThrow(CTDRegistries.SKILL).getOptional(id);
    }

    /** All of them, those of the lowest realms first. */
    public static List<ResourceLocation> all(RegistryAccess registries) {
        var skills = registries.registryOrThrow(CTDRegistries.SKILL);
        return skills.keySet().stream().sorted((one, other) -> {
            int realms = Integer.compare(skills.get(one).realm(), skills.get(other).realm());
            return realms != 0 ? realms : one.compareTo(other);
        }).toList();
    }

    /** Those that anyone may come across: no sect keeps them. */
    public static List<ResourceLocation> common(RegistryAccess registries) {
        return all(registries).stream().filter(id -> get(registries, id).filter(skill -> skill.sect().isEmpty()).isPresent()).toList();
    }

    public static Component title(ResourceLocation id) {
        return Component.translatable(id.toLanguageKey("skill"));
    }

    public static Component description(ResourceLocation id) {
        return Component.translatable(id.toLanguageKey("skill", "desc"));
    }
}
