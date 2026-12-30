package net.ctd.ctdmod.season;

import io.netty.buffer.ByteBuf;
import net.ctd.ctdmod.CTDMod;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/** Server to clients: where the world is in the year. */
public record CalendarPayload(SkyCalendar calendar) implements CustomPacketPayload {
    public static final Type<CalendarPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(CTDMod.MODID, "calendar"));
    public static final StreamCodec<ByteBuf, CalendarPayload> STREAM_CODEC = SkyCalendar.STREAM_CODEC.map(CalendarPayload::new, CalendarPayload::calendar);

    @Override
    public Type<CalendarPayload> type() {
        return TYPE;
    }

    public static void handle(CalendarPayload told, IPayloadContext context) {
        context.enqueueWork(() -> Seasons.hear(told.calendar));
    }
}
