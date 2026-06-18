package com.mimicenzymes.litematicafiller.core;

import net.minecraft.item.ItemStack;

public class ItemMatcher {

    public static boolean isSameItem(ItemStack current, ItemStack required) {
        if (current.isEmpty() || required.isEmpty()) return false;
        
        // 在 1.21.4 中，Litematica 的物品可能带有额外的组件（如 block_state 等）
        // 而实际库存中的物品可能没有。对于大多数填充需求，我们只需要匹配物品类型。
        if (current.getItem() != required.getItem()) return false;
        
        // 如果是特殊的容器类物品（如潜影盒），可能需要更严格的匹配，
        // 但目前为了提高填充成功率，我们优先保证类型一致。
        // 如果后续需要支持带有特定 NBT 的物品填充，可以在此增加组件检查。
        
        return true;
    }
}