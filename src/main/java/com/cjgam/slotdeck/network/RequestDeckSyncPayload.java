package com.cjgam.slotdeck.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record RequestDeckSyncPayload(
        int deckIndex
) implements CustomPacketPayload {

    public static final Identifier ID =
            Identifier.fromNamespaceAndPath(
                    "slotdeck",
                    "request_deck_sync"
            );

    public static final Type<RequestDeckSyncPayload> TYPE =
            new Type<>(ID);

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            RequestDeckSyncPayload
            > CODEC = StreamCodec.of(
            (buffer, payload) ->
                    buffer.writeVarInt(payload.deckIndex()),
            buffer ->
                    new RequestDeckSyncPayload(
                            buffer.readVarInt()
                    )
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}