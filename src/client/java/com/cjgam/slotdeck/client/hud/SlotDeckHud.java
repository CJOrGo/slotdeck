package com.cjgam.slotdeck.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import com.cjgam.slotdeck.client.deck.ClientDeckState;

public final class SlotDeckHud {

    public static final int SLOT_COUNT = 5;

    private static final float OPEN_DURATION_MS = 140.0F;
    private static final float CLOSE_DURATION_MS = 100.0F;

    private static boolean requestedOpen;
    private static int selectedIndex;

    /*
     * 0.0 = cerrado
     * 1.0 = abierto
     */
    private static float animationProgress;

    private static long lastFrameMillis = -1L;

    private SlotDeckHud() {
    }

    public static void open() {
        requestedOpen = true;
    }

    public static void close() {
        requestedOpen = false;
    }

    public static boolean isVisible() {
        return requestedOpen || animationProgress > 0.001F;
    }

    public static boolean isOpen() {
        return requestedOpen;
    }

    public static int getSelectedIndex() {
        return selectedIndex;
    }

    public static void selectNext() {
        selectedIndex = (selectedIndex + 1) % SLOT_COUNT;
    }

    public static void selectPrevious() {
        selectedIndex =
                (selectedIndex - 1 + SLOT_COUNT) % SLOT_COUNT;
    }

    public static void setSelectedIndex(
            int newSelectedIndex
    ) {
        if (newSelectedIndex < 0
                || newSelectedIndex >= SLOT_COUNT) {
            return;
        }

        selectedIndex = newSelectedIndex;
    }

    public static void render(
            GuiGraphicsExtractor graphics,
            Minecraft client
    ) {
        updateAnimation();

        if (!isVisible() || client.player == null) {
            return;
        }

        float smoothProgress = smoothStep(animationProgress);

        int screenWidth =
                client.getWindow().getGuiScaledWidth();

        int screenHeight =
                client.getWindow().getGuiScaledHeight();

        int slotSize =
                18 + Math.round(6.0F * smoothProgress);

        int slotSpacing =
                2 + Math.round(2.0F * smoothProgress);

        int totalWidth =
                SLOT_COUNT * slotSize
                        + (SLOT_COUNT - 1) * slotSpacing;

        int startX = (screenWidth - totalWidth) / 2;

        int verticalOffset =
                Math.round((1.0F - smoothProgress) * 10.0F);

        int startY =
                screenHeight / 2
                        - slotSize / 2
                        + verticalOffset;

        int panelPadding = 20;

        int panelLeft = startX - panelPadding;
        int panelTop = startY - panelPadding;
        int panelRight =
                startX + totalWidth + panelPadding;
        int panelBottom =
                startY + slotSize + panelPadding;

        int panelAlpha =
                Math.round(205.0F * smoothProgress);

        int borderAlpha =
                Math.round(255.0F * smoothProgress);

        int slotBackgroundAlpha =
                Math.round(170.0F * smoothProgress);

        graphics.fill(
                panelLeft,
                panelTop,
                panelRight,
                panelBottom,
                withAlpha(0x101010, panelAlpha)
        );

        for (int index = 0; index < SLOT_COUNT; index++) {
            int x =
                    startX
                            + index
                            * (slotSize + slotSpacing);

            boolean selected =
                    index == selectedIndex;

            int borderRgb = selected
                    ? 0xFFFFFF
                    : 0x777777;

            int backgroundRgb = selected
                    ? 0x666666
                    : 0x222222;

            graphics.fill(
                    x,
                    startY,
                    x + slotSize,
                    startY + slotSize,
                    withAlpha(borderRgb, borderAlpha)
            );

            int borderThickness = selected ? 3 : 2;

            graphics.fill(
                    x + borderThickness,
                    startY + borderThickness,
                    x + slotSize - borderThickness,
                    startY + slotSize - borderThickness,
                    withAlpha(
                            backgroundRgb,
                            slotBackgroundAlpha
                    )
            );

            /*
             * Los ítems de Minecraft se dibujan normalmente
             * con un tamaño de 16 × 16 píxeles.
             */
            int itemX = x + (slotSize - 16) / 2;
            int itemY = startY + (slotSize - 16) / 2;

            int deckIndex =
                    client.player
                            .getInventory()
                            .getSelectedSlot();

            ItemStack stack =
                    ClientDeckState.getItem(
                            deckIndex,
                            index
                    );

            graphics.item(
                    stack,
                    itemX,
                    itemY
            );

            /*
             * Dibuja cantidad, durabilidad y otros indicadores
             * estándar del ItemStack.
             */
            graphics.itemDecorations(
                    client.font,
                    stack,
                    itemX,
                    itemY
            );
        }
    }

    private static void updateAnimation() {
        long currentMillis =
                System.currentTimeMillis();

        if (lastFrameMillis < 0L) {
            lastFrameMillis = currentMillis;
            return;
        }

        long elapsedMillis =
                currentMillis - lastFrameMillis;

        lastFrameMillis = currentMillis;

        if (requestedOpen) {
            animationProgress +=
                    elapsedMillis / OPEN_DURATION_MS;
        } else {
            animationProgress -=
                    elapsedMillis / CLOSE_DURATION_MS;
        }

        animationProgress =
                Mth.clamp(
                        animationProgress,
                        0.0F,
                        1.0F
                );
    }

    private static float smoothStep(float value) {
        return value
                * value
                * (3.0F - 2.0F * value);
    }

    private static int withAlpha(
            int rgb,
            int alpha
    ) {
        int safeAlpha =
                Mth.clamp(alpha, 0, 255);

        return (safeAlpha << 24)
                | (rgb & 0x00FFFFFF);
    }
}