package com.mimicenzymes.litematicafiller.mixin.jackf;

import org.spongepowered.asm.mixin.Mixin;
import red.jackf.chesttracker.impl.memory.MemoryBankAccessImpl;

@Mixin(MemoryBankAccessImpl.class)
public abstract class MemoryBankAccessMixin {
    // 不再覆盖 loaded — filler bank 完全由 MemoryBankAccessImpl.loadOrCreate 管理
}
