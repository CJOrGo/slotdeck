package com.cjgam.slotdeck.deck;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class DeckManager {

    private static final String DECKS_KEY =
            "slotdeck_decks";

    private static final Map<UUID, PlayerDecks> PLAYER_DECKS =
            new HashMap<>();

    private DeckManager() {
    }

    public static PlayerDecks get(ServerPlayer player) {
        return PLAYER_DECKS.computeIfAbsent(
                player.getUUID(),
                uuid -> new PlayerDecks()
        );
    }

    public static void remove(ServerPlayer player) {
        PLAYER_DECKS.remove(player.getUUID());
    }

    public static void clear() {
        PLAYER_DECKS.clear();
    }

    public static void initialize(ServerPlayer player) {
        PlayerDecks playerDecks = get(player);

        if (playerDecks.isInitialized()) {
            return;
        }

        /*
         * Migración temporal:
         * toma los antiguos slots 9–13 y los coloca
         * solamente en el primer deck.
         *
         * Cuando ya existen datos guardados, este bloque
         * no vuelve a ejecutarse.
         */
        Deck deck = playerDecks.getDeck(0);

        for (int slot = 0; slot < Deck.SLOT_COUNT; slot++) {
            deck.setItem(
                    slot,
                    player.getInventory()
                            .getItem(9 + slot)
                            .copy()
            );
        }

        playerDecks.setInitialized(true);
    }

    public static void save(
            ServerPlayer player,
            ValueOutput output
    ) {
        PlayerDecks playerDecks = get(player);

        ValueOutput.ValueOutputList deckList =
                output.childrenList(DECKS_KEY);

        for (
                int deckIndex = 0;
                deckIndex < PlayerDecks.DECK_COUNT;
                deckIndex++
        ) {
            Deck deck =
                    playerDecks.getDeck(deckIndex);

            ValueOutput deckOutput =
                    deckList.addChild();

            deckOutput.putInt(
                    "deck_index",
                    deckIndex
            );

            deckOutput.putInt(
                    "active_index",
                    deck.getActiveIndex()
            );

            ValueOutput.ValueOutputList slotList =
                    deckOutput.childrenList("slots");

            for (
                    int slotIndex = 0;
                    slotIndex < Deck.SLOT_COUNT;
                    slotIndex++
            ) {
                ValueOutput slotOutput =
                        slotList.addChild();

                slotOutput.putInt(
                        "slot_index",
                        slotIndex
                );

                ItemStack stack =
                        deck.getItem(slotIndex);

                /*
                 * No necesitamos guardar espacios vacíos.
                 */
                if (!stack.isEmpty()) {
                    slotOutput.store(
                            "stack",
                            ItemStack.CODEC,
                            stack
                    );
                }
            }
        }
    }

    public static void load(
            ServerPlayer player,
            ValueInput input
    ) {
        PlayerDecks playerDecks =
                new PlayerDecks();

        boolean foundSavedDecks = false;

        for (
                ValueInput deckInput
                : input.childrenListOrEmpty(DECKS_KEY)
        ) {
            int deckIndex =
                    deckInput.getInt("deck_index")
                            .orElse(-1);

            if (
                    deckIndex < 0
                            || deckIndex >= PlayerDecks.DECK_COUNT
            ) {
                continue;
            }

            foundSavedDecks = true;

            Deck deck =
                    playerDecks.getDeck(deckIndex);

            int activeIndex =
                    deckInput.getInt("active_index")
                            .orElse(0);

            if (
                    activeIndex >= 0
                            && activeIndex < Deck.SLOT_COUNT
            ) {
                deck.setActiveIndex(activeIndex);
            }

            for (
                    ValueInput slotInput
                    : deckInput.childrenListOrEmpty("slots")
            ) {
                int slotIndex =
                        slotInput.getInt("slot_index")
                                .orElse(-1);

                if (
                        slotIndex < 0
                                || slotIndex >= Deck.SLOT_COUNT
                ) {
                    continue;
                }

                ItemStack stack =
                        slotInput.read(
                                "stack",
                                ItemStack.CODEC
                        ).orElse(ItemStack.EMPTY);

                deck.setItem(
                        slotIndex,
                        stack.copy()
                );
            }
        }

        /*
         * Si había datos guardados, evita que initialize()
         * vuelva a copiar los antiguos slots 9–13.
         *
         * Si no había datos, initialize() realizará una sola
         * migración del sistema anterior.
         */
        playerDecks.setInitialized(foundSavedDecks);

        PLAYER_DECKS.put(
                player.getUUID(),
                playerDecks
        );
    }

    public static void syncHotbarToActiveDeck(
            ServerPlayer player,
            int deckIndex
    ) {
        if (
                deckIndex < 0
                        || deckIndex >= PlayerDecks.DECK_COUNT
        ) {
            return;
        }

        PlayerDecks playerDecks =
                get(player);

        Deck deck =
                playerDecks.getDeck(deckIndex);

        int activeIndex =
                deck.getActiveIndex();

        ItemStack hotbarStack =
                player.getInventory()
                        .getItem(deckIndex)
                        .copy();

        deck.setItem(
                activeIndex,
                hotbarStack
        );
    }

    public static void syncActiveItemToHotbar(
            ServerPlayer player,
            int deckIndex
    ) {
        if (
                deckIndex < 0
                        || deckIndex >= PlayerDecks.DECK_COUNT
        ) {
            return;
        }

        PlayerDecks playerDecks =
                get(player);

        Deck deck =
                playerDecks.getDeck(deckIndex);

        ItemStack activeStack =
                deck.getItem(
                        deck.getActiveIndex()
                ).copy();

        player.getInventory().setItem(
                deckIndex,
                activeStack
        );

        player.getInventory().setChanged();
        player.inventoryMenu.broadcastChanges();
    }
}