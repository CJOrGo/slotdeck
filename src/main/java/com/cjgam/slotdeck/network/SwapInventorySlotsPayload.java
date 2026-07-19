package com.cjgam.slotdeck.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

public record SwapInventorySlotsPayload(
        int fromSlot,
        int toSlot
) implements CustomPacketPayload {

    public static final Identifier ID =
            Identifier.fromNamespaceAndPath(
                    "slotdeck",
                    "swap_inventory_slots"
            );

    public static final Type<SwapInventorySlotsPayload> TYPE =
            new Type<>(ID);

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            SwapInventorySlotsPayload
            > CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            SwapInventorySlotsPayload::fromSlot,
            ByteBufCodecs.INT,
            SwapInventorySlotsPayload::toSlot,
            SwapInventorySlotsPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}