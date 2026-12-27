package com.inventorycolormanager;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class InventoryColorManagerTest
{
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(InventoryColorManagerPlugin.class);
        RuneLite.main(args);
    }
}
