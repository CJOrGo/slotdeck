package com.cjgam.slotdeck.network;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

public record SyncDeckPayload(
        int deckIndex,
        ItemStack slot0,
        ItemStack slot1,
        ItemStack slot2,
        ItemStack slot3,
        ItemStack slot4,
        int activeIndex
) implements CustomPacketPayload {

    public static final Identifier ID =
            Identifier.fromNamespaceAndPath(
                    "slotdeck",
                    "sync_deck"
            );

    public static final Type<SyncDeckPayload> TYPE =
            new Type<>(ID);

    /*
     * Codec auxiliar que agrupa los cinco objetos.
     * Esto evita pasar siete campos directamente
     * a StreamCodec.composite().
     */
    private static final StreamCodec<
            RegistryFriendlyByteBuf,
            DeckItems
            > ITEMS_CODEC = StreamCodec.composite(
            ItemStack.OPTIONAL_STREAM_CODEC,
            DeckItems::slot0,

            ItemStack.OPTIONAL_STREAM_CODEC,
            DeckItems::slot1,

            ItemStack.OPTIONAL_STREAM_CODEC,
            DeckItems::slot2,

            ItemStack.OPTIONAL_STREAM_CODEC,
            DeckItems::slot3,

            ItemStack.OPTIONAL_STREAM_CODEC,
            DeckItems::slot4,

            DeckItems::new
    );

    public static final StreamCodec<
            RegistryFriendlyByteBuf,
            SyncDeckPayload
            > CODEC = StreamCodec.composite(
            ByteBufCodecs.INT,
            SyncDeckPayload::deckIndex,

            ITEMS_CODEC,
            SyncDeckPayload::items,

            ByteBufCodecs.INT,
            SyncDeckPayload::activeIndex,

            (deckIndex, items, activeIndex) ->
                    new SyncDeckPayload(
                            deckIndex,
                            items.slot0(),
                            items.slot1(),
                            items.slot2(),
                            items.slot3(),
                            items.slot4(),
                            activeIndex
                    )
    );

    private DeckItems items() {
        return new DeckItems(
                slot0,
                slot1,
                slot2,
                slot3,
                slot4
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private record DeckItems(
            ItemStack slot0,
            ItemStack slot1,
            ItemStack slot2,
            ItemStack slot3,
            ItemStack slot4
    ) {
    }
}