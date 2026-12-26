package net.ctd.ctdmod.sect;

import java.util.Comparator;
import java.util.Map;
import java.util.stream.Stream;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.combat.foe.DuelSkill;
import net.ctd.ctdmod.combat.foe.WanderingCultivator;
import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/**
 * A sect, from {@code data/<namespace>/ctdmod/sect/}.
 *
 * @param color   of the names of its members
 * @param path    the {@link net.ctd.ctdmod.combat.foe.path.CultivatorPath} they follow: it tells whom they attack
 * @param members who is met there, by rank
 */
public record Sect(TextColor color, ResourceLocation path, Map<String, Member> members) {
    /**
     * @param skill  how well they fight
     * @param style  of {@link net.ctd.ctdmod.combat.style.CombatStyles}; it tells their weapon
     * @param outfit what they wear
     */
    public record Member(DuelSkill skill, String style, ResourceLocation outfit) {
        private static final Codec<Member> CODEC = RecordCodecBuilder.create(in -> in.group(
                DuelSkill.CODEC.fieldOf("skill").forGetter(Member::skill),
                Codec.STRING.fieldOf("style").forGetter(Member::style),
                ResourceLocation.CODEC.fieldOf("outfit").forGetter(Member::outfit)).apply(in, Member::new));
    }

    public static final Codec<Sect> CODEC = RecordCodecBuilder.create(in -> in.group(
            TextColor.CODEC.fieldOf("color").forGetter(Sect::color),
            ResourceLocation.CODEC.fieldOf("path").forGetter(Sect::path),
            Codec.unboundedMap(Codec.STRING, Member.CODEC).fieldOf("members").forGetter(Sect::members)).apply(in, Sect::new));

    /** Always in the same order. */
    public static Stream<Holder.Reference<Sect>> all(HolderLookup.Provider registries) {
        return registries.lookupOrThrow(CTDRegistries.SECT).listElements().sorted(Comparator.comparing(sect -> sect.key().location()));
    }

    public static ResourceKey<Sect> key(ResourceLocation id) {
        return ResourceKey.create(CTDRegistries.SECT, id);
    }

    /** "Expert of Mount Hua": a rank named by its sect, that knows how its own name is told in each language. */
    public static Component title(ResourceLocation sect, String rank) {
        return Component.translatable("sect_rank.ctdmod." + rank, Component.translatable(sect.toLanguageKey("sect")));
    }

    /** Makes someone a member, if there is such a rank. */
    public static boolean enlist(WanderingCultivator one, Holder.Reference<Sect> sect, String rank) {
        Member member = sect.value().members().get(rank);
        if (member == null) {
            return false;
        }
        one.become(member.skill(), member.style());
        one.take(sect.value().path(), one.registryAccess().registryOrThrow(CTDRegistries.CULTIVATOR_PATH).getOptional(sect.value().path()).filter(path -> path.attacks() > 0).isPresent());
        one.join(new SectMember(sect.key().location(), rank));
        return true;
    }
}
