package com.cjgam.slotdeck;

import com.cjgam.slotdeck.deck.Deck;
import com.cjgam.slotdeck.deck.DeckManager;
import com.cjgam.slotdeck.deck.PlayerDecks;
import com.cjgam.slotdeck.network.RequestDeckSyncPayload;
import com.cjgam.slotdeck.network.SelectDeckItemPayload;
import com.cjgam.slotdeck.network.SwapInventorySlotsPayload;
import com.cjgam.slotdeck.network.SyncDeckPayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import com.cjgam.slotdeck.network.SwapDeckSlotPayload;
import com.cjgam.slotdeck.network.SwapDecksPayload;
import com.cjgam.slotdeck.network.SwapDeckItemsPayload;
import com.cjgam.slotdeck.network.QuickMovePayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

public class SlotDeck implements ModInitializer {

	public static final String MOD_ID = "slotdeck";

	@Override
	public void onInitialize() {
		registerPayloads();
		registerServerReceivers();
		registerServerLifecycleEvents();
	}

	private static void registerServerLifecycleEvents() {
		ServerLifecycleEvents.SERVER_STOPPED.register(
				server -> DeckManager.clear()
		);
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

		PayloadTypeRegistry.serverboundPlay().register(
				RequestDeckSyncPayload.TYPE,
				RequestDeckSyncPayload.CODEC
		);

		PayloadTypeRegistry.clientboundPlay().register(
				SyncDeckPayload.TYPE,
				SyncDeckPayload.CODEC
		);
		PayloadTypeRegistry.serverboundPlay().register(
				SwapDeckSlotPayload.TYPE,
				SwapDeckSlotPayload.CODEC
		);
		PayloadTypeRegistry.serverboundPlay().register(
				SwapDecksPayload.TYPE,
				SwapDecksPayload.CODEC
		);
		PayloadTypeRegistry.serverboundPlay().register(
				SwapDeckItemsPayload.TYPE,
				SwapDeckItemsPayload.CODEC
		);
		PayloadTypeRegistry.serverboundPlay().register(
				QuickMovePayload.TYPE,
				QuickMovePayload.CODEC
		);
	}

