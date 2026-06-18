package com.mimicenzymes.litematicafiller.chesttracker;

import com.mimicenzymes.litematicafiller.config.Configs;
import com.mimicenzymes.litematicafiller.dependency.DependencyChecker;
import com.mimicenzymes.litematicafiller.network.OpenInventoryPacket;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import red.jackf.chesttracker.api.memory.Memory;
import red.jackf.chesttracker.impl.memory.MemoryBankImpl;
import red.jackf.chesttracker.impl.memory.MemoryKeyImpl;
import red.jackf.whereisit.api.SearchRequest;
import red.jackf.whereisit.client.api.events.SearchRequestPopulator;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 将 Chest Tracker 库存搜索集成到 AutoFillerStateMachine 的桥接类。
 * 当填充器在玩家背包/潜影盒中找不到所需物品时，可调用此类搜索 Chest Tracker 记录的容器。
 */
public class ChestTrackerIntegration {

    public record FoundItemResult(BlockPos pos, Identifier dimension, boolean withinReach) {}

    /**
     * 在填充器库存中搜索指定物品。
     * @param target 需要的物品
     * @return 找到的结果列表（可能为空）
     */
    public static List<FoundItemResult> searchMemoryForItem(ItemStack target) {
        List<FoundItemResult> results = new ArrayList<>();
        System.out.println("[ChestTrackerIntegration.search] target=" + target + " HAS_CHEST_TRACKER=" + DependencyChecker.HAS_CHEST_TRACKER + " ENABLED=" + Configs.ENABLE_CHEST_TRACKER.getBooleanValue());
        if (!DependencyChecker.HAS_CHEST_TRACKER || !Configs.ENABLE_CHEST_TRACKER.getBooleanValue()) {
            System.out.println("[ChestTrackerIntegration.search] EXIT - not available");
            return results;
        }

        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return results;

        MemoryBankImpl memoryBank = null;
        
        // 如果安装了打印机，尝试获取其内存库
        if (com.mimicenzymes.litematicafiller.dependency.DependencyChecker.HAS_PRINTER) {
            try {
                Class<?> printerMemoryUtils = Class.forName("me.aleksilassila.litematica.printer.printer.zxy.chesttracker.MemoryUtils");
                java.lang.reflect.Field printerMemoryField = printerMemoryUtils.getDeclaredField("PRINTER_MEMORY");
                printerMemoryField.setAccessible(true);
                memoryBank = (MemoryBankImpl) printerMemoryField.get(null);
            } catch (Exception e) {
                System.err.println("[ChestTrackerIntegration] Failed to get printer memory bank: " + e.getMessage());
            }
        }
        
        // 如果没有打印机内存库，回退到 Chest Tracker 加载的库
        if (memoryBank == null) {
            memoryBank = FillerMemoryUtils.getLoadedBank().orElse(null);
        }

        System.out.println("[ChestTrackerIntegration.search] bank=" + (memoryBank != null) + " id=" + (memoryBank != null ? memoryBank.getId() : "null"));
        if (memoryBank == null) return results;

        Map<Identifier, MemoryKeyImpl> memories = memoryBank.getMemories();
        Identifier currentDim = client.world.getRegistryKey().getValue();

        SearchRequest searchRequest = new SearchRequest();
        SearchRequestPopulator.addItemStack(searchRequest, target, SearchRequestPopulator.Context.FAVOURITE);

        for (Map.Entry<Identifier, MemoryKeyImpl> dimEntry : memories.entrySet()) {
            Identifier dim = dimEntry.getKey();
            if (dimEntry.getValue() == null) continue;

            for (Map.Entry<BlockPos, Memory> entry : dimEntry.getValue().getMemories().entrySet()) {
                BlockPos pos = entry.getKey();
                Memory memory = entry.getValue();
                if (memory == null || memory.items() == null) continue;

                boolean found = memory.items().stream()
                        .anyMatch(item -> SearchRequest.check(item, searchRequest) || item.getItem() == target.getItem());

                if (found) {
                    double dist = client.player.getBlockInteractionRange();
                    boolean withinReach = dim.equals(currentDim)
                            && client.player.getEyePos().squaredDistanceTo(pos.toCenterPos()) <= dist * dist;
                    results.add(new FoundItemResult(pos, dim, withinReach));
                }
            }
        }

        System.out.println("[ChestTrackerIntegration.search] results=" + results.size() + " memoryBank memories=" + memoryBank.getMemories().size());
        return results;
    }

    /**
     * 尝试打开找到的容器。
     * @return 是否成功发送打开请求
     */
    public static boolean tryOpenContainer(FoundItemResult result) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player == null || client.world == null) return false;

        if (result.withinReach()) {
            // 距离足够近，直接物理交互
            if (client.interactionManager != null) {
                client.interactionManager.interactBlock(client.player,
                        net.minecraft.util.Hand.MAIN_HAND,
                        new net.minecraft.util.hit.BlockHitResult(
                                result.pos().toCenterPos(),
                                net.minecraft.util.math.Direction.UP,
                                result.pos(), false));
                return true;
            }
        } else if (Configs.ENABLE_CHEST_TRACKER.getBooleanValue()) {
            // 远程打开
            FillerMemoryUtils.itemStack = null;
            OpenInventoryPacket.sendOpenInventory(result.pos(),
                    RegistryKey.of(RegistryKeys.WORLD, result.dimension()));
            return true;
        } else {
            client.inGameHud.setOverlayMessage(
                    Text.of("容器距离过远: " + result.pos().toShortString()), false);
        }
        return false;
    }
}
