package com.cjgam.slotdeck;

import com.cjgam.slotdeck.network.SelectDeckItemPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import com.cjgam.slotdeck.network.SwapInventorySlotsPayload;

public class SlotDeck implements ModInitializer {

	public static final String MOD_ID = "slotdeck";

	/*
	 * Los espacios 9–13 del inventario serán utilizados
	 * temporalmente como las cinco posiciones del deck.
	 */
	private static final int FIRST_DECK_SLOT = 9;
	private static final int DECK_SIZE = 5;

	@Override
	public void onInitialize() {
		registerPayloads();
		registerServerReceivers();
	}

	private static void registerPayloads() {
		PayloadTypeRegistry.serverboundPlay().register(
				SelectDeckItemPayload.TYPE,
				SelectDeckItemPayload.CODEC
		);
		PayloadTypeRegistry.serverboundPlay().register(
				SwapInventorySlotsPayload.TYPE,
				SwapInventorySlotsPayload.CODEC
		);
	}

	private static void registerServerReceivers() {
		ServerPlayNetworking.registerGlobalReceiver(
				SelectDeckItemPayload.TYPE,
				(payload, context) -> {
					int deckIndex = payload.deckIndex();

					/*
					 * Nunca confiar directamente en información
					 * enviada por el cliente.
					 */
					if (deckIndex < 0 || deckIndex >= DECK_SIZE) {
						return;
					}

					Inventory inventory =
							context.player().getInventory();

					int hotbarSlot =
							inventory.getSelectedSlot();

					int deckSlot =
							FIRST_DECK_SLOT + deckIndex;

					ItemStack hotbarStack =
							inventory.getItem(hotbarSlot);

					ItemStack deckStack =
							inventory.getItem(deckSlot);

					/*
					 * Intercambio real:
					 *
					 * Hotbar → espacio del deck
					 * Deck   → hotbar
					 */
					inventory.setItem(
							hotbarSlot,
							deckStack
					);

					inventory.setItem(
							deckSlot,
							hotbarStack
					);

					inventory.setChanged();
				}
		);
		ServerPlayNetworking.registerGlobalReceiver(
				SwapInventorySlotsPayload.TYPE,
				(payload, context) -> {
					int fromSlot = payload.fromSlot();
					int toSlot = payload.toSlot();

					/*
					 * El inventario normal utiliza los índices 0–35:
					 * 0–8  = hotbar
					 * 9–35 = inventario principal
					 */
					if (fromSlot < 0 || fromSlot > 35) {
						return;
					}

					if (toSlot < 0 || toSlot > 35) {
						return;
					}

					if (fromSlot == toSlot) {
						return;
					}

					Inventory inventory =
							context.player().getInventory();

					ItemStack fromStack =
							inventory.getItem(fromSlot);

					ItemStack toStack =
							inventory.getItem(toSlot);

					inventory.setItem(toSlot, fromStack);
					inventory.setItem(fromSlot, toStack);
					inventory.setChanged();
				}
		);
	}
}