	private static void registerServerReceivers() {
		ServerPlayNetworking.registerGlobalReceiver(
				SelectDeckItemPayload.TYPE,
				(payload, context) -> {
					ServerPlayer player = context.player();

					DeckManager.initialize(player);

					int deckIndex = payload.deckIndex();
					int selectedIndex = payload.selectedIndex();

					if (
							deckIndex < 0
									|| deckIndex >= PlayerDecks.DECK_COUNT
					) {
						return;
					}

					if (
							selectedIndex < 0
									|| selectedIndex >= Deck.SLOT_COUNT
					) {
						return;
					}

					PlayerDecks playerDecks =
							DeckManager.get(player);

					Deck deck =
							playerDecks.getDeck(deckIndex);

					/*
					 * Primero guardamos en el deck cualquier cambio
					 * que Minecraft haya realizado sobre la hotbar:
					 * consumo, durabilidad, cubetas, segunda mano, etc.
					 */
					DeckManager.syncHotbarToActiveDeck(
							player,
							deckIndex
					);

					/*
					 * Después cambiamos la posición activa.
					 */
					deck.setActiveIndex(selectedIndex);

					/*
					 * Finalmente mostramos el nuevo objeto activo
					 * en la hotbar.
					 */
					DeckManager.syncActiveItemToHotbar(
							player,
							deckIndex
					);

					sendDeck(
							player,
							deckIndex
					);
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

					/*
					 * Los slots 0–8 pertenecen exclusivamente a SlotDeck.
					 * El editor no puede colocar, retirar ni intercambiar
					 * objetos manualmente con la hotbar.
					 */
					if (fromSlot < PlayerDecks.DECK_COUNT
							|| toSlot < PlayerDecks.DECK_COUNT) {
						return;
					}

					Inventory inventory =
							context.player().getInventory();

					ItemStack fromStack =
							inventory.getItem(fromSlot);

					ItemStack toStack =
							inventory.getItem(toSlot);

					inventory.setItem(
							toSlot,
							fromStack.copy()
					);

					inventory.setItem(
							fromSlot,
							toStack.copy()
					);
					inventory.setChanged();
				}
		);
		ServerPlayNetworking.registerGlobalReceiver(
				RequestDeckSyncPayload.TYPE,
				(payload, context) -> {
					ServerPlayer player =
							context.player();

					DeckManager.initialize(player);

					int deckIndex =
							payload.deckIndex();

					if (
							deckIndex < 0
									|| deckIndex >= PlayerDecks.DECK_COUNT
					) {
						return;
					}

					DeckManager.syncHotbarToActiveDeck(
							player,
							deckIndex
					);

					sendDeck(
							player,
							deckIndex
					);
				}
		);
		ServerPlayNetworking.registerGlobalReceiver(
				SwapDeckSlotPayload.TYPE,
				(payload, context) -> {
					ServerPlayer player = context.player();

					DeckManager.initialize(player);

					int deckIndex = payload.deckIndex();
					int deckSlot = payload.deckSlot();
					int inventorySlot = payload.inventorySlot();

					if (deckIndex < 0
							|| deckIndex >= PlayerDecks.DECK_COUNT) {
						return;
					}

					if (deckSlot < 0
							|| deckSlot >= Deck.SLOT_COUNT) {
						return;
					}

					/*
					 * Solo se permite intercambiar con el inventario principal:
					 * slots 9–35. Los slots 0–8 pertenecen a los decks.
					 */
					if (inventorySlot < PlayerDecks.DECK_COUNT
							|| inventorySlot > 35) {
						return;
					}

					PlayerDecks playerDecks =
							DeckManager.get(player);

					Deck deck =
							playerDecks.getDeck(deckIndex);

					Inventory inventory =
							player.getInventory();

					/*
					 * Antes del intercambio, guardamos en el deck
					 * el estado real del objeto activo de la hotbar.
					 */
					DeckManager.syncHotbarToActiveDeck(
							player,
							deckIndex
					);

					ItemStack deckStack =
							deck.getItem(deckSlot).copy();

					ItemStack inventoryStack =
							inventory.getItem(inventorySlot).copy();

					deck.setItem(
							deckSlot,
							inventoryStack
					);

					inventory.setItem(
							inventorySlot,
							deckStack
					);

					inventory.setChanged();

					/*
					 * Si se modificó la posición activa, también debemos
					 * actualizar su representación en la hotbar.
					 *
					 * Esto evita que la copia anterior permanezca ahí
					 * y provoque una duplicación visual y real.
					 */
					if (deckSlot == deck.getActiveIndex()) {
						DeckManager.syncActiveItemToHotbar(
								player,
								deckIndex
						);
					} else {
						player.inventoryMenu.broadcastChanges();
					}

					sendDeck(
							player,
							deckIndex
					);
				}
		);
		ServerPlayNetworking.registerGlobalReceiver(
				SwapDecksPayload.TYPE,
				(payload, context) -> {
					ServerPlayer player =
							context.player();

					DeckManager.initialize(player);

					int firstDeck =
							payload.firstDeck();

					int secondDeck =
							payload.secondDeck();

					if (
							firstDeck < 0
									|| firstDeck >= PlayerDecks.DECK_COUNT
									|| secondDeck < 0
									|| secondDeck >= PlayerDecks.DECK_COUNT
									|| firstDeck == secondDeck
					) {
						return;
					}

					/*
					 * Guardamos primero cualquier cambio reciente
					 * que exista en las dos casillas de la hotbar.
					 */
					DeckManager.syncHotbarToActiveDeck(
							player,
							firstDeck
					);

					DeckManager.syncHotbarToActiveDeck(
							player,
							secondDeck
					);

					PlayerDecks playerDecks =
							DeckManager.get(player);

					playerDecks.swapDecks(
							firstDeck,
							secondDeck
					);

					/*
					 * Después del intercambio, cada casilla de la
					 * hotbar debe mostrar el objeto activo del nuevo deck.
					 */
					DeckManager.syncActiveItemToHotbar(
							player,
							firstDeck
					);

					DeckManager.syncActiveItemToHotbar(
							player,
							secondDeck
					);

					sendDeck(
							player,
							firstDeck
					);

					sendDeck(
							player,
							secondDeck
					);
				}
		);
		ServerPlayNetworking.registerGlobalReceiver(
				SwapDeckItemsPayload.TYPE,
				(payload, context) -> {
					ServerPlayer player =
							context.player();

					DeckManager.initialize(player);

					int deckIndex =
							payload.deckIndex();

					int firstSlot =
							payload.firstSlot();

					int secondSlot =
							payload.secondSlot();

					if (
							deckIndex < 0
									|| deckIndex >= PlayerDecks.DECK_COUNT
									|| firstSlot < 0
									|| firstSlot >= 5
									|| secondSlot < 0
									|| secondSlot >= 5
									|| firstSlot == secondSlot
					) {
						return;
					}

					/*
					 * Guardamos primero el estado real del objeto
					 * activo que se encuentra en la hotbar.
					 */
					DeckManager.syncHotbarToActiveDeck(
							player,
							deckIndex
					);

					PlayerDecks playerDecks =
							DeckManager.get(player);

					Deck deck =
							playerDecks.getDeck(deckIndex);

					deck.swapItems(
							firstSlot,
							secondSlot
					);

					/*
					 * Si movimos el objeto situado en la posición
					 * activa, actualizamos la hotbar.
					 */
					if (
							firstSlot == deck.getActiveIndex()
									|| secondSlot == deck.getActiveIndex()
					) {
						DeckManager.syncActiveItemToHotbar(
								player,
								deckIndex
						);
					} else {
						player.inventoryMenu.broadcastChanges();
					}

					sendDeck(
							player,
							deckIndex
					);
				}
		);
		ServerPlayNetworking.registerGlobalReceiver(
				QuickMovePayload.TYPE,
				(payload, context) -> {
					ServerPlayer player =
							context.player();

					DeckManager.initialize(player);

					int deckIndex =
							payload.deckIndex();

					int sourceArea =
							payload.sourceArea();

					int sourceSlot =
							payload.sourceSlot();

					if (
							deckIndex < 0
									|| deckIndex >= PlayerDecks.DECK_COUNT
					) {
						return;
					}

					if (
							sourceArea != QuickMovePayload.FROM_DECK
									&& sourceArea
									!= QuickMovePayload.FROM_INVENTORY
					) {
						return;
					}

					/*
					 * Guardamos primero cualquier cambio que haya
					 * ocurrido sobre el objeto activo de la hotbar.
					 */
					DeckManager.syncHotbarToActiveDeck(
							player,
							deckIndex
					);

					PlayerDecks playerDecks =
							DeckManager.get(player);

					Deck deck =
							playerDecks.getDeck(deckIndex);

					Inventory inventory =
							player.getInventory();

					if (sourceArea == QuickMovePayload.FROM_DECK) {
						if (
								sourceSlot < 0
										|| sourceSlot >= Deck.SLOT_COUNT
						) {
							return;
						}

						quickMoveDeckToInventory(
								deck,
								inventory,
								sourceSlot
						);
					} else {
						/*
						 * Solo permitimos el inventario principal:
						 * slots 9–35.
						 */
						if (
								sourceSlot < PlayerDecks.DECK_COUNT
										|| sourceSlot > 35
						) {
							return;
						}

						quickMoveInventoryToDeck(
								deck,
								inventory,
								sourceSlot
						);
					}

					inventory.setChanged();

					/*
					 * Siempre actualizamos la representación activa
					 * del deck en la hotbar.
					 */
					DeckManager.syncActiveItemToHotbar(
							player,
							deckIndex
					);

					player.inventoryMenu.broadcastChanges();

					sendDeck(
							player,
							deckIndex
					);
				}
		);
	}

