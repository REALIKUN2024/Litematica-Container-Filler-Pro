package com.mimicenzymes.litematicafiller.mixin.jackf;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mimicenzymes.litematicafiller.utils.PinYinSearch;
import net.minecraft.component.type.ItemEnchantmentsComponent;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Language;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import red.jackf.chesttracker.impl.util.ItemStacks;

@Mixin(ItemStacks.class)
public class ItemStackUtilMixin {

    @Inject(at = @At(value = "INVOKE",
            target = "Ljava/util/stream/Stream;anyMatch(Ljava/util/function/Predicate;)Z"),
            method = "enchantmentPredicate", cancellable = true)
    private static void stackEnchantmentFilter(ItemStack stack, String filter,
                                                CallbackInfoReturnable<Boolean> cir) {
        ItemEnchantmentsComponent enchantments = EnchantmentHelper.getEnchantments(stack);
        if (enchantments.getEnchantments().stream()
                .anyMatch(ench -> {
                    RegistryKey<Enchantment> enchantmentRegistryKey = ench.getKey().get();
                    String translationKey = enchantmentRegistryKey.getValue().toTranslationKey();
                    if (testLang(translationKey, filter)) return true;
                    return PinYinSearch.hasPinYin(translationKey, filter);
                })) cir.setReturnValue(true);
    }

    @Shadow(remap = false)
    private static boolean testLang(String key, String filter) {
        return false;
    }

    @WrapOperation(at = @At(value = "INVOKE",
            target = "Ljava/lang/String;contains(Ljava/lang/CharSequence;)Z"),
            method = "potionOrEffectPredicate")
    private static boolean potionOrEffectPredicate(String instance, CharSequence s,
                                                    Operation<Boolean> original) {
        return instance.contains(s) || PinYinSearch.hasPinYin(instance, s.toString());
    }

    @Inject(at = @At("HEAD"), method = "tagPredicate", cancellable = true)
    private static void stackTagFilter(ItemStack stack, String filter,
                                        CallbackInfoReturnable<Boolean> cir) {
        if (stack.getRegistryEntry().streamTags().anyMatch(tag ->
                PinYinSearch.hasPinYin(tag.id().getPath(), filter)))
            cir.setReturnValue(true);
    }

    @WrapOperation(at = @At(value = "INVOKE",
            target = "Ljava/lang/String;contains(Ljava/lang/CharSequence;)Z"),
            method = "tooltipPredicate")
    private static boolean tooltipPredicate(String instance, CharSequence s,
                                             Operation<Boolean> original) {
        return instance.contains(s) || PinYinSearch.hasPinYin(instance, s.toString());
    }

    @Inject(at = @At("HEAD"), method = "testLang", cancellable = true, remap = false)
    private static void testLang(String key, String filter, CallbackInfoReturnable<Boolean> cir) {
        if (Language.getInstance().hasTranslation(key)
                && PinYinSearch.hasPinYin(Language.getInstance().get(key).toLowerCase(), filter))
            cir.setReturnValue(true);
    }

    @Inject(at = @At("HEAD"), method = "namePredicate", cancellable = true)
    private static void stackNameFilter(ItemStack stack, String filter,
                                         CallbackInfoReturnable<Boolean> cir) {
        boolean b = PinYinSearch.hasPinYin(stack.getName().getString(), filter);
        if (b) cir.setReturnValue(true);
    }
}
