package com.mimicenzymes.litematicafiller.chesttracker;

import com.mimicenzymes.litematicafiller.network.OpenInventoryPacket;
import fi.dy.masa.malilib.util.InventoryUtils;
import net.minecraft.block.Block;
import net.minecraft.block.ShulkerBoxBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import org.jetbrains.annotations.NotNull;
import red.jackf.chesttracker.api.memory.CommonKeys;
import red.jackf.chesttracker.api.memory.Memory;
import red.jackf.chesttracker.impl.memory.MemoryBankAccessImpl;
import red.jackf.chesttracker.impl.memory.MemoryBankImpl;
import red.jackf.chesttracker.impl.memory.MemoryKeyImpl;
import red.jackf.whereisit.api.SearchRequest;
import red.jackf.whereisit.client.api.events.SearchRequestPopulator;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

public class FillerSearchItem {
    @NotNull
    static MinecraftClient client = MinecraftClient.getInstance();
    static AtomicBoolean hasItem = new AtomicBoolean(false);
    static boolean isFillerMemory = false;
    static Map<Identifier, Map<BlockPos, Memory>> currItems = new LinkedHashMap<>();
    public static int page = 0;
    public static int maxPage = 0;

    public static void initPage() {
        if (currItems.isEmpty()) return;
        maxPage = 0;
        page = 0;
        currItems.forEach((k, v) -> {
            if (v == null) return;
            maxPage += v.size();
        });
    }

    public static void openInventory(int p) {
        if (currItems.isEmpty() || client.player == null) return;
        client.player.closeHandledScreen();
        final int[] pageFix = {p};
        currItems.forEach((k, v) -> {
            if (OpenInventoryPacket.key != null || v == null || k == null) return;
            if (pageFix[0] > v.size() - 1) {
                pageFix[0] -= v.size();
            } else {
                v.entrySet().stream().skip(pageFix[0]).findFirst().ifPresent((value) ->
                        OpenInventoryPacket.sendOpenInventory(value.getKey(),
                                RegistryKey.of(RegistryKeys.WORLD, k)));
            }
        });
    }

    public static boolean search(boolean isFillerMemory) {
        FillerSearchItem.isFillerMemory = isFillerMemory;
        MemoryBankImpl memoryBank = FillerMemoryUtils.getLoadedBank().orElse(null);
        if (memoryBank != null) {
            Map<Identifier, MemoryKeyImpl> memories = memoryBank.getMemories();
            if (FillerMemoryUtils.currentMemoryKey != null) {
                Map<Identifier, Map<BlockPos, Memory>> itemMemoryMap = new LinkedHashMap<>();
                Map<BlockPos, Memory> blockPosMemoryMap = memoriesSearch(
                        FillerMemoryUtils.currentMemoryKey, FillerMemoryUtils.itemStack, memoryBank);
                itemMemoryMap.put(FillerMemoryUtils.currentMemoryKey, blockPosMemoryMap);

                memories.keySet().forEach(key -> {
                    if (!hasItem.get() && !key.equals(FillerMemoryUtils.currentMemoryKey)) {
                        Map<BlockPos, Memory> blockPosMemoryMap1 = memoriesSearch(
                                key, FillerMemoryUtils.itemStack, memoryBank);
                        itemMemoryMap.put(key, blockPosMemoryMap1);
                    }
                });
                currItems = itemMemoryMap;
                initPage();
            }
            if (hasItem.get()) {
                hasItem.set(false);
                return true;
            }
            hasItem.set(false);
        }
        return false;
    }

    public static Map<BlockPos, Memory> memoriesSearch(Identifier key, ItemStack itemStack,
                                                        MemoryBankImpl memoryBank) {
        if (key == null || itemStack == null) return null;
        ClientPlayerEntity player = client.player;
        if (player == null) return null;
        if (memoryBank != null && memoryBank.getMemories() != null
                && memoryBank.getMemories().get(key) != null
                && !CommonKeys.ENDER_CHEST_KEY.equals(key)) {
            SearchRequest searchRequest = new SearchRequest();
            SearchRequestPopulator.addItemStack(searchRequest, itemStack,
                    SearchRequestPopulator.Context.FAVOURITE);
            int range = memoryBank.getMetadata().getSearchSettings().searchRange;
            double rangeSquared = range == Integer.MAX_VALUE ? Integer.MAX_VALUE : range * range;

            Map<BlockPos, Memory> itemsMap = new LinkedHashMap<>();
            for (Map.Entry<BlockPos, Memory> entry :
                    memoryBank.getMemories().get(key).getMemories().entrySet()) {
                if (entry.getKey().getSquaredDistance(player.getPos()) > rangeSquared
                        && range != Integer.MAX_VALUE) continue;
                if (entry.getValue().items().stream()
                        .filter(item -> SearchRequest.check(item, searchRequest))
                        .anyMatch(item -> !isFillerMemory
                                || !((Block.getBlockFromItem(item.getItem())) instanceof ShulkerBoxBlock))) {
                    if (isFillerMemory) {
                        OpenInventoryPacket.sendOpenInventory(entry.getKey(),
                                RegistryKey.of(RegistryKeys.WORLD, key));
                        hasItem.set(true);
                        return null;
                    }
                    itemsMap.put(entry.getKey(), entry.getValue());
                }
            }
            return itemsMap;
        }
        return null;
    }

    public static boolean areStacksEquivalent(@NotNull ItemStack stack1,
                                               @NotNull ItemStack memoryStack) {
        if (Registries.ITEM.getId(stack1.getItem()).toString().contains("shulker_box")
                && Registries.ITEM.getId(memoryStack.getItem()).toString().contains("shulker_box")) {
            return (InventoryUtils.getStoredItems(stack1).isEmpty()
                    && InventoryUtils.getStoredItems(memoryStack).isEmpty()
                    && stack1.getName().getString().equals(memoryStack.getName().getString()))
                    || (!InventoryUtils.getStoredItems(stack1).isEmpty()
                    && !InventoryUtils.getStoredItems(memoryStack).isEmpty()
                    && stack1.getName().getString().equals(memoryStack.getName().getString())
                    && compArray(InventoryUtils.getStoredItems(stack1, -1),
                    InventoryUtils.getStoredItems(memoryStack, -1)));
        } else if (Registries.ITEM.getId(memoryStack.getItem()).toString().contains("shulker_box")) {
            return true;
        }
        return stack1.getName().getString().equals(memoryStack.getName().getString());
    }

    private static boolean compArray(List<ItemStack> list1, List<ItemStack> list2) {
        if (list1.size() != list2.size()) return false;
        for (int i = 0; i < list1.size(); i++) {
            if (!InventoryUtils.areStacksEqual(list1.get(i), list2.get(i))) return false;
        }
        return true;
    }
}
