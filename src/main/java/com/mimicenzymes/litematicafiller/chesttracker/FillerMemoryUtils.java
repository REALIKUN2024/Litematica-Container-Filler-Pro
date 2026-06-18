package com.mimicenzymes.litematicafiller.chesttracker;

import com.mimicenzymes.litematicafiller.config.Configs;
import com.mimicenzymes.litematicafiller.network.OpenInventoryPacket;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.NotNull;
import red.jackf.chesttracker.api.memory.Memory;
import red.jackf.chesttracker.api.providers.MemoryBuilder;
import red.jackf.chesttracker.impl.memory.MemoryBankAccessImpl;
import red.jackf.chesttracker.impl.memory.MemoryBankImpl;
import red.jackf.chesttracker.impl.memory.metadata.Metadata;
import red.jackf.chesttracker.impl.storage.ConnectionSettings;
import red.jackf.chesttracker.impl.storage.Storage;
import red.jackf.jackfredlib.client.api.gps.Coordinate;
import red.jackf.whereisit.api.SearchRequest;
import red.jackf.whereisit.api.search.ConnectedBlocksGrabber;

import java.util.*;

public class FillerMemoryUtils {
    @NotNull
    static MinecraftClient client = MinecraftClient.getInstance();

    public static ItemStack itemStack = null;
    public static Identifier currentMemoryKey = null;
    public static BlockState blockState = null;
    public static SearchRequest request = null;

    public static Optional<MemoryBankImpl> getLoadedBank() {
        return MemoryBankAccessImpl.INSTANCE.getLoadedInternal();
    }

    public static void setup() {
        // 移除原有的 JOIN/DISCONNECT 事件，不再维护独立库存
    }

    /** 由 MixinClientPlayerEntity.closeHandledScreen 调用 */
    public static void saveMemory(ScreenHandler sc) {
        if (!Configs.ENABLE_CHEST_TRACKER.getBooleanValue()) return;

        // 如果安装了投影打印机，尝试调用其保存逻辑
        if (com.mimicenzymes.litematicafiller.dependency.DependencyChecker.HAS_PRINTER) {
            try {
                Class<?> printerMemoryUtils = Class.forName("me.aleksilassila.litematica.printer.printer.zxy.chesttracker.MemoryUtils");
                java.lang.reflect.Method saveMethod = printerMemoryUtils.getDeclaredMethod("saveMemory", ScreenHandler.class);
                saveMethod.invoke(null, sc);
            } catch (Exception e) {
                System.err.println("[FillerMemoryUtils] Failed to call printer saveMemory: " + e.getMessage());
            }
        }

        // 同时尝试保存到 Chest Tracker 当前加载的库（如果是普通打开容器）
        getLoadedBank().ifPresent(bank -> saveToBank(sc, bank));
        
        FillerInventoryManager.fillerMemorySync = false;
    }

    static void saveToBank(ScreenHandler screen, MemoryBankImpl bank) {
        if (bank == null) return;
        
        // 优先使用 OpenInventoryPacket 中的数据，因为它代表了当前真实打开的容器
        BlockPos memoryPos = OpenInventoryPacket.pos;
        Identifier memoryKey = OpenInventoryPacket.key != null ? OpenInventoryPacket.key.getValue() : null;
        
        if (memoryKey == null || memoryPos == null) {
            return;
        }

        // 只有在同步模式下或启用了远程交互时才处理
        if (!FillerInventoryManager.fillerMemorySync && !Configs.CLOUD_INVENTORY.getBooleanValue()) {
            return;
        }

        if (blockState == null && client.world != null) {
            blockState = client.world.getBlockState(memoryPos);
        }

        if (blockState == null || blockState.isAir()) {
            return;
        }

        List<ItemStack> items = screen.slots.stream()
                .filter(slot -> !(slot.inventory instanceof PlayerInventory))
                .map(Slot::getStack)
                .toList();
        
        if (items.isEmpty()) {
            return;
        }

        Memory memory = MemoryBuilder.create(items)
                .inContainer(blockState.getBlock())
                .otherPositions(List.of(memoryPos))
                .build();

        if (memory != null) {
            bank.addMemory(memoryKey, memoryPos, memory);
            Storage.save(bank);
        }
    }
}
