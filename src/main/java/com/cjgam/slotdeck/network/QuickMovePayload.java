package com.cjgam.slotdeck.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record QuickMovePayload(
        int deckIndex,
        int sourceArea,
        int sourceSlot
) implements CustomPacketPayload {

    public static final int FROM_DECK = 0;
    public static final int FROM_INVENTORY = 1;

    public static final Identifier ID =
            Identifier.fromNamespaceAndPath(
                    "slotdeck",
                    "quick_move"
            );

    public static final Type<QuickMovePayload> TYPE =
            new Type<>(ID);

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            QuickMovePayload
            > CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            QuickMovePayload::deckIndex,

            ByteBufCodecs.INT,
            QuickMovePayload::sourceArea,

            ByteBufCodecs.INT,
            QuickMovePayload::sourceSlot,

            QuickMovePayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}