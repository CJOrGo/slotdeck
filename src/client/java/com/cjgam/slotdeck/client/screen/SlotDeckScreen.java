package com.cjgam.slotdeck.client.screen;

import com.cjgam.slotdeck.network.SwapInventorySlotsPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

public final class SlotDeckScreen extends Screen {

    private static final int DECK_SLOT_COUNT = 5;
    private static final int FIRST_DECK_SLOT = 9;

    private static final int INVENTORY_COLUMNS = 9;
    private static final int INVENTORY_ROWS = 3;
    private static final int INVENTORY_SLOT_COUNT = 36;

    private static final int SLOT_SIZE = 22;
    private static final int SLOT_GAP = 2;

    private static final int PANEL_WIDTH = 230;
    private static final int PANEL_HEIGHT = 205;

    /*
     * Copia visual independiente del inventario.
     * Permite que el editor se actualice aunque
     * el mundo individual esté pausado.
     */
    private final ItemStack[] displayedItems =
            new ItemStack[INVENTORY_SLOT_COUNT];

    /*
     * Primera casilla seleccionada con clic.
     */
    private int pickedSlot = -1;

    private ItemStack pickedStack = ItemStack.EMPTY;

    public SlotDeckScreen() {
        super(Component.literal("SlotDeck"));
    }

    @Override
    protected void init() {
        super.init();

        Minecraft client = Minecraft.getInstance();

        if (client.player == null) {
            return;
        }

        Inventory inventory =
                client.player.getInventory();

        /*
         * Creamos una copia de los slots 0–35.
         */
        for (int index = 0;
             index < INVENTORY_SLOT_COUNT;
             index++) {

            displayedItems[index] =
                    inventory.getItem(index).copy();
        }

        clearPickedItem();
    }

    @Override
    public void extractRenderState(
            GuiGraphicsExtractor graphics,
            int mouseX,
            int mouseY,
            float delta
    ) {
        super.extractRenderState(
                graphics,
                mouseX,
                mouseY,
                delta
        );

        Minecraft client = Minecraft.getInstance();

        if (client.player == null) {
            return;
        }

        Inventory inventory =
                client.player.getInventory();

        int panelX = (width - PANEL_WIDTH) / 2;
        int panelY = (height - PANEL_HEIGHT) / 2;

        drawPanel(graphics, panelX, panelY);

        graphics.text(
                font,
                Component.literal("SlotDeck"),
                panelX + 10,
                panelY + 10,
                0xFFFFFFFF,
                true
        );

        int selectedHotbarSlot =
                inventory.getSelectedSlot() + 1;

        graphics.text(
                font,
                Component.literal(
                        "Deck del espacio "
                                + selectedHotbarSlot
                ),
                panelX + 10,
                panelY + 27,
                0xFFBDBDBD,
                false
        );

        drawDeck(
                graphics,
                panelX,
                panelY,
                mouseX,
                mouseY
        );

        graphics.text(
                font,
                Component.literal("Inventario"),
                panelX + 10,
                panelY + 85,
                0xFFFFFFFF,
                false
        );

        drawPlayerInventory(
                graphics,
                panelX,
                panelY,
                mouseX,
                mouseY
        );

        drawHotbar(
                graphics,
                inventory,
                panelX,
                panelY,
                mouseX,
                mouseY
        );

        /*
         * El objeto seleccionado sigue al cursor
         * sin mantener presionado el clic.
         */
        if (pickedSlot >= 0 && !pickedStack.isEmpty()) {
            graphics.item(
                    pickedStack,
                    mouseX - 8,
                    mouseY - 8
            );

            graphics.itemDecorations(
                    font,
                    pickedStack,
                    mouseX - 8,
                    mouseY - 8
            );
        }
    }

    @Override
    public boolean mouseClicked(
            MouseButtonEvent event,
            boolean doubleClick
    ) {
        /*
         * Solo utilizamos clic izquierdo.
         */
        if (event.buttonInfo().button() != 0) {
            return super.mouseClicked(
                    event,
                    doubleClick
            );
        }

        int clickedSlot =
                findInventorySlot(
                        event.x(),
                        event.y()
                );

        /*
         * Clic fuera de las casillas:
         * conserva el objeto seleccionado.
         */
        if (clickedSlot < 0) {
            return true;
        }

        /*
         * Primer clic: recoger el objeto.
         */
        if (pickedSlot < 0) {
            ItemStack clickedStack =
                    getDisplayedItem(clickedSlot);

            if (clickedStack.isEmpty()) {
                return true;
            }

            pickedSlot = clickedSlot;
            pickedStack = clickedStack.copy();

            return true;
        }

        /*
         * Segundo clic sobre la misma casilla:
         * devolver el objeto a su lugar.
         */
        if (clickedSlot == pickedSlot) {
            clearPickedItem();
            return true;
        }

        /*
         * Segundo clic sobre otra casilla:
         * intercambiar los objetos visualmente.
         */
        swapDisplayedItems(
                pickedSlot,
                clickedSlot
        );

        ClientPlayNetworking.send(
                new SwapInventorySlotsPayload(
                        pickedSlot,
                        clickedSlot
                )
        );

        /*
         * Después del intercambio, el objeto que estaba
         * en la casilla destino queda ahora en la casilla
         * de origen oculta y continúa en el cursor.
         */
        pickedStack =
                getDisplayedItem(pickedSlot).copy();

        /*
         * Si la casilla destino estaba vacía, el objeto
         * se colocó ahí y el cursor queda vacío.
         */
        if (pickedStack.isEmpty()) {
            clearPickedItem();
        }

        return true;
    }

