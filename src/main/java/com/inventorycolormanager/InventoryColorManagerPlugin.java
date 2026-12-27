package com.inventorycolormanager;

import com.google.inject.Provides;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import javax.inject.Inject;
import javax.swing.SwingUtilities;
import net.runelite.api.Client;
import net.runelite.api.KeyCode;
import net.runelite.api.Menu;
import net.runelite.api.MenuAction;
import net.runelite.api.MenuEntry;
import net.runelite.api.Point;
import net.runelite.api.events.MenuOpened;
import net.runelite.api.widgets.Widget;
import net.runelite.api.gameval.InterfaceID;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.overlay.OverlayManager;

@PluginDescriptor(
        name = "Inventory Color Manager",
        description = "Color-code inventory slots",
        tags = {"inventory", "gear", "overlay"}
)
public class InventoryColorManagerPlugin extends Plugin
{
    private static final String GROUP = "inventorycolormanager";
    private static final String SLOT_COLORS = "slotColors";

    private static final int COLUMNS = 4;
    private static final int ROWS = 7;
    private static final int SLOT_COUNT = COLUMNS * ROWS;

    private static final int CELL_WIDTH = 42;
    private static final int CELL_HEIGHT = 36;

    private static final int GRID_WIDTH = COLUMNS * CELL_WIDTH;
    private static final int GRID_HEIGHT = ROWS * CELL_HEIGHT;

    @Inject
    private OverlayManager overlayManager;

    @Inject
    private InventoryColorManagerOverlay overlay;

    @Inject
    private ClientToolbar clientToolbar;

    @Inject
    private ConfigManager configManager;

    @Inject
    private Client client;

    // Accessed only on the Swing event dispatch thread.
    private NavigationButton navigationButton;
    private InventoryColorManagerPanel panel;

    @Provides
    InventoryColorManagerConfig provideConfig(ConfigManager manager)
    {
        return manager.getConfig(InventoryColorManagerConfig.class);
    }

    // =========================
    // Plugin lifecycle
    // =========================

    @Override
    protected void startUp()
    {
        overlayManager.add(overlay);

        SwingUtilities.invokeLater(() ->
        {
            panel = new InventoryColorManagerPanel(configManager);

            navigationButton = NavigationButton.builder()
                    .tooltip("Inventory Color Manager")
                    .icon(createIcon())
                    .priority(6)
                    .panel(panel)
                    .build();

            clientToolbar.addNavigation(navigationButton);
        });
    }

    @Override
    protected void shutDown()
    {
        overlayManager.remove(overlay);

        SwingUtilities.invokeLater(() ->
        {
            if (navigationButton != null)
            {
                clientToolbar.removeNavigation(navigationButton);
            }

            navigationButton = null;
            panel = null;
        });
    }

    // =========================
    // Sidebar icon
    // =========================

    private BufferedImage createIcon()
    {
        BufferedImage icon = new BufferedImage(
                16, 16, BufferedImage.TYPE_INT_ARGB);

        Graphics2D graphics = icon.createGraphics();

        try
        {
            graphics.setColor(new Color(65, 190, 90));
            graphics.fillRect(0, 0, 8, 8);

            graphics.setColor(new Color(210, 65, 65));
            graphics.fillRect(8, 0, 8, 8);

            graphics.setColor(new Color(65, 135, 225));
            graphics.fillRect(0, 8, 8, 8);

            graphics.setColor(new Color(220, 190, 50));
            graphics.fillRect(8, 8, 8, 8);
        }
        finally
        {
            graphics.dispose();
        }

        return icon;
    }

    // =========================
    // Configuration synchronization
    // =========================

    @Subscribe
    public void onConfigChanged(ConfigChanged event)
    {
        if (!GROUP.equals(event.getGroup())
                || !SLOT_COLORS.equals(event.getKey()))
        {
            return;
        }

        SwingUtilities.invokeLater(() ->
        {
            if (panel != null)
            {
                panel.reloadFromConfig();
            }
        });
    }

    // =========================
    // Inventory context menu
    // =========================

    @Subscribe
    public void onMenuOpened(MenuOpened event)
    {
        if (!client.isKeyPressed(KeyCode.KC_SHIFT))
        {
            return;
        }

        int slot = getHoveredSlot();

        if (slot < 0)
        {
            return;
        }

        Menu menu = client.getMenu();

        MenuEntry parent = menu.createMenuEntry(-1)
                .setOption("Color inventory slot " + (slot + 1))
                .setTarget("")
                .setType(MenuAction.RUNELITE);

        Menu sub = parent.createSubMenu();

        addColor(sub, slot, "Green (Range)", "00C832");
        addColor(sub, slot, "Red (Melee)", "E12D2D");
        addColor(sub, slot, "Blue (Magic)", "2D78EB");
        addColor(sub, slot, "Yellow (Supplies)", "F0D228");
        addColor(sub, slot, "Purple (Spec)", "AA41DC");
        addColor(sub, slot, "Clear color", "");
    }

    private int getHoveredSlot()
    {
        Widget inventory = client.getWidget(InterfaceID.INVENTORY, 0);

        if (inventory == null || inventory.isHidden())
        {
            return -1;
        }

        Rectangle bounds = inventory.getBounds();
        Point mouse = client.getMouseCanvasPosition();

        if (bounds == null || mouse == null)
        {
            return -1;
        }

        int startX = bounds.x
                + Math.max(0, (bounds.width - GRID_WIDTH) / 2);

        int startY = bounds.y
                + Math.max(0, (bounds.height - GRID_HEIGHT) / 2);

        int relX = mouse.getX() - startX;
        int relY = mouse.getY() - startY;

        if (relX < 0 || relY < 0
                || relX >= GRID_WIDTH || relY >= GRID_HEIGHT)
        {
            return -1;
        }

        // Ignore gaps between inventory slots.
        if (relX % CELL_WIDTH < 2
                || relX % CELL_WIDTH > 35
                || relY % CELL_HEIGHT > 34)
        {
            return -1;
        }

        int column = relX / CELL_WIDTH;
        int row = relY / CELL_HEIGHT;
        int slot = row * COLUMNS + column;

        return slot >= 0 && slot < SLOT_COUNT ? slot : -1;
    }

    private void addColor(
            Menu menu, int slot, String label, String hex)
    {
        menu.createMenuEntry(-1)
                .setOption(label)
                .setTarget("")
                .setType(MenuAction.RUNELITE)
                .onClick(e -> SwingUtilities.invokeLater(() ->
                {
                    if (panel != null)
                    {
                        setSlotColor(slot, hex);
                    }
                }));
    }

    // =========================
    // Inventory color storage
    // =========================

    private void setSlotColor(int slot, String hex)
    {
        if (slot < 0 || slot >= SLOT_COUNT)
        {
            return;
        }

        String[] parts = new String[SLOT_COUNT];
        Arrays.fill(parts, "");

        String current = configManager.getConfiguration(
                GROUP, SLOT_COLORS);

        if (current != null)
        {
            String[] saved = current.split(",", -1);

            System.arraycopy(
                    saved,
                    0,
                    parts,
                    0,
                    Math.min(SLOT_COUNT, saved.length)
            );
        }

        parts[slot] = hex;

        configManager.setConfiguration(
                GROUP, SLOT_COLORS, String.join(",", parts));
    }
}