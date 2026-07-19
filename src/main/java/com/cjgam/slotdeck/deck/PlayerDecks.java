package com.cjgam.slotdeck.deck;

public class PlayerDecks {

    private final Deck[] decks = new Deck[9];

    public PlayerDecks() {

        for (int i = 0; i < decks.length; i++) {
            decks[i] = new Deck();
        }
    }

    public Deck getDeck(int index) {
        return decks[index];
    }
}