package dev.pvphud.net;

import java.util.UUID;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

/** Only the server can supply these counts. There is intentionally no C2S request payload. */
public record AppleCountsPayload(UUID playerId, int golden, int enchanted) implements CustomPayload {
    public static final Id<AppleCountsPayload> ID = new Id<>(Identifier.of("pvphud", "apple_counts"));
    public static final PacketCodec<RegistryByteBuf, AppleCountsPayload> CODEC = PacketCodec.of(
        (value, buf) -> {
            buf.writeLong(value.playerId().getMostSignificantBits());
            buf.writeLong(value.playerId().getLeastSignificantBits());
            buf.writeInt(value.golden());
            buf.writeInt(value.enchanted());
        },
        buf -> new AppleCountsPayload(
            new UUID(buf.readLong(), buf.readLong()),
            buf.readInt(),
            buf.readInt()
        )
    );

    @Override public Id<? extends CustomPayload> getId() { return ID; }
}
