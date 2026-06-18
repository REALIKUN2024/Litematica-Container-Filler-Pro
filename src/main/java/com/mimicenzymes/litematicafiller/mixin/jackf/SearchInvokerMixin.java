package com.mimicenzymes.litematicafiller.mixin.jackf;

import com.mimicenzymes.litematicafiller.config.Configs;
import com.mimicenzymes.litematicafiller.chesttracker.FillerMemoryUtils;
import com.mimicenzymes.litematicafiller.chesttracker.FillerSearchItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import red.jackf.whereisit.api.SearchRequest;
import red.jackf.whereisit.client.api.events.SearchInvoker;

@Mixin(SearchInvoker.class)
public interface SearchInvokerMixin {
    @Inject(at = @At("RETURN"), method = "doSearch", remap = false)
    private static void doSearch(SearchRequest request, CallbackInfoReturnable<Boolean> cir) {
        if (Configs.ENABLE_CHEST_TRACKER.getBooleanValue()) {
            FillerMemoryUtils.request = request;
            FillerSearchItem.search(false);
            FillerSearchItem.openInventory(0);
        }
    }
}
