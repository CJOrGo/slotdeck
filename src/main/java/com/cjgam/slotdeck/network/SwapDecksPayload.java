package com.cjgam.slotdeck.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SwapDecksPayload(
        int firstDeck,
        int secondDeck
) implements CustomPacketPayload {

    public static final Identifier ID =
            Identifier.fromNamespaceAndPath(
                    "slotdeck",
                    "swap_decks"
            );

    public static final Type<SwapDecksPayload> TYPE =
            new Type<>(ID);

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            SwapDecksPayload
            > CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            SwapDecksPayload::firstDeck,
            ByteBufCodecs.INT,
            SwapDecksPayload::secondDeck,
            SwapDecksPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}