package com.mimicenzymes.litematicafiller.mixin.jackf;

import com.mimicenzymes.litematicafiller.chesttracker.FillerMemoryUtils;
import com.mimicenzymes.litematicafiller.chesttracker.FillerSearchItem;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import red.jackf.whereisit.api.SearchRequest;

@Mixin(SearchRequest.class)
public class SearchRequestMixin {
    @Inject(at = @At("RETURN"), method = "check", cancellable = true, remap = false)
    private static void check(ItemStack stack, SearchRequest request, CallbackInfoReturnable<Boolean> cir) {
        // 当填充器正在搜索物品时，使用自定义匹配覆盖（无论内置检查结果如何）
        if (FillerMemoryUtils.itemStack != null && !FillerMemoryUtils.itemStack.isEmpty()) {
            boolean b = FillerSearchItem.areStacksEquivalent(FillerMemoryUtils.itemStack, stack);
            if (b) cir.setReturnValue(true);
        }
    }
}
