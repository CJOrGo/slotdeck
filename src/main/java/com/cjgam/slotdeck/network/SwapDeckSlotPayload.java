package com.cjgam.slotdeck.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SwapDeckSlotPayload(
        int deckIndex,
        int deckSlot,
        int inventorySlot
) implements CustomPacketPayload {

    public static final Identifier ID =
            Identifier.fromNamespaceAndPath(
                    "slotdeck",
                    "swap_deck_slot"
            );

    public static final Type<SwapDeckSlotPayload> TYPE =
            new Type<>(ID);

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            SwapDeckSlotPayload
            > CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            SwapDeckSlotPayload::deckIndex,

            ByteBufCodecs.INT,
            SwapDeckSlotPayload::deckSlot,

            ByteBufCodecs.INT,
            SwapDeckSlotPayload::inventorySlot,

            SwapDeckSlotPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}