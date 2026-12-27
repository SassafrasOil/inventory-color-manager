package com.inventorycolormanager;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.Range;

@ConfigGroup("inventorycolormanager")
public interface InventoryColorManagerConfig extends Config
{
    enum Style
    {
        BOTH,
        BORDER,
        FILL
    }

    // Overlay appearance

    @ConfigItem(
        keyName = "style",
        name = "Overlay style",
        description = "Border, fill or both",
        position = 0
    )
    default Style style()
    {
        return Style.BOTH;
    }

    @Range(min = 0, max = 220)
    @ConfigItem(
        keyName = "opacity",
        name = "Fill opacity",
        description = "0 to 220",
        position = 1
    )
    default int opacity()
    {
        return 65;
    }

    @Range(min = 1, max = 5)
    @ConfigItem(
        keyName = "borderWidth",
        name = "Border width",
        description = "Pixels",
        position = 2
    )
    default int borderWidth()
    {
        return 2;
    }

    // Inventory alignment

    @Range(min = -20, max = 20)
    @ConfigItem(
        keyName = "offsetX",
        name = "Horizontal alignment",
        description = "Move colored slots left or right",
        position = 3
    )
    default int offsetX()
    {
        return 0;
    }

    @Range(min = -20, max = 20)
    @ConfigItem(
        keyName = "offsetY",
        name = "Vertical alignment",
        description = "Move colored slots up or down",
        position = 4
    )
    default int offsetY()
    {
        return 0;
    }

    @Range(min = 24, max = 42)
    @ConfigItem(
        keyName = "boxSize",
        name = "Box size",
        description = "Size of each colored square",
        position = 5
    )
    default int boxSize()
    {
        return 32;
    }

    // Internal saved data

    @ConfigItem(
        keyName = "slotColors",
        name = "Saved slot colors",
        description = "Managed by editor",
        hidden = true
    )
    default String slotColors()
    {
        return "";
    }
}
