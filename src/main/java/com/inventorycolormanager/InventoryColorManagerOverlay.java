package com.inventorycolormanager;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.widgets.Widget;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

public class InventoryColorManagerOverlay extends Overlay
{
    // Inventory layout
    private static final int COLUMNS = 4;
    private static final int ROWS = 7;
    private static final int SLOT_COUNT = COLUMNS * ROWS;
    private static final int CELL_WIDTH = 42;
    private static final int CELL_HEIGHT = 36;
    private static final int BASE_OFFSET_X = 3;
    private static final int BASE_OFFSET_Y = 2;

    private final Client client;
    private final InventoryColorManagerConfig config;

    @Inject
    InventoryColorManagerOverlay(Client client, InventoryColorManagerConfig config)
    {
        this.client = client;
        this.config = config;
        setPosition(OverlayPosition.DYNAMIC);
        setLayer(OverlayLayer.ABOVE_WIDGETS);
    }

    @Override
    public Dimension render(Graphics2D graphics)
    {
        Widget inventory = client.getWidget(InterfaceID.INVENTORY, 0);
        if (inventory == null || inventory.isHidden())
        {
            return null;
        }
        Rectangle bounds = inventory.getBounds();
        if (bounds == null || bounds.width <= 0 || bounds.height <= 0)
        {
            return null;
        }
        String raw = config.slotColors();
        if (raw == null || raw.isEmpty())
        {
            return null;
        }
        String[] colors = raw.split(",", -1);

        // Read appearance settings once per render
        int size = config.boxSize();
        int opacity = Math.max(0, Math.min(220, config.opacity()));
        int borderWidth = Math.max(1, Math.min(5, config.borderWidth()));
        InventoryColorManagerConfig.Style style = config.style();
        boolean drawFill = style != InventoryColorManagerConfig.Style.BORDER;
        boolean drawBorder = style != InventoryColorManagerConfig.Style.FILL;

        // Calculate inventory alignment
        int startX = bounds.x
            + Math.max(0, (bounds.width - COLUMNS * CELL_WIDTH) / 2)
            + BASE_OFFSET_X + config.offsetX();
        int startY = bounds.y
            + Math.max(0, (bounds.height - ROWS * CELL_HEIGHT) / 2)
            + BASE_OFFSET_Y + config.offsetY();

        Graphics2D g = (Graphics2D) graphics.create();
        try
        {
            if (drawBorder)
            {
                g.setStroke(new BasicStroke(borderWidth));
            }
            int limit = Math.min(SLOT_COUNT, colors.length);
            for (int slot = 0; slot < limit; slot++)
            {
                if (colors[slot].isEmpty())
                {
                    continue;
                }
                Color color;
                try
                {
                    color = new Color(Integer.parseInt(colors[slot], 16));
                }
                catch (IllegalArgumentException ex)
                {
                    continue;
                }
                int x = startX + (slot % COLUMNS) * CELL_WIDTH;
                int y = startY + (slot / COLUMNS) * CELL_HEIGHT;

                // Draw the colored fill
                if (drawFill)
                {
                    g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), opacity));
                    g.fillRect(x, y, size, size);
                }
                // Draw the colored border
                if (drawBorder)
                {
                    g.setColor(color);
                    g.drawRect(x, y, size, size);
                }
            }
        }
        finally
        {
            g.dispose();
        }
        return null;
    }
}
