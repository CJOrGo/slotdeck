package com.cjgam.slotdeck.deck;

import net.minecraft.world.item.ItemStack;

public final class PlayerDecks {

    public static final int DECK_COUNT = 9;

    private final Deck[] decks =
            new Deck[DECK_COUNT];

    /*
     * Copia temporal del estado anterior de la hotbar.
     * No necesita guardarse en los datos del mundo.
     */
    private final ItemStack[] lastHotbar =
            new ItemStack[DECK_COUNT];

    private boolean initialized;
    private boolean hotbarSnapshotInitialized;

    public PlayerDecks() {
        for (int index = 0; index < decks.length; index++) {
            decks[index] = new Deck();
        }

        for (
                int index = 0;
                index < lastHotbar.length;
                index++
        ) {
            lastHotbar[index] = ItemStack.EMPTY;
        }
    }

    public Deck getDeck(int index) {
        if (index < 0 || index >= decks.length) {
            throw new IndexOutOfBoundsException(
                    "Índice de hotbar inválido: " + index
            );
        }

        return decks[index];
    }

    public ItemStack getLastHotbar(int slot) {
        if (slot < 0 || slot >= lastHotbar.length) {
            throw new IndexOutOfBoundsException(
                    "Índice de hotbar inválido: " + slot
            );
        }

        return lastHotbar[slot];
    }

    public void setLastHotbar(
            int slot,
            ItemStack stack
    ) {
        if (slot < 0 || slot >= lastHotbar.length) {
            throw new IndexOutOfBoundsException(
                    "Índice de hotbar inválido: " + slot
            );
        }

        lastHotbar[slot] = stack.copy();
    }

    public boolean isHotbarSnapshotInitialized() {
        return hotbarSnapshotInitialized;
    }

    public void setHotbarSnapshotInitialized(
            boolean initialized
    ) {
        this.hotbarSnapshotInitialized = initialized;
    }

    public boolean isInitialized() {
        return initialized;
    }

    public void setInitialized(boolean initialized) {
        this.initialized = initialized;
    }

    public void swapDecks(
            int firstIndex,
            int secondIndex
    ) {
        if (
                firstIndex < 0
                        || firstIndex >= decks.length
                        || secondIndex < 0
                        || secondIndex >= decks.length
        ) {
            return;
        }

        if (firstIndex == secondIndex) {
            return;
        }

        Deck temporary =
                decks[firstIndex];

        decks[firstIndex] =
                decks[secondIndex];

        decks[secondIndex] =
                temporary;
    }
}