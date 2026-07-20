package com.cjgam.slotdeck.client.screen;

import com.cjgam.slotdeck.client.deck.ClientDeckState;
import com.cjgam.slotdeck.network.SwapDeckSlotPayload;
import com.cjgam.slotdeck.network.SwapInventorySlotsPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import com.cjgam.slotdeck.deck.PlayerDecks;
import com.cjgam.slotdeck.network.RequestDeckSyncPayload;
import com.cjgam.slotdeck.network.SwapDecksPayload;
import com.cjgam.slotdeck.network.SwapDeckItemsPayload;
import com.cjgam.slotdeck.network.QuickMovePayload;
import org.lwjgl.glfw.GLFW;

public final class SlotDeckScreen extends Screen {

    private static final int DECK_SLOT_COUNT = 5;

    private static final int INVENTORY_COLUMNS = 9;
    private static final int INVENTORY_ROWS = 3;
    private static final int INVENTORY_SLOT_COUNT = 36;

    private static final int SLOT_SIZE = 22;
    private static final int SLOT_GAP = 2;

    private static final int PANEL_WIDTH = 230;
    private static final int PANEL_HEIGHT = 205;

    private static final int AREA_NONE = 0;
    private static final int AREA_DECK = 1;
    private static final int AREA_INVENTORY = 2;

    private final ItemStack[] displayedDeckItems =
            new ItemStack[DECK_SLOT_COUNT];

    private final ItemStack[] displayedInventoryItems =
            new ItemStack[INVENTORY_SLOT_COUNT];

    private int deckIndex;

    /*
     * Deck seleccionado como origen de un intercambio.
     * -1 significa que no estamos en modo intercambio.
     */
    private int swapSourceDeckIndex = -1;

    /*
     * La casilla de origen continúa siendo el lugar real
     * del objeto que se muestra en el cursor.
     */
    private int pickedArea = AREA_NONE;
    private int pickedIndex = -1;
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

        Inventory inventory = client.player.getInventory();
        deckIndex = inventory.getSelectedSlot();

        for (int index = 0;
             index < INVENTORY_SLOT_COUNT;
             index++) {

            displayedInventoryItems[index] =
                    inventory.getItem(index).copy();
        }

