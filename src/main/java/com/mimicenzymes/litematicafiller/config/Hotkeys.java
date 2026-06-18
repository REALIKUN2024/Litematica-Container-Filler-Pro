package com.mimicenzymes.litematicafiller.config;

import com.google.common.collect.ImmutableList;
import com.mimicenzymes.litematicafiller.dependency.DependencyChecker;
import fi.dy.masa.malilib.config.options.ConfigHotkey;
import fi.dy.masa.malilib.hotkeys.KeyAction;
import fi.dy.masa.malilib.hotkeys.KeybindSettings;

import java.util.ArrayList;
import java.util.List;

public class Hotkeys {
    public static final ConfigHotkey OPEN_CONFIG_GUI    = new ConfigHotkey("litematica_container_filler.hotkey.name.openConfigGui", "L,C", "litematica_container_filler.hotkey.comment.openConfigGui");
    public static final ConfigHotkey FILL_CONTAINER     = new ConfigHotkey("litematica_container_filler.hotkey.name.fillContainer", "V", "litematica_container_filler.hotkey.comment.fillContainer");
    public static final ConfigHotkey TOGGLE_CONTINUOUS  = new ConfigHotkey("litematica_container_filler.hotkey.name.toggleContinuous", "", "litematica_container_filler.hotkey.comment.toggleContinuous");
    public static final ConfigHotkey TOGGLE_MODE        = new ConfigHotkey("litematica_container_filler.hotkey.name.toggleMode", "", "litematica_container_filler.hotkey.comment.toggleMode");

    // Chest Tracker hotkeys
    public static final ConfigHotkey FILLER_INVENTORY       = new ConfigHotkey("litematica_container_filler.hotkey.name.addFillerInventory", "", "litematica_container_filler.hotkey.comment.addFillerInventory");
    public static final ConfigHotkey REMOVE_FILLER_INVENTORY = new ConfigHotkey("litematica_container_filler.hotkey.name.clearFillerInventory", "", "litematica_container_filler.hotkey.comment.clearFillerInventory");
    public static final ConfigHotkey SYNC_INVENTORY          = new ConfigHotkey("litematica_container_filler.hotkey.name.syncInventory", "", "litematica_container_filler.hotkey.comment.syncInventory");
    public static final ConfigHotkey LAST                    = new ConfigHotkey("litematica_container_filler.hotkey.name.lastContainer", "", KeybindSettings.create(KeybindSettings.Context.GUI, KeyAction.PRESS, false, false, false, true), "litematica_container_filler.hotkey.comment.lastContainer");
    public static final ConfigHotkey NEXT                    = new ConfigHotkey("litematica_container_filler.hotkey.name.nextContainer", "", KeybindSettings.create(KeybindSettings.Context.GUI, KeyAction.PRESS, false, false, false, true), "litematica_container_filler.hotkey.comment.nextContainer");
    public static final ConfigHotkey DELETE                  = new ConfigHotkey("litematica_container_filler.hotkey.name.deleteContainer", "", KeybindSettings.create(KeybindSettings.Context.GUI, KeyAction.PRESS, false, false, false, true), "litematica_container_filler.hotkey.comment.deleteContainer");

    public static final List<ConfigHotkey> HOTKEY_LIST;

    static {
        List<ConfigHotkey> list = new ArrayList<>();
        list.add(OPEN_CONFIG_GUI);
        list.add(FILL_CONTAINER);
        list.add(TOGGLE_CONTINUOUS);
        list.add(TOGGLE_MODE);

        if (DependencyChecker.HAS_CHEST_TRACKER) {
            list.add(FILLER_INVENTORY);
            list.add(REMOVE_FILLER_INVENTORY);
            list.add(SYNC_INVENTORY);
            list.add(LAST);
            list.add(NEXT);
            list.add(DELETE);
        }

        HOTKEY_LIST = ImmutableList.copyOf(list);
    }
}