    private void swapDisplayedItems(
            int firstSlot,
            int secondSlot
    ) {
        ItemStack firstStack =
                displayedItems[firstSlot];

        ItemStack secondStack =
                displayedItems[secondSlot];

        displayedItems[firstSlot] = secondStack;
        displayedItems[secondSlot] = firstStack;
    }

    private ItemStack getDisplayedItem(int slot) {
        if (slot < 0 || slot >= displayedItems.length) {
            return ItemStack.EMPTY;
        }

        ItemStack stack = displayedItems[slot];

        return stack == null
                ? ItemStack.EMPTY
                : stack;
    }

    private void clearPickedItem() {
        pickedSlot = -1;
        pickedStack = ItemStack.EMPTY;
    }

    private int findInventorySlot(
            double mouseX,
            double mouseY
    ) {
        int panelX = (width - PANEL_WIDTH) / 2;
        int panelY = (height - PANEL_HEIGHT) / 2;

        /*
         * Cinco casillas superiores del deck.
         */
        int deckTotalWidth =
                DECK_SLOT_COUNT * SLOT_SIZE
                        + (DECK_SLOT_COUNT - 1)
                        * SLOT_GAP;

        int deckStartX =
                panelX
                        + (PANEL_WIDTH - deckTotalWidth) / 2;

        int deckY = panelY + 48;

        for (int index = 0;
             index < DECK_SLOT_COUNT;
             index++) {

            int slotX =
                    deckStartX
                            + index
                            * (SLOT_SIZE + SLOT_GAP);

            if (isInsideSlot(
                    mouseX,
                    mouseY,
                    slotX,
                    deckY
            )) {
                return FIRST_DECK_SLOT + index;
            }
        }

        /*
         * Tres filas del inventario principal.
         */
        int gridWidth =
                INVENTORY_COLUMNS * SLOT_SIZE
                        + (INVENTORY_COLUMNS - 1)
                        * SLOT_GAP;

        int inventoryStartX =
                panelX
                        + (PANEL_WIDTH - gridWidth) / 2;

        int inventoryStartY = panelY + 100;

        for (int row = 0;
             row < INVENTORY_ROWS;
             row++) {

            for (int column = 0;
                 column < INVENTORY_COLUMNS;
                 column++) {

                int slotX =
                        inventoryStartX
                                + column
                                * (SLOT_SIZE + SLOT_GAP);

                int slotY =
                        inventoryStartY
                                + row
                                * (SLOT_SIZE + SLOT_GAP);

                if (isInsideSlot(
                        mouseX,
                        mouseY,
                        slotX,
                        slotY
                )) {
                    return 9
                            + row * INVENTORY_COLUMNS
                            + column;
                }
            }
        }

        /*
         * Hotbar.
         */
        int hotbarY = panelY + 176;

        for (int index = 0;
             index < INVENTORY_COLUMNS;
             index++) {

            int slotX =
                    inventoryStartX
                            + index
                            * (SLOT_SIZE + SLOT_GAP);

            if (isInsideSlot(
                    mouseX,
                    mouseY,
                    slotX,
                    hotbarY
            )) {
                return index;
            }
        }

        return -1;
    }

    private boolean isInsideSlot(
            double mouseX,
            double mouseY,
            int slotX,
            int slotY
    ) {
        return mouseX >= slotX
                && mouseX < slotX + SLOT_SIZE
                && mouseY >= slotY
                && mouseY < slotY + SLOT_SIZE;
    }

    private void drawPanel(
            GuiGraphicsExtractor graphics,
            int panelX,
            int panelY
    ) {
        graphics.fill(
                panelX,
                panelY,
                panelX + PANEL_WIDTH,
                panelY + PANEL_HEIGHT,
                0xDD303030
        );

        graphics.fill(
                panelX + 3,
                panelY + 3,
                panelX + PANEL_WIDTH - 3,
                panelY + PANEL_HEIGHT - 3,
                0xEE101010
        );
    }