        refreshDeckFromState(deckIndex);
        clearPickedItem();
    }

    /**
     * Actualiza las cinco casillas cuando llega una
     * sincronización nueva desde el servidor.
     */
    public void refreshDeckFromState(int syncedDeckIndex) {
        if (syncedDeckIndex != deckIndex) {
            return;
        }

        for (int index = 0;
             index < DECK_SLOT_COUNT;
             index++) {

            displayedDeckItems[index] =
                    ClientDeckState
                            .getItem(deckIndex, index)
                            .copy();
        }

        if (pickedArea != AREA_NONE) {
            updatePickedStack();
        }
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

        Inventory inventory = client.player.getInventory();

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

        graphics.text(
                font,
                Component.literal(
                        "Deck del espacio " + (deckIndex + 1)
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
                panelX,
                panelY,
                mouseX,
                mouseY
        );

        /*
         * Tooltip vanilla del objeto bajo el cursor.
         *
         * Muestra nombre, encantamientos, durabilidad,
         * contenido y datos añadidos por otros mods.
         */
        if (pickedArea == AREA_NONE) {
            ClickedSlot hoveredSlot =
                    findClickedSlot(
                            mouseX,
                            mouseY
                    );

            if (hoveredSlot != null) {
                ItemStack hoveredStack =
                        getDisplayedItem(
                                hoveredSlot.area(),
                                hoveredSlot.index()
                        );

                if (!hoveredStack.isEmpty()) {
                    graphics.setTooltipForNextFrame(
                            font,
                            hoveredStack,
                            mouseX,
                            mouseY
                    );
                }
            }
        }

        if (pickedArea != AREA_NONE
                && !pickedStack.isEmpty()) {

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
        int mouseButton =
                event.buttonInfo().button();

        /*
         * Solo usamos:
         * 0 = clic izquierdo
         * 1 = clic derecho
         */
        if (mouseButton != 0 && mouseButton != 1) {
            return super.mouseClicked(
                    event,
                    doubleClick
            );
        }

        ClickedSlot clicked =
                findClickedSlot(
                        event.x(),
                        event.y()
                );

        if (clicked == null) {
            return true;
        }

        /*
         * La hotbar del editor funciona como selector
         * y organizador de decks.
         */
        if (
                clicked.area() == AREA_INVENTORY
                        && clicked.index() < PlayerDecks.DECK_COUNT
        ) {
            int clickedDeckIndex =
                    clicked.index();

            /*
             * Clic derecho:
             * selecciona o cancela el deck origen.
             */
            if (mouseButton == 1) {

                clearPickedItem();

                if (swapSourceDeckIndex == clickedDeckIndex) {
                    swapSourceDeckIndex = -1;
                } else {
                    swapSourceDeckIndex = clickedDeckIndex;
                }

                return true;
            }

            /*
             * Si ya hay un deck origen seleccionado,
             * hacemos el intercambio.
             */
            if (swapSourceDeckIndex >= 0) {

                if (swapSourceDeckIndex == clickedDeckIndex) {
                    swapSourceDeckIndex = -1;
                    return true;
                }

                int sourceDeck =
                        swapSourceDeckIndex;

                int destinationDeck =
                        clickedDeckIndex;

                swapSourceDeckIndex = -1;

                /*
                 * Actualizamos inmediatamente
                 * el estado local.
                 */
                ClientDeckState.swapDecks(
                        sourceDeck,
                        destinationDeck
                );

                ItemStack temporaryHotbarStack =
                        displayedInventoryItems[sourceDeck];

                displayedInventoryItems[sourceDeck] =
                        displayedInventoryItems[destinationDeck];

                displayedInventoryItems[destinationDeck] =
                        temporaryHotbarStack;

                ClientPlayNetworking.send(
                        new SwapDecksPayload(
                                sourceDeck,
                                destinationDeck
                        )
                );

                /*
                 * Mostrar inmediatamente el deck destino.
                 */
                deckIndex = destinationDeck;

                refreshDeckFromState(
                        deckIndex
                );

                clearPickedItem();

                return true;
            }

            /*
             * Clic izquierdo normal:
             * cambiar de deck.
             */
            selectDeck(clickedDeckIndex);

            return true;
        }

        /*
         * Fuera de la hotbar solo usamos
         * el clic izquierdo.
         */
        if (mouseButton != 0) {
            return true;
        }

        /*
         * Shift-clic:
         *
         * Deck → primera casilla vacía del inventario.
         * Inventario → primera casilla vacía del deck.
         */
        if (isShiftPressed()) {
            return quickMoveItem(clicked);
        }

        /*
         * Recoger objeto.
         */
        if (pickedArea == AREA_NONE) {

            ItemStack clickedStack =
                    getDisplayedItem(
                            clicked.area(),
                            clicked.index()
                    );

            if (clickedStack.isEmpty()) {
                return true;
            }

            pickedArea = clicked.area();
            pickedIndex = clicked.index();
            pickedStack = clickedStack.copy();

            return true;
        }

        /*
         * Cancelar selección.
         */
        if (
                clicked.area() == pickedArea
                        && clicked.index() == pickedIndex
        ) {
            clearPickedItem();
            return true;
        }

        /*
         * Inventario ↔ Inventario
         */
        if (
                pickedArea == AREA_INVENTORY
                        && clicked.area() == AREA_INVENTORY
        ) {

            swapInventoryItems(
                    pickedIndex,
                    clicked.index()
            );

            ClientPlayNetworking.send(
                    new SwapInventorySlotsPayload(
                            pickedIndex,
                            clicked.index()
                    )
            );

            updatePickedStack();

            return true;
        }

        /*
         * Deck → Inventario
         */
        if (
                pickedArea == AREA_DECK
                        && clicked.area() == AREA_INVENTORY
        ) {

            swapDeckAndInventory(
                    pickedIndex,
                    clicked.index()
            );

            ClientPlayNetworking.send(
                    new SwapDeckSlotPayload(
                            deckIndex,
                            pickedIndex,
                            clicked.index()
                    )
            );

            updatePickedStack();

            return true;
        }

        /*
         * Inventario → Deck
         */
        if (
                pickedArea == AREA_INVENTORY
                        && clicked.area() == AREA_DECK
        ) {

            swapDeckAndInventory(
                    clicked.index(),
                    pickedIndex
            );

            ClientPlayNetworking.send(
                    new SwapDeckSlotPayload(
                            deckIndex,
                            clicked.index(),
                            pickedIndex
                    )
            );

            updatePickedStack();

            return true;
        }

        /*
         * Deck ↔ Deck
         *
         * Permite reorganizar las cinco posiciones
         * dentro del mismo deck.
         */
        if (
                pickedArea == AREA_DECK
                        && clicked.area() == AREA_DECK
        ) {
            int firstSlot =
                    pickedIndex;

            int secondSlot =
                    clicked.index();

            if (firstSlot == secondSlot) {
                clearPickedItem();
                return true;
            }

            ItemStack temporary =
                    displayedDeckItems[firstSlot];

            displayedDeckItems[firstSlot] =
                    displayedDeckItems[secondSlot];

            displayedDeckItems[secondSlot] =
                    temporary;

            ClientDeckState.swapItems(
                    deckIndex,
                    firstSlot,
                    secondSlot
            );

            ClientPlayNetworking.send(
                    new SwapDeckItemsPayload(
                            deckIndex,
                            firstSlot,
                            secondSlot
                    )
            );

            updatePickedStack();

            return true;
        }

        return true;
    }

    private boolean isShiftPressed() {
        long window =
                Minecraft.getInstance()
                        .getWindow()
                        .handle();

        return GLFW.glfwGetKey(
                window,
                GLFW.GLFW_KEY_LEFT_SHIFT
        ) == GLFW.GLFW_PRESS
                || GLFW.glfwGetKey(
                window,
                GLFW.GLFW_KEY_RIGHT_SHIFT
        ) == GLFW.GLFW_PRESS;
    }

    private boolean quickMoveItem(
            ClickedSlot clicked
    ) {
        clearPickedItem();
        swapSourceDeckIndex = -1;

        ItemStack clickedStack =
                getDisplayedItem(
                        clicked.area(),
                        clicked.index()
                );

        if (clickedStack.isEmpty()) {
            return true;
        }

        /*
         * Deck → inventario.
         */
        if (clicked.area() == AREA_DECK) {
            ClientPlayNetworking.send(
                    new QuickMovePayload(
                            deckIndex,
                            QuickMovePayload.FROM_DECK,
                            clicked.index()
                    )
            );

            return true;
        }

        /*
         * Inventario principal → deck.
         */
        if (
                clicked.area() == AREA_INVENTORY
                        && clicked.index()
                        >= PlayerDecks.DECK_COUNT
        ) {
            ClientPlayNetworking.send(
                    new QuickMovePayload(
                            deckIndex,
                            QuickMovePayload.FROM_INVENTORY,
                            clicked.index()
                    )
            );
        }

        return true;
    }

    public void refreshInventoryFromPlayer() {
        Minecraft client =
                Minecraft.getInstance();

        if (client.player == null) {
            return;
        }

        Inventory inventory =
                client.player.getInventory();

        for (
                int index = 0;
                index < INVENTORY_SLOT_COUNT;
                index++
        ) {
            displayedInventoryItems[index] =
                    inventory.getItem(index).copy();
        }
    }

    private void swapInventoryItems(
            int firstSlot,
            int secondSlot
    ) {
        ItemStack firstStack =
                displayedInventoryItems[firstSlot];

        ItemStack secondStack =
                displayedInventoryItems[secondSlot];

        displayedInventoryItems[firstSlot] = secondStack;
        displayedInventoryItems[secondSlot] = firstStack;
    }

    private void swapDeckAndInventory(
            int deckSlot,
            int inventorySlot
    ) {
        ItemStack deckStack =
                displayedDeckItems[deckSlot];

        ItemStack inventoryStack =
                displayedInventoryItems[inventorySlot];

        displayedDeckItems[deckSlot] = inventoryStack;
        displayedInventoryItems[inventorySlot] = deckStack;
    }

    private void updatePickedStack() {
        pickedStack = getDisplayedItem(
                pickedArea,
                pickedIndex
        ).copy();

        if (pickedStack.isEmpty()) {
            clearPickedItem();
        }
    }

    private ItemStack getDisplayedItem(
            int area,
            int index
    ) {
        ItemStack stack;

        if (area == AREA_DECK) {
            if (index < 0
                    || index >= displayedDeckItems.length) {
                return ItemStack.EMPTY;
            }

            stack = displayedDeckItems[index];
        } else if (area == AREA_INVENTORY) {
            if (index < 0
                    || index >= displayedInventoryItems.length) {
                return ItemStack.EMPTY;
            }

            stack = displayedInventoryItems[index];
        } else {
            return ItemStack.EMPTY;
        }

        return stack == null
                ? ItemStack.EMPTY
                : stack;
    }

    private void selectDeck(int newDeckIndex) {
        if (
                newDeckIndex < 0
                        || newDeckIndex >= PlayerDecks.DECK_COUNT
        ) {
            return;
        }

        if (newDeckIndex == deckIndex) {
            return;
        }

        /*
         * Si había un objeto seleccionado virtualmente,
         * lo soltamos antes de cambiar de deck.
         *
         * No se pierde ningún objeto porque todavía no se
         * había realizado ningún intercambio en el servidor.
         */
        swapSourceDeckIndex = -1;
        clearPickedItem();

        deckIndex = newDeckIndex;

        /*
         * Mostramos inmediatamente la información almacenada
         * en el cliente mientras llega la confirmación del servidor.
         */
        refreshDeckFromState(deckIndex);

        ClientPlayNetworking.send(
                new RequestDeckSyncPayload(deckIndex)
        );
    }

    private void clearPickedItem() {
        pickedArea = AREA_NONE;
        pickedIndex = -1;
        pickedStack = ItemStack.EMPTY;
    }

    private ClickedSlot findClickedSlot(
            double mouseX,
            double mouseY
    ) {
        int panelX = (width - PANEL_WIDTH) / 2;
        int panelY = (height - PANEL_HEIGHT) / 2;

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
                return new ClickedSlot(
                        AREA_DECK,
                        index
                );
            }
        }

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
                    return new ClickedSlot(
                            AREA_INVENTORY,
                            9
                                    + row
                                    * INVENTORY_COLUMNS
                                    + column
                    );
                }
            }
        }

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
                return new ClickedSlot(
                        AREA_INVENTORY,
                        index
                );
            }
        }

        return null;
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

            boolean hovered =
                    isInsideSlot(
                            mouseX,
                            mouseY,
                            slotX,
                            startY
                    );

            boolean picked =
                    pickedArea == AREA_DECK
                            && pickedIndex == index;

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
                        getDisplayedItem(
                                AREA_DECK,
                                index
                        ),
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
                                + row
                                * INVENTORY_COLUMNS
                                + column;

                boolean hovered =
                        isInsideSlot(
                                mouseX,
                                mouseY,
                                slotX,
                                slotY
                        );

                boolean picked =
                        pickedArea == AREA_INVENTORY
                                && pickedIndex == inventoryIndex;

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
                            getDisplayedItem(
                                    AREA_INVENTORY,
                                    inventoryIndex
                            ),
                            slotX,
                            slotY
                    );
                }
            }
        }
    }

    private void drawHotbar(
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

        int startY = panelY + 176;
        int selectedSlot = deckIndex;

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

            boolean selected = index == selectedSlot;

            boolean picked =
                    pickedArea == AREA_INVENTORY
                            && pickedIndex == index;

            int borderColor;

            if (index == swapSourceDeckIndex) {
                borderColor = 0xFFFFFF00;
            } else if (hovered) {
                borderColor = 0xFFFFFFFF;
            } else if (selected) {
                borderColor = 0xFFFFFFFF;
            } else {
                borderColor = 0xFF606060;
            }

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
                        getDisplayedItem(
                                AREA_INVENTORY,
                                index
                        ),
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

        int itemX = slotX + (SLOT_SIZE - 16) / 2;
        int itemY = slotY + (SLOT_SIZE - 16) / 2;

        graphics.item(stack, itemX, itemY);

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

    private record ClickedSlot(
            int area,
            int index
    ) {
    }
}
