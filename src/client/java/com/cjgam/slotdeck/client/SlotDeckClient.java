package com.cjgam.slotdeck.client;

import com.cjgam.slotdeck.client.hud.SlotDeckHud;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.client.player.ClientHotbarScrollEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import com.cjgam.slotdeck.network.SelectDeckItemPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import com.cjgam.slotdeck.client.screen.SlotDeckScreen;
import com.cjgam.slotdeck.client.deck.ClientDeckState;
import com.cjgam.slotdeck.network.RequestDeckSyncPayload;
import com.cjgam.slotdeck.network.SyncDeckPayload;

public class SlotDeckClient implements ClientModInitializer {

	private static final KeyMapping.Category SLOTDECK_CATEGORY =
			KeyMapping.Category.register(
					Identifier.fromNamespaceAndPath(
							"slotdeck",
							"controls"
					)
			);

	private static KeyMapping openDeckKey;
	private static boolean wasKeyPressed;

	@Override
	public void onInitializeClient() {
		registerKeyMapping();
		registerClientReceivers();
		registerHud();
		registerHotbarScroll();
		registerClientTick();
	}

	private static void registerClientReceivers() {
		ClientPlayNetworking.registerGlobalReceiver(
				SyncDeckPayload.TYPE,
				(payload, context) -> {
					ClientDeckState.apply(payload);

					int deckIndex = payload.deckIndex();

					Minecraft client = context.client();

					if (client.gui.screen() instanceof SlotDeckScreen screen) {
						screen.refreshDeckFromState(deckIndex);
						screen.refreshInventoryFromPlayer();
					}

					SlotDeckHud.setSelectedIndex(
							ClientDeckState.getActiveIndex(deckIndex)
					);
				}
		);
	}

	private static void registerKeyMapping() {
		openDeckKey = KeyMappingHelper.registerKeyMapping(
				new KeyMapping(
						"key.slotdeck.open_deck",
						InputConstants.Type.KEYSYM,
						GLFW.GLFW_KEY_G,
						SLOTDECK_CATEGORY
				)
		);
	}

	private static void registerHud() {
		HudElementRegistry.addLast(
				Identifier.fromNamespaceAndPath(
						"slotdeck",
						"deck_menu"
				),
				(graphics, deltaTracker) ->
						SlotDeckHud.render(
								graphics,
								Minecraft.getInstance()
						)
		);
	}

	private static void registerHotbarScroll() {
		ClientHotbarScrollEvents.ALLOW.register(
				(
						inventory,
						currentSlot,
						newSlot,
						xOffset,
						yOffset
				) -> {
					if (!SlotDeckHud.isOpen()) {
						return true;
					}

					if (yOffset > 0.0D) {
						SlotDeckHud.selectPrevious();
					} else if (yOffset < 0.0D) {
						SlotDeckHud.selectNext();
					}

					/*
					 * Impide que Minecraft cambie la celda
					 * normal de la hotbar mientras SlotDeck
					 * está abierto.
					 */
					return false;
				}
		);
	}

	private static void registerClientTick() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) {
				SlotDeckHud.close();
				wasKeyPressed = false;
				return;
			}

			boolean keyPressed = openDeckKey.isDown();

			boolean shiftPressed =
					client.options.keyShift.isDown();

			if (keyPressed && !wasKeyPressed) {
				if (shiftPressed) {
					ClientPlayNetworking.send(
							new RequestDeckSyncPayload(
									client.player
											.getInventory()
											.getSelectedSlot()
							)
					);

					client.setScreenAndShow(
							new SlotDeckScreen()
					);
				} else {
					ClientPlayNetworking.send(
							new RequestDeckSyncPayload(
									client.player
											.getInventory()
											.getSelectedSlot()
							)
					);

					SlotDeckHud.open();
				}
			}

			if (!keyPressed && wasKeyPressed) {
				if (SlotDeckHud.isOpen()) {
					confirmSelection();
					SlotDeckHud.close();
				}
			}

			wasKeyPressed = keyPressed;
		});
	}

	private static void confirmSelection() {
		Minecraft client = Minecraft.getInstance();

		if (client.player == null) {
			return;
		}

		int selectedIndex =
				SlotDeckHud.getSelectedIndex();

		int deckIndex =
				client.player
						.getInventory()
						.getSelectedSlot();

		ClientPlayNetworking.send(
				new SelectDeckItemPayload(
						deckIndex,
						selectedIndex
				)
		);
	}
}