    private void drawDeck(
            GuiGraphicsExtractor graphics,
            int panelX,
            int panelY,
            int mouseX,
            int mouseY
    ) {
        int totalWidth =
                DECK_SLOT_COUNT * SLOT_SIZE
                        + (DECK_SLOT_COUNT - 1)
                        * SLOT_GAP;

        int startX =
                panelX
                        + (PANEL_WIDTH - totalWidth) / 2;

        int startY = panelY + 48;

        for (int index = 0;
             index < DECK_SLOT_COUNT;
             index++) {

            int slotX =
                    startX
                            + index
                            * (SLOT_SIZE + SLOT_GAP);

            int inventoryIndex =
                    FIRST_DECK_SLOT + index;

            boolean hovered =
                    isInsideSlot(
                            mouseX,
                            mouseY,
                            slotX,
                            startY
                    );

            boolean picked =
                    inventoryIndex == pickedSlot;

            drawSlot(
                    graphics,
                    slotX,
                    startY,
                    hovered
                            ? 0xFFFFFFFF
                            : 0xFF777777,
                    picked
                            ? 0xFF151515
                            : 0xFF252525
            );

            if (!picked) {
                drawItem(
                        graphics,
                        getDisplayedItem(inventoryIndex),
                        slotX,
                        startY
                );
            }
        }
    }

    private void drawPlayerInventory(
            GuiGraphicsExtractor graphics,
            int panelX,
            int panelY,
            int mouseX,
            int mouseY
    ) {
        int gridWidth =
                INVENTORY_COLUMNS * SLOT_SIZE
                        + (INVENTORY_COLUMNS - 1)
                        * SLOT_GAP;

        int startX =
                panelX
                        + (PANEL_WIDTH - gridWidth) / 2;

        int startY = panelY + 100;

        for (int row = 0;
             row < INVENTORY_ROWS;
             row++) {

            for (int column = 0;
                 column < INVENTORY_COLUMNS;
                 column++) {

                int slotX =
                        startX
                                + column
                                * (SLOT_SIZE + SLOT_GAP);

                int slotY =
                        startY
                                + row
                                * (SLOT_SIZE + SLOT_GAP);

                int inventoryIndex =
                        9
                                + row * INVENTORY_COLUMNS
                                + column;

                boolean hovered =
                        isInsideSlot(
                                mouseX,
                                mouseY,
                                slotX,
                                slotY
                        );

                boolean picked =
                        inventoryIndex == pickedSlot;

                drawSlot(
                        graphics,
                        slotX,
                        slotY,
                        hovered
                                ? 0xFFFFFFFF
                                : 0xFF606060,
                        picked
                                ? 0xFF151515
                                : 0xFF202020
                );

                if (!picked) {
                    drawItem(
                            graphics,
                            getDisplayedItem(inventoryIndex),
                            slotX,
                            slotY
                    );
                }
            }
        }
    }

    private void drawHotbar(
            GuiGraphicsExtractor graphics,
            Inventory inventory,
            int panelX,
            int panelY,
            int mouseX,
            int mouseY
    ) {
        int gridWidth =
                INVENTORY_COLUMNS * SLOT_SIZE
                        + (INVENTORY_COLUMNS - 1)
                        * SLOT_GAP;

        int startX =
                panelX
                        + (PANEL_WIDTH - gridWidth) / 2;

        int startY = panelY + 176;

        int selectedSlot =
                inventory.getSelectedSlot();

        for (int index = 0;
             index < INVENTORY_COLUMNS;
             index++) {

            int slotX =
                    startX
                            + index
                            * (SLOT_SIZE + SLOT_GAP);

            boolean hovered =
                    isInsideSlot(
                            mouseX,
                            mouseY,
                            slotX,
                            startY
                    );

            boolean selected =
                    index == selectedSlot;

            boolean picked =
                    index == pickedSlot;

            int borderColor =
                    hovered || selected
                            ? 0xFFFFFFFF
                            : 0xFF606060;

            int backgroundColor;

            if (picked) {
                backgroundColor = 0xFF151515;
            } else if (selected) {
                backgroundColor = 0xFF404040;
            } else {
                backgroundColor = 0xFF202020;
            }

            drawSlot(
                    graphics,
                    slotX,
                    startY,
                    borderColor,
                    backgroundColor
            );

            if (!picked) {
                drawItem(
                        graphics,
                        getDisplayedItem(index),
                        slotX,
                        startY
                );
            }
        }
    }

    private void drawSlot(
            GuiGraphicsExtractor graphics,
            int x,
            int y,
            int borderColor,
            int backgroundColor
    ) {
        graphics.fill(
                x,
                y,
                x + SLOT_SIZE,
                y + SLOT_SIZE,
                borderColor
        );

        graphics.fill(
                x + 2,
                y + 2,
                x + SLOT_SIZE - 2,
                y + SLOT_SIZE - 2,
                backgroundColor
        );
    }

    private void drawItem(
            GuiGraphicsExtractor graphics,
            ItemStack stack,
            int slotX,
            int slotY
    ) {
        if (stack.isEmpty()) {
            return;
        }

        int itemX =
                slotX + (SLOT_SIZE - 16) / 2;

        int itemY =
                slotY + (SLOT_SIZE - 16) / 2;

        graphics.item(
                stack,
                itemX,
                itemY
        );

        graphics.itemDecorations(
                font,
                stack,
                itemX,
                itemY
        );
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }
}