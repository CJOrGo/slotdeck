package com.cjgam.slotdeck.client.deck;

import com.cjgam.slotdeck.deck.Deck;
import com.cjgam.slotdeck.deck.PlayerDecks;
import com.cjgam.slotdeck.network.SyncDeckPayload;
import net.minecraft.world.item.ItemStack;

public final class ClientDeckState {

    private static final ItemStack[][] ITEMS =
            new ItemStack[
                    PlayerDecks.DECK_COUNT
                    ][Deck.SLOT_COUNT];

    private static final int[] ACTIVE_INDICES =
            new int[PlayerDecks.DECK_COUNT];

    static {
        clear();
    }

    private ClientDeckState() {
    }

    public static void apply(
            SyncDeckPayload payload
    ) {
        int deckIndex = payload.deckIndex();

        if (!isValidDeck(deckIndex)) {
            return;
        }

        ITEMS[deckIndex][0] =
                payload.slot0().copy();

        ITEMS[deckIndex][1] =
                payload.slot1().copy();

        ITEMS[deckIndex][2] =
                payload.slot2().copy();

        ITEMS[deckIndex][3] =
                payload.slot3().copy();

        ITEMS[deckIndex][4] =
                payload.slot4().copy();

        ACTIVE_INDICES[deckIndex] =
                payload.activeIndex();
    }

    public static ItemStack getItem(
            int deckIndex,
            int slotIndex
    ) {
        if (!isValidDeck(deckIndex)
                || !isValidSlot(slotIndex)) {
            return ItemStack.EMPTY;
        }

        ItemStack stack =
                ITEMS[deckIndex][slotIndex];

        return stack == null
                ? ItemStack.EMPTY
                : stack;
    }

    public static int getActiveIndex(
            int deckIndex
    ) {
        if (!isValidDeck(deckIndex)) {
            return 0;
        }

        return ACTIVE_INDICES[deckIndex];
    }

    public static void setItem(
            int deckIndex,
            int slotIndex,
            ItemStack stack
    ) {
        if (
                !isValidDeck(deckIndex)
                        || !isValidSlot(slotIndex)
        ) {
            return;
        }

        ITEMS[deckIndex][slotIndex] =
                stack == null
                        ? ItemStack.EMPTY
                        : stack.copy();
    }

    public static void swapDecks(
            int firstDeck,
            int secondDeck
    ) {
        if (
                !isValidDeck(firstDeck)
                        || !isValidDeck(secondDeck)
                        || firstDeck == secondDeck
        ) {
            return;
        }

        ItemStack[] temporaryItems =
                ITEMS[firstDeck];

        ITEMS[firstDeck] =
                ITEMS[secondDeck];

        ITEMS[secondDeck] =
                temporaryItems;

        int temporaryActiveIndex =
                ACTIVE_INDICES[firstDeck];

        ACTIVE_INDICES[firstDeck] =
                ACTIVE_INDICES[secondDeck];

        ACTIVE_INDICES[secondDeck] =
                temporaryActiveIndex;
    }

    public static void swapItems(
            int deckIndex,
            int firstSlot,
            int secondSlot
    ) {
        if (
                !isValidDeck(deckIndex)
                        || firstSlot < 0
                        || firstSlot >= ITEMS[deckIndex].length
                        || secondSlot < 0
                        || secondSlot >= ITEMS[deckIndex].length
                        || firstSlot == secondSlot
        ) {
            return;
        }

        ItemStack temporary =
                ITEMS[deckIndex][firstSlot];

        ITEMS[deckIndex][firstSlot] =
                ITEMS[deckIndex][secondSlot];

        ITEMS[deckIndex][secondSlot] =
                temporary;
    }

    public static void clear() {
        for (int deckIndex = 0;
             deckIndex < ITEMS.length;
             deckIndex++) {

            for (int slotIndex = 0;
                 slotIndex < ITEMS[deckIndex].length;
                 slotIndex++) {

                ITEMS[deckIndex][slotIndex] =
                        ItemStack.EMPTY;
            }

            ACTIVE_INDICES[deckIndex] = 0;
        }
    }

    private static boolean isValidDeck(
            int deckIndex
    ) {
        return deckIndex >= 0
                && deckIndex < ITEMS.length;
    }

    private static boolean isValidSlot(
            int slotIndex
    ) {
        return slotIndex >= 0
                && slotIndex < Deck.SLOT_COUNT;
    }
}