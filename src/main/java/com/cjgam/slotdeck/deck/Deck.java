package com.cjgam.slotdeck.deck;

import net.minecraft.world.item.ItemStack;

public final class Deck {

    public static final int SLOT_COUNT = 5;

    private final ItemStack[] items =
            new ItemStack[SLOT_COUNT];

    private int activeIndex;

    public Deck() {
        for (int index = 0; index < items.length; index++) {
            items[index] = ItemStack.EMPTY;
        }
    }

    public ItemStack getItem(int index) {
        checkIndex(index);
        return items[index];
    }

    public void setItem(int index, ItemStack stack) {
        checkIndex(index);

        items[index] = stack == null
                ? ItemStack.EMPTY
                : stack;
    }

    public int getActiveIndex() {
        return activeIndex;
    }

    public void setActiveIndex(int activeIndex) {
        checkIndex(activeIndex);
        this.activeIndex = activeIndex;
    }

    public ItemStack getActiveItem() {
        return items[activeIndex];
    }

    private static void checkIndex(int index) {
        if (index < 0 || index >= SLOT_COUNT) {
            throw new IndexOutOfBoundsException(
                    "Índice de deck inválido: " + index
            );
        }
    }

    public void swapItems(
            int firstSlot,
            int secondSlot
    ) {
        if (
                firstSlot < 0
                        || firstSlot >= items.length
                        || secondSlot < 0
                        || secondSlot >= items.length
                        || firstSlot == secondSlot
        ) {
            return;
        }

        ItemStack temporary =
                items[firstSlot];

        items[firstSlot] =
                items[secondSlot];

        items[secondSlot] =
                temporary;
    }
}