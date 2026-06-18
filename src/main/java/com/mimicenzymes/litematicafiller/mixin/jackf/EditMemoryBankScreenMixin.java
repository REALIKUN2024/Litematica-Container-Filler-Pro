package com.mimicenzymes.litematicafiller.mixin.jackf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mimicenzymes.litematicafiller.chesttracker.FillerMemoryUtils;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import red.jackf.chesttracker.impl.gui.screen.EditMemoryBankScreen;
import red.jackf.chesttracker.impl.gui.screen.MemoryBankView;
import red.jackf.chesttracker.impl.memory.metadata.Metadata;

@Mixin(EditMemoryBankScreen.class)
public class EditMemoryBankScreenMixin {
    @Shadow(remap = false)
    @Final
    private MemoryBankView memoryBank;

    @Inject(at = @At("TAIL"), method = "save", remap = false)
    private void save(ButtonWidget button, CallbackInfo ci) {
        // 如果安装了打印机，则同步其元数据
        if (com.mimicenzymes.litematicafiller.dependency.DependencyChecker.HAS_PRINTER && memoryBank.id().contains("-printer")) {
            try {
                Class<?> printerMemoryUtils = Class.forName("me.aleksilassila.litematica.printer.printer.zxy.chesttracker.MemoryUtils");
                java.lang.reflect.Field printerMemoryField = printerMemoryUtils.getDeclaredField("PRINTER_MEMORY");
                printerMemoryField.setAccessible(true);
                red.jackf.chesttracker.impl.memory.MemoryBankImpl bank = (red.jackf.chesttracker.impl.memory.MemoryBankImpl) printerMemoryField.get(null);
                if (bank != null) {
                    bank.setMetadata(memoryBank.metadata());
                }
            } catch (Exception e) {
                System.err.println("[EditMemoryBankScreenMixin] Failed to sync printer metadata: " + e.getMessage());
            }
        }
    }

    @WrapOperation(at = @At(value = "INVOKE",
            target = "Lred/jackf/chesttracker/impl/storage/Storage;delete(Ljava/lang/String;)V"),
            method = "delete", remap = false)
    private void delete(String id, Operation<Void> original) {
        String[] split = id.split("-");
        if ("printer".equals(split[split.length - 1]) && com.mimicenzymes.litematicafiller.dependency.DependencyChecker.HAS_PRINTER) {
             try {
                Class<?> printerMemoryUtils = Class.forName("me.aleksilassila.litematica.printer.printer.zxy.chesttracker.MemoryUtils");
                java.lang.reflect.Method deleteMethod = printerMemoryUtils.getDeclaredMethod("deletePrinterMemory");
                deleteMethod.invoke(null);
            } catch (Exception e) {
                System.err.println("[EditMemoryBankScreenMixin] Failed to call printer deletePrinterMemory: " + e.getMessage());
                original.call(id);
            }
        } else {
            original.call(id);
        }
    }
}
