package com.cjgam.slotdeck.mixin;

import com.cjgam.slotdeck.deck.DeckManager;
import com.cjgam.slotdeck.deck.PlayerDecks;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
public abstract class PlayerMixin {

    @Inject(
            method = "addAdditionalSaveData",
            at = @At("TAIL")
    )
    private void slotdeck$saveDecks(
            ValueOutput output,
            CallbackInfo ci
    ) {
        Object currentPlayer = this;

        if (
                currentPlayer
                        instanceof ServerPlayer serverPlayer
        ) {
            DeckManager.save(
                    serverPlayer,
                    output
            );
        }
    }

    @Inject(
            method = "readAdditionalSaveData",
            at = @At("TAIL")
    )
    private void slotdeck$loadDecks(
            ValueInput input,
            CallbackInfo ci
    ) {
        Object currentPlayer = this;

        if (
                currentPlayer
                        instanceof ServerPlayer serverPlayer
        ) {
            DeckManager.load(
                    serverPlayer,
                    input
            );
        }
    }

    @Inject(
            method = "tick",
            at = @At("TAIL")
    )
    private void slotdeck$watchHotbar(
            CallbackInfo ci
    ) {
        Player player =
                (Player) (Object) this;

        if (
                !(player
                        instanceof ServerPlayer serverPlayer)
        ) {
            return;
        }

        PlayerDecks playerDecks =
                DeckManager.get(serverPlayer);

        Inventory inventory =
                serverPlayer.getInventory();

        /*
         * Durante el primer tick únicamente tomamos una
         * fotografía de la hotbar.
         *
         * Esto evita que los objetos visibles de la hotbar
         * sobrescriban los decks inmediatamente después
         * de cargar al jugador.
         */
        if (!playerDecks.isHotbarSnapshotInitialized()) {
            for (
                    int slot = 0;
                    slot < PlayerDecks.DECK_COUNT;
                    slot++
            ) {
                playerDecks.setLastHotbar(
                        slot,
                        inventory.getItem(slot)
                );
            }

            playerDecks.setHotbarSnapshotInitialized(true);
            return;
        }

        /*
         * Cada espacio de la hotbar representa un deck.
         * Si cambia el espacio 3, actualizamos el deck 3;
         * no solamente el deck actualmente seleccionado.
         */
        for (
                int slot = 0;
                slot < PlayerDecks.DECK_COUNT;
                slot++
        ) {
            ItemStack current =
                    inventory.getItem(slot);

            ItemStack previous =
                    playerDecks.getLastHotbar(slot);

            if (ItemStack.matches(current, previous)) {
                continue;
            }

            /*
             * Actualizamos primero la fotografía para evitar
             * detectar el mismo cambio en el siguiente tick.
             */
            playerDecks.setLastHotbar(
                    slot,
                    current
            );

            DeckManager.syncHotbarToActiveDeck(
                    serverPlayer,
                    slot
            );
        }
    }
}