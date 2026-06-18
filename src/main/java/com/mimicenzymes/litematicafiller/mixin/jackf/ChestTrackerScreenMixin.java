package com.mimicenzymes.litematicafiller.mixin.jackf;

import com.mimicenzymes.litematicafiller.chesttracker.FillerMemoryUtils;
import fi.dy.masa.malilib.util.InventoryUtils;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import red.jackf.chesttracker.impl.gui.screen.ChestTrackerScreen;
import red.jackf.chesttracker.impl.gui.widget.ItemListWidget;
import red.jackf.chesttracker.impl.gui.widget.VerticalScrollWidget;
import red.jackf.chesttracker.impl.util.ItemStacks;

import java.util.*;

@Mixin(value = ChestTrackerScreen.class)
public abstract class ChestTrackerScreenMixin extends Screen {
    @Shadow(remap = false)
    private ItemListWidget itemList;
    @Shadow(remap = false)
    private VerticalScrollWidget scroll;
    @Shadow(remap = false)
    private List<ItemStack> items = Collections.emptyList();

    protected ChestTrackerScreenMixin(Text title) {
        super(title);
    }

    @Overwrite(remap = false)
    private void filter(String filter) {
        new Thread(() -> {
            List<ItemStack> filtered = new ArrayList<>(items.stream().filter(stack ->
                    InventoryUtils.getStoredItems(stack, -1).stream().anyMatch((stack2) ->
                            ItemStacks.defaultPredicate(stack2, filter))
            ).toList());

            filtered = filtered.stream().distinct().toList();
            this.itemList.setItems(filtered);
            this.scroll.setDisabled(filtered.size() <= 24);
        }).start();
    }

    @Shadow(remap = false)
    private Identifier currentMemoryKey;

    @Inject(at = @At("HEAD"), method = "updateItems", remap = false)
    private void upDateItems(CallbackInfo ci) {
        FillerMemoryUtils.currentMemoryKey = currentMemoryKey;
    }

    @Shadow
    public abstract void close();

    @Inject(at = @At("HEAD"), method = "keyPressed", cancellable = true)
    public void keyPressed1(int keyCode, int scanCode, int modifiers, CallbackInfoReturnable<Boolean> cir) {
        if (MinecraftClient.getInstance().options.inventoryKey.matchesKey(keyCode, scanCode)
                && !(this.getFocused() instanceof TextFieldWidget)) {
            this.close();
            cir.setReturnValue(true);
        }
    }
}
