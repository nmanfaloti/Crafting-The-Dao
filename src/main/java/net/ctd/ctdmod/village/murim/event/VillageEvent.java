package net.ctd.ctdmod.village.murim.event;

import java.util.Optional;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.ctd.ctdmod.core.definition.CTDRegistries;
import net.ctd.ctdmod.village.murim.folk.Village;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;

/** Something that happens in a village from time to time, from {@code data/<namespace>/ctdmod/village_event/}. */
public interface VillageEvent {
    Codec<VillageEvent> CODEC = Codec.lazyInitialized(() -> CTDRegistries.VILLAGE_EVENT_TYPES.byNameCodec().dispatch(VillageEvent::type, EventType::rules));

    /**
     * @param kind  how often it comes next to the others is told by {@link Calendar#kinds}
     * @param omen  a word for {@code news} in the talks, on the day before
     * @param from  until times of the day between which it can begin
     */
    record Timing(String kind, Optional<String> omen, int from, int until) {
        public static final MapCodec<Timing> CODEC = RecordCodecBuilder.mapCodec(in -> in.group(
                Codec.STRING.fieldOf("kind").forGetter(Timing::kind),
                Codec.STRING.optionalFieldOf("omen").forGetter(Timing::omen),
                Codec.intRange(0, 23999).fieldOf("from").forGetter(Timing::from),
                Codec.intRange(0, 24000).fieldOf("until").forGetter(Timing::until)).apply(in, Timing::new));
    }

    EventType type();

    Timing timing();

    /** Whether it can come to a village of this size: see {@link Calendar#sizes}. */
    boolean suits(String size);

    /** Nothing if it cannot begin now. */
    Optional<Happening> begin(ServerLevel level, Village village, ResourceLocation name);

    /** What is left of it when nobody was there. */
    Optional<Aftermath> missed(ServerLevel level, Village village);

    static Optional<VillageEvent> of(RegistryAccess registries, ResourceLocation name) {
        return registries.registryOrThrow(CTDRegistries.VILLAGE_EVENT).getOptional(name);
    }
}
