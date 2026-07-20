package com.cjgam.slotdeck.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SwapDeckItemsPayload(
        int deckIndex,
        int firstSlot,
        int secondSlot
) implements CustomPacketPayload {

    public static final Identifier ID =
            Identifier.fromNamespaceAndPath(
                    "slotdeck",
                    "swap_deck_items"
            );

    public static final Type<SwapDeckItemsPayload> TYPE =
            new Type<>(ID);

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            SwapDeckItemsPayload
            > CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            SwapDeckItemsPayload::deckIndex,
            ByteBufCodecs.INT,
            SwapDeckItemsPayload::firstSlot,
            ByteBufCodecs.INT,
            SwapDeckItemsPayload::secondSlot,
            SwapDeckItemsPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}