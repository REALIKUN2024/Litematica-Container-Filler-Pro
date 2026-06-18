package com.mimicenzymes.litematicafiller.input;

import com.mimicenzymes.litematicafiller.config.Hotkeys;
import com.mimicenzymes.litematicafiller.dependency.DependencyChecker;
import fi.dy.masa.malilib.hotkeys.IHotkey;
import fi.dy.masa.malilib.hotkeys.IKeybindManager;
import fi.dy.masa.malilib.hotkeys.IKeybindProvider;
import fi.dy.masa.malilib.hotkeys.IKeyboardInputHandler;

public class InputHandler implements IKeybindProvider, IKeyboardInputHandler {
    private static final InputHandler INSTANCE = new InputHandler();
    public static InputHandler getInstance() { return INSTANCE; }

    private InputHandler() {
        Hotkeys.OPEN_CONFIG_GUI.getKeybind().setCallback(Callbacks.getInstance());
        Hotkeys.FILL_CONTAINER.getKeybind().setCallback(Callbacks.getInstance());
        Hotkeys.TOGGLE_CONTINUOUS.getKeybind().setCallback(Callbacks.getInstance());
        Hotkeys.TOGGLE_MODE.getKeybind().setCallback(Callbacks.getInstance());

        if (DependencyChecker.HAS_CHEST_TRACKER) {
            Hotkeys.FILLER_INVENTORY.getKeybind().setCallback(Callbacks.getInstance());
            Hotkeys.REMOVE_FILLER_INVENTORY.getKeybind().setCallback(Callbacks.getInstance());
            Hotkeys.SYNC_INVENTORY.getKeybind().setCallback(Callbacks.getInstance());
            Hotkeys.LAST.getKeybind().setCallback(Callbacks.getInstance());
            Hotkeys.NEXT.getKeybind().setCallback(Callbacks.getInstance());
            Hotkeys.DELETE.getKeybind().setCallback(Callbacks.getInstance());
        }
    }

    @Override
    public void addKeysToMap(IKeybindManager manager) {
        for (IHotkey hotkey : Hotkeys.HOTKEY_LIST) {
            manager.addKeybindToMap(hotkey.getKeybind());
        }
    }

    @Override
    public void addHotkeys(IKeybindManager manager) {}
}