	private static void quickMoveInventoryToDeck(
			Deck deck,
			Inventory inventory,
			int inventorySlot
	) {
		ItemStack remaining =
				inventory.getItem(inventorySlot).copy();

		if (remaining.isEmpty()) {
			return;
		}

		/*
		 * Primero combinamos con stacks compatibles.
		 */
		for (
				int deckSlot = 0;
				deckSlot < Deck.SLOT_COUNT;
				deckSlot++
		) {
			ItemStack target =
					deck.getItem(deckSlot);

			if (!canMergeStacks(target, remaining)) {
				continue;
			}

			int availableSpace =
					target.getMaxStackSize()
							- target.getCount();

			if (availableSpace <= 0) {
				continue;
			}

			int movedAmount =
					Math.min(
							availableSpace,
							remaining.getCount()
					);

			ItemStack updatedTarget =
					target.copy();

			updatedTarget.grow(movedAmount);
			remaining.shrink(movedAmount);

			deck.setItem(
					deckSlot,
					updatedTarget
			);

			if (remaining.isEmpty()) {
				break;
			}
		}

		/*
		 * Si todavía sobran objetos, buscamos
		 * la primera casilla vacía.
		 */
		if (!remaining.isEmpty()) {
			for (
					int deckSlot = 0;
					deckSlot < Deck.SLOT_COUNT;
					deckSlot++
			) {
				if (!deck.getItem(deckSlot).isEmpty()) {
					continue;
				}

				deck.setItem(
						deckSlot,
						remaining.copy()
				);

				remaining = ItemStack.EMPTY;
				break;
			}
		}

		inventory.setItem(
				inventorySlot,
				remaining
		);
	}

	private static void quickMoveDeckToInventory(
			Deck deck,
			Inventory inventory,
			int deckSlot
	) {
		ItemStack remaining =
				deck.getItem(deckSlot).copy();

		if (remaining.isEmpty()) {
			return;
		}

		/*
		 * Primero combinamos con stacks compatibles
		 * del inventario principal.
		 */
		for (
				int inventorySlot = PlayerDecks.DECK_COUNT;
				inventorySlot < 36;
				inventorySlot++
		) {
			ItemStack target =
					inventory.getItem(inventorySlot);

			if (!canMergeStacks(target, remaining)) {
				continue;
			}

			int availableSpace =
					target.getMaxStackSize()
							- target.getCount();

			if (availableSpace <= 0) {
				continue;
			}

			int movedAmount =
					Math.min(
							availableSpace,
							remaining.getCount()
					);

			ItemStack updatedTarget =
					target.copy();

			updatedTarget.grow(movedAmount);
			remaining.shrink(movedAmount);

			inventory.setItem(
					inventorySlot,
					updatedTarget
			);

			if (remaining.isEmpty()) {
				break;
			}
		}

		/*
		 * Si todavía sobran objetos, buscamos
		 * la primera casilla vacía del inventario.
		 */
		if (!remaining.isEmpty()) {
			for (
					int inventorySlot = PlayerDecks.DECK_COUNT;
					inventorySlot < 36;
					inventorySlot++
			) {
				if (!inventory.getItem(inventorySlot).isEmpty()) {
					continue;
				}

				inventory.setItem(
						inventorySlot,
						remaining.copy()
				);

				remaining = ItemStack.EMPTY;
				break;
			}
		}

		deck.setItem(
				deckSlot,
				remaining
		);
	}

	private static boolean canMergeStacks(
			ItemStack first,
			ItemStack second
	) {
		return !first.isEmpty()
				&& !second.isEmpty()
				&& ItemStack.isSameItemSameComponents(
				first,
				second
		)
				&& first.getCount()
				< first.getMaxStackSize();
	}

	private static void sendDeck(
			ServerPlayer player
	) {
		int deckIndex =
				player.getInventory()
						.getSelectedSlot();

		sendDeck(player, deckIndex);
	}

	private static void sendDeck(
			ServerPlayer player,
			int deckIndex
	) {
		if (deckIndex < 0
				|| deckIndex >= PlayerDecks.DECK_COUNT) {
			return;
		}

		PlayerDecks playerDecks =
				DeckManager.get(player);

		Deck deck =
				playerDecks.getDeck(deckIndex);

		ServerPlayNetworking.send(
				player,
				new SyncDeckPayload(
						deckIndex,
						deck.getItem(0).copy(),
						deck.getItem(1).copy(),
						deck.getItem(2).copy(),
						deck.getItem(3).copy(),
						deck.getItem(4).copy(),
						deck.getActiveIndex()
				)
		);
	}
}