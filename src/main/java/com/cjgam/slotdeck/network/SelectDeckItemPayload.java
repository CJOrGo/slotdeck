package com.cjgam.slotdeck.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SelectDeckItemPayload(
        int deckIndex,
        int selectedIndex
) implements CustomPacketPayload {

    public static final Identifier ID =
            Identifier.fromNamespaceAndPath(
                    "slotdeck",
                    "select_deck_item"
            );

    public static final Type<SelectDeckItemPayload> TYPE =
            new Type<>(ID);

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            SelectDeckItemPayload
            > CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            SelectDeckItemPayload::deckIndex,

            ByteBufCodecs.INT,
            SelectDeckItemPayload::selectedIndex,

            SelectDeckItemPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}