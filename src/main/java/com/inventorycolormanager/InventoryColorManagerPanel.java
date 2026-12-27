package com.inventorycolormanager;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.PluginPanel;

public class InventoryColorManagerPanel extends PluginPanel
{
    private static final String GROUP = "inventorycolormanager";
    private static final String SLOT_COLORS = "slotColors";
    private static final String PRESET_NAMES = "presetNames";
    private static final String PRESET_PREFIX = "preset.";

    private static final int COLUMNS = 4;
    private static final int ROWS = 7;
    private static final int SLOT_COUNT = COLUMNS * ROWS;
    private static final int PANEL_WIDTH = 188;
    private static final int MAX_PRESETS = 30;

    private static final Color RANGE_COLOR = new Color(0, 200, 50);
    private static final Color MELEE_COLOR = new Color(225, 45, 45);
    private static final Color MAGIC_COLOR = new Color(45, 120, 235);
    private static final Color SUPPLY_COLOR = new Color(240, 210, 40);
    private static final Color SPEC_COLOR = new Color(170, 65, 220);
    private static final Color EMPTY_COLOR = new Color(65, 65, 65);

    private final ConfigManager manager;
    private final JButton[] buttons = new JButton[SLOT_COUNT];
    private final Color[] colors = new Color[SLOT_COUNT];

    private final JComboBox<String> presets = new JComboBox<>();

    private final JLabel selected =
            new JLabel("Selected: Range", SwingConstants.CENTER);

    private Color paintColor = RANGE_COLOR;
    private boolean erase;
    private boolean custom;

    InventoryColorManagerPanel(ConfigManager manager)
    {
        super(false);
        this.manager = manager;

        setLayout(new BorderLayout());

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(6, 5, 10, 5));
        body.setPreferredSize(new Dimension(PANEL_WIDTH, 760));

        body.add(heading("INVENTORY COLORS"));
        body.add(gap(8));

        buildColorSection(body);
        buildInventorySection(body);
        buildPresetSection(body);

        JScrollPane scroll = new JScrollPane(
                body,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER
        );

        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        add(scroll, BorderLayout.CENTER);

        loadColors();
        refresh();
        refreshPresets();
    }

    // =========================
    // Sidebar construction
    // =========================

    private void buildColorSection(JPanel body)
    {
        body.add(heading("QUICK COLORS"));

        JPanel palette = new JPanel(new GridLayout(2, 3, 3, 3));

        palette.setAlignmentX(Component.LEFT_ALIGNMENT);
        palette.setPreferredSize(new Dimension(PANEL_WIDTH, 58));
        palette.setMaximumSize(new Dimension(PANEL_WIDTH, 58));

        addColorButton(palette, "Range", RANGE_COLOR);
        addColorButton(palette, "Melee", MELEE_COLOR);
        addColorButton(palette, "Magic", MAGIC_COLOR);
        addColorButton(palette, "Supply", SUPPLY_COLOR);
        addColorButton(palette, "Spec", SPEC_COLOR);

        JButton clear = smallButton("Clear");

        clear.addActionListener(e ->
        {
            erase = true;
            custom = false;
            selected.setText("Selected: Clear");
        });

        palette.add(clear);

        body.add(palette);
        body.add(gap(5));

        JButton customButton = smallButton("Custom color...");

        customButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        customButton.setMaximumSize(new Dimension(PANEL_WIDTH, 27));

        customButton.addActionListener(e ->
        {
            custom = true;
            erase = false;
            selected.setText("Selected: Custom");
        });

        body.add(customButton);

        selected.setAlignmentX(Component.LEFT_ALIGNMENT);
        selected.setMaximumSize(new Dimension(PANEL_WIDTH, 23));

        body.add(selected);
        body.add(gap(10));
    }

    private void buildInventorySection(JPanel body)
    {
        body.add(heading("28 INVENTORY SLOTS"));

        JPanel grid = new JPanel(
                new GridLayout(ROWS, COLUMNS, 3, 3));

        grid.setAlignmentX(Component.LEFT_ALIGNMENT);
        grid.setPreferredSize(new Dimension(PANEL_WIDTH, 250));
        grid.setMaximumSize(new Dimension(PANEL_WIDTH, 250));

        for (int i = 0; i < SLOT_COUNT; i++)
        {
            final int slot = i;

            JButton button = smallButton(Integer.toString(i + 1));

            button.setOpaque(true);
            button.setToolTipText("Inventory slot " + (i + 1));
            button.addActionListener(e -> paintSlot(slot));

            buttons[i] = button;
            grid.add(button);
        }

        body.add(grid);
        body.add(gap(12));
    }

    private void buildPresetSection(JPanel body)
    {
        body.add(heading("BOSS PRESETS"));

        presets.setFont(selected.getFont());
        presets.setMinimumSize(new Dimension(0, 27));

        JPanel presetRow = new JPanel(new BorderLayout(4, 0));

        presetRow.setPreferredSize(new Dimension(PANEL_WIDTH, 27));
        presetRow.setMaximumSize(new Dimension(PANEL_WIDTH, 27));
        presetRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton saveCurrent = smallButton("Save");

        saveCurrent.setPreferredSize(new Dimension(48, 27));
        saveCurrent.setToolTipText(
                "Update the selected preset with current inventory colors");

        saveCurrent.setEnabled(false);
        saveCurrent.addActionListener(e -> saveCurrentPreset());

        presets.addActionListener(e ->
                saveCurrent.setEnabled(presets.getSelectedItem() != null));

        presetRow.add(presets, BorderLayout.CENTER);
        presetRow.add(saveCurrent, BorderLayout.EAST);

        body.add(presetRow);
        body.add(gap(5));

        JPanel actions = new JPanel(new GridLayout(2, 2, 4, 4));

        actions.setAlignmentX(Component.LEFT_ALIGNMENT);
        actions.setMaximumSize(new Dimension(PANEL_WIDTH, 62));

        addActionButton(actions, "Load", this::loadPreset);
        addActionButton(actions, "Save as", this::savePreset);
        addActionButton(actions, "Rename", this::renamePreset);
        addActionButton(actions, "Delete", this::deletePreset);

        body.add(actions);
        body.add(gap(9));

        JButton clearAll = smallButton("Clear all 28 slots");

        clearAll.setAlignmentX(Component.LEFT_ALIGNMENT);
        clearAll.setMaximumSize(new Dimension(PANEL_WIDTH, 28));
        clearAll.addActionListener(e -> clearAllSlots());

        body.add(clearAll);
    }

    // =========================
    // UI helpers
    // =========================

    private JButton smallButton(String text)
    {
        JButton button = new JButton(text);

        button.setMargin(new Insets(1, 1, 1, 1));
        button.setFocusPainted(false);
        button.setFont(selected.getFont());

        return button;
    }

    private void addActionButton(
            JPanel panel, String text, Runnable action)
    {
        JButton button = smallButton(text);
        button.addActionListener(e -> action.run());
        panel.add(button);
    }

    private JLabel heading(String text)
    {
        JLabel label = new JLabel(text);

        label.setFont(selected.getFont());
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        label.setMaximumSize(new Dimension(PANEL_WIDTH, 22));

        return label;
    }

    private Component gap(int height)
    {
        return Box.createRigidArea(new Dimension(0, height));
    }

    private boolean isLight(Color color)
    {
        return color.getRed() * 299
                + color.getGreen() * 587
                + color.getBlue() * 114 > 128000;
    }

    private void addColorButton(
            JPanel palette, String name, Color color)
    {
        JButton button = smallButton(name);

        button.setOpaque(true);
        button.setBackground(color);
        button.setForeground(isLight(color)
                ? Color.BLACK : Color.WHITE);

        button.addActionListener(e ->
        {
            paintColor = color;
            erase = false;
            custom = false;
            selected.setText("Selected: " + name);
        });

        palette.add(button);
    }

    // =========================
    // Inventory color management
    // =========================

    private void paintSlot(int slot)
    {
        loadColors();

        if (erase)
        {
            colors[slot] = null;
        }
        else if (custom)
        {
            Color picked = JColorChooser.showDialog(
                    this,
                    "Color for slot " + (slot + 1),
                    colors[slot] == null ? Color.GREEN : colors[slot]
            );

            if (picked == null)
            {
                return;
            }

            loadColors();
            colors[slot] = picked;
        }
        else
        {
            colors[slot] = paintColor;
        }

        saveColors();
        refresh();
    }

    private void clearAllSlots()
    {
        int result = JOptionPane.showConfirmDialog(
                this,
                "Clear all 28 slots?",
                "Clear slots",
                JOptionPane.YES_NO_OPTION
        );

        if (result == JOptionPane.YES_OPTION)
        {
            Arrays.fill(colors, null);
            saveColors();
            refresh();
        }
    }

    void reloadFromConfig()
    {
        loadColors();
        refresh();
    }

    private void loadColors()
    {
        String raw = manager.getConfiguration(GROUP, SLOT_COLORS);

        Arrays.fill(colors, null);

        if (raw == null)
        {
            return;
        }

        String[] parts = raw.split(",", -1);
        int limit = Math.min(SLOT_COUNT, parts.length);

        for (int i = 0; i < limit; i++)
        {
            try
            {
                if (!parts[i].isEmpty())
                {
                    colors[i] = new Color(
                            Integer.parseInt(parts[i], 16));
                }
            }
            catch (IllegalArgumentException ignored)
            {
                colors[i] = null;
            }
        }
    }

    private void saveColors()
    {
        StringBuilder data = new StringBuilder();

        for (int i = 0; i < SLOT_COUNT; i++)
        {
            if (i > 0)
            {
                data.append(',');
            }

            if (colors[i] != null)
            {
                data.append(String.format(
                        "%06X", colors[i].getRGB() & 0xFFFFFF));
            }
        }

        manager.setConfiguration(
                GROUP, SLOT_COLORS, data.toString());
    }

    private void refresh()
    {
        for (int i = 0; i < SLOT_COUNT; i++)
        {
            Color color = colors[i];

            buttons[i].setBackground(
                    color == null ? EMPTY_COLOR : color);

            buttons[i].setForeground(
                    color != null && isLight(color)
                            ? Color.BLACK : Color.WHITE);
        }
    }

    // =========================
    // Preset management
    // =========================

    private List<String> names()
    {
        String raw = manager.getConfiguration(GROUP, PRESET_NAMES);

        if (raw == null || raw.isEmpty())
        {
            return new ArrayList<>();
        }

        return new ArrayList<>(Arrays.asList(raw.split("\\|")));
    }

    private void savePresetNames(List<String> names)
    {
        manager.setConfiguration(
                GROUP, PRESET_NAMES, String.join("|", names));
    }

    private void refreshPresets()
    {
        Object old = presets.getSelectedItem();
        List<String> list = names();

        presets.removeAllItems();

        for (String name : list)
        {
            presets.addItem(name);
        }

        if (old != null && list.contains(old))
        {
            presets.setSelectedItem(old);
        }
    }

    private boolean validName(String name)
    {
        if (name != null && name.matches("[a-zA-Z0-9 _-]{1,30}"))
        {
            return true;
        }

        JOptionPane.showMessageDialog(
                this,
                "Use 1-30 letters, numbers, spaces, - or _."
        );

        return false;
    }

    private void storePreset(String name)
    {
        loadColors();
        saveColors();

        manager.setConfiguration(
                GROUP,
                PRESET_PREFIX + name,
                manager.getConfiguration(GROUP, SLOT_COLORS)
        );
    }

    private void saveCurrentPreset()
    {
        String name = (String) presets.getSelectedItem();

        if (name == null || !names().contains(name))
        {
            return;
        }

        storePreset(name);
        refresh();
    }

    private void savePreset()
    {
        String name = JOptionPane.showInputDialog(
                this, "Name your layout:");

        if (name == null)
        {
            return;
        }

        name = name.trim();

        if (!validName(name))
        {
            return;
        }

        List<String> list = names();

        if (list.contains(name))
        {
            int result = JOptionPane.showConfirmDialog(
                    this,
                    "Overwrite saved layout '" + name + "'?",
                    "Confirm overwrite",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );

            if (result != JOptionPane.YES_OPTION)
            {
                return;
            }
        }
        else
        {
            list.add(name);
        }

        if (list.size() > MAX_PRESETS)
        {
            JOptionPane.showMessageDialog(
                    this, "Maximum 30 layouts.");

            return;
        }

        storePreset(name);
        savePresetNames(list);

        refreshPresets();
        presets.setSelectedItem(name);
    }

    private void loadPreset()
    {
        String name = (String) presets.getSelectedItem();

        if (name == null)
        {
            return;
        }

        String raw = manager.getConfiguration(
                GROUP, PRESET_PREFIX + name);

        if (raw == null)
        {
            return;
        }

        manager.setConfiguration(GROUP, SLOT_COLORS, raw);

        loadColors();
        refresh();
    }

    private void renamePreset()
    {
        String oldName = (String) presets.getSelectedItem();

        if (oldName == null)
        {
            return;
        }

        String newName = JOptionPane.showInputDialog(
                this,
                "New name for '" + oldName + "':",
                oldName
        );

        if (newName == null)
        {
            return;
        }

        newName = newName.trim();

        if (!validName(newName) || newName.equals(oldName))
        {
            return;
        }

        List<String> list = names();

        if (list.contains(newName))
        {
            JOptionPane.showMessageDialog(
                    this, "That name already exists.");

            return;
        }

        String data = manager.getConfiguration(
                GROUP, PRESET_PREFIX + oldName);

        if (data == null)
        {
            JOptionPane.showMessageDialog(
                    this, "Preset data missing.");

            return;
        }

        int index = list.indexOf(oldName);

        if (index < 0)
        {
            return;
        }

        manager.setConfiguration(
                GROUP, PRESET_PREFIX + newName, data);

        list.set(index, newName);
        savePresetNames(list);

        manager.unsetConfiguration(
                GROUP, PRESET_PREFIX + oldName);

        refreshPresets();
        presets.setSelectedItem(newName);
    }

    private void deletePreset()
    {
        String name = (String) presets.getSelectedItem();

        if (name == null)
        {
            return;
        }

        int result = JOptionPane.showConfirmDialog(
                this,
                "Delete layout '" + name + "'?",
                "Delete",
                JOptionPane.YES_NO_OPTION
        );

        if (result != JOptionPane.YES_OPTION)
        {
            return;
        }

        List<String> list = names();
        list.remove(name);

        manager.unsetConfiguration(
                GROUP, PRESET_PREFIX + name);

        savePresetNames(list);
        refreshPresets();
    }
}