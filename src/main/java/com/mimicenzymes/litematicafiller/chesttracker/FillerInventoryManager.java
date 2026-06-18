package com.mimicenzymes.litematicafiller.chesttracker;

import com.mimicenzymes.litematicafiller.config.Configs;
import com.mimicenzymes.litematicafiller.network.OpenInventoryPacket;
import com.mimicenzymes.litematicafiller.utils.Filters;
import com.mimicenzymes.litematicafiller.utils.MyBox;
import fi.dy.masa.litematica.data.DataManager;
import fi.dy.masa.litematica.selection.AreaSelection;
import fi.dy.masa.litematica.selection.Box;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.mob.ShulkerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import org.jetbrains.annotations.NotNull;

import java.util.*;

import static net.minecraft.block.ShulkerBoxBlock.FACING;

public class FillerInventoryManager {
    @NotNull
    static MinecraftClient client = MinecraftClient.getInstance();

    public static boolean fillerMemorySync = false;

    // Container sync state machine
    public static LinkedList<BlockPos> syncPosList = new LinkedList<>();
    public static ArrayList<ItemStack> targetBlockInv;
    public static int syncNum = 0;
    static BlockPos syncBlockPos = null;
    static Map<ItemStack, Integer> targetItemsCount = new HashMap<>();
    static Map<ItemStack, Integer> playerItemsCount = new HashMap<>();

    public static void tick() {
        syncInv();
        OpenInventoryPacket.tick();
    }

    public static void startOrOffSyncInventory() {
        if (client.crosshairTarget != null && client.crosshairTarget.getType() == HitResult.Type.BLOCK
                && syncPosList.isEmpty()) {
            BlockPos pos = ((BlockHitResult) client.crosshairTarget).getBlockPos();
            BlockState blockState = client.world.getBlockState(pos);

            if (client.world != null) {
                BlockEntity blockEntity = client.world.getBlockEntity(pos);
                boolean isInventory = blockEntity instanceof Inventory;
                try {
                    if ((isInventory && blockState.createScreenHandlerFactory(client.world, pos) == null)
                            || (blockEntity instanceof ShulkerBoxBlockEntity entity
                            && !client.world.isSpaceEmpty(ShulkerEntity.calculateBoundingBox(1.0F,
                            blockState.get(FACING), 0.0F, 0.5F, pos.toBottomCenterPos())
                            .offset(pos).contract(1.0E-6))
                            && entity.getAnimationStage() == ShulkerBoxBlockEntity.AnimationStage.CLOSED)) {
                        client.inGameHud.setOverlayMessage(Text.of("容器无法打开"), false);
                    } else if (!isInventory) {
                        client.inGameHud.setOverlayMessage(Text.of("这不是容器 无法同步"), false);
                        return;
                    }
                } catch (Exception e) {
                    client.inGameHud.setOverlayMessage(Text.of("这不是容器 无法同步"), false);
                    return;
                }
            }

            String blockName = net.minecraft.registry.Registries.BLOCK.getId(
                    client.world.getBlockState(pos).getBlock()).toString();
            syncPosList.addAll(filterBlocksByName(blockName));
            if (!syncPosList.isEmpty()) {
                if (client.player == null) return;
                client.player.closeHandledScreen();
                if (!openInv(pos, false)) {
                    syncPosList = new LinkedList<>();
                    return;
                }
                syncNum = 1;
            }
        } else if (!syncPosList.isEmpty()) {
            syncPosList = new LinkedList<>();
            if (client.player != null) client.player.closeScreen();
            syncNum = 0;
            client.inGameHud.setOverlayMessage(Text.of("已取消同步"), false);
        }
    }

    private static boolean openInv(BlockPos pos, boolean ignoreThePrompt) {
        if (Configs.ENABLE_CHEST_TRACKER.getBooleanValue() && OpenInventoryPacket.key == null) {
            OpenInventoryPacket.sendOpenInventory(pos, client.world.getRegistryKey());
            return true;
        } else {
            if (client.player != null && client.player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos))
                    > Configs.FILL_RADIUS.getIntegerValue() * Configs.FILL_RADIUS.getIntegerValue()) {
                if (!ignoreThePrompt)
                    client.inGameHud.setOverlayMessage(Text.of("距离过远无法打开容器"), false);
                return false;
            }
            if (client.interactionManager != null) {
                client.interactionManager.interactBlock(client.player, net.minecraft.util.Hand.MAIN_HAND,
                        new BlockHitResult(Vec3d.ofCenter(pos), Direction.DOWN, pos, false));
                return true;
            }
            return false;
        }
    }

    public static void syncInv() {
        switch (syncNum) {
            case 1 -> {
                targetBlockInv = new ArrayList<>();
                targetItemsCount = new HashMap<>();
                if (client.player != null
                        && (!Configs.ENABLE_CHEST_TRACKER.getBooleanValue() || OpenInventoryPacket.openIng)
                        && !client.player.currentScreenHandler.equals(client.player.playerScreenHandler)) {
                    ScreenHandler sc = client.player.currentScreenHandler;
                    for (int i = 0; i < sc.slots.get(0).inventory.size(); i++) {
                        ItemStack copy = sc.slots.get(i).getStack().copy();
                        itemsCount(targetItemsCount, copy);
                        targetBlockInv.add(copy);
                    }
                    client.player.closeHandledScreen();
                    syncNum = 2;
                }
            }
            case 2 -> {
                if (client.player == null) return;
                client.inGameHud.setOverlayMessage(
                        Text.of("剩余 " + syncPosList.size() + " 个容器. 再次按下快捷键取消同步"), false);
                if (!client.player.currentScreenHandler.equals(client.player.playerScreenHandler)) return;
                DefaultedList<Slot> slots = client.player.playerScreenHandler.slots;
                playerItemsCount = new HashMap<>();
                slots.forEach(slot -> itemsCount(playerItemsCount, slot.getStack()));

                if ((!Configs.ENABLE_CHEST_TRACKER.getBooleanValue() || !OpenInventoryPacket.openIng)
                        && OpenInventoryPacket.key == null) {
                    for (BlockPos pos : syncPosList) {
                        if (!openInv(pos, true)) continue;
                        syncBlockPos = pos;
                        syncNum = 3;
                        break;
                    }
                }
                if (syncPosList.isEmpty()) {
                    syncNum = 0;
                    client.inGameHud.setOverlayMessage(Text.of("同步完成"), false);
                }
            }
            case 3 -> {
                ScreenHandler sc = client.player.currentScreenHandler;
                if (sc.equals(client.player.playerScreenHandler)) return;
                int size = Math.min(targetBlockInv.size(), sc.slots.get(0).inventory.size());
                int times = 0;
                for (int i = 0; i < size; i++) {
                    ItemStack item1 = sc.slots.get(i).getStack();
                    ItemStack item2 = targetBlockInv.get(i).copy();
                    int currNum = item1.getCount();
                    int tarNum = item2.getCount();
                    boolean same = ItemStack.areItemsAndComponentsEqual(item1, item2.copy()) && !item1.isEmpty();
                    if (ItemStack.areItemsAndComponentsEqual(item1, item2) && currNum == tarNum) continue;
                    if (same) {
                        while (currNum > tarNum) {
                            client.interactionManager.clickSlot(sc.syncId, i, 0,
                                    SlotActionType.THROW, client.player);
                            currNum--;
                        }
                    } else {
                        client.interactionManager.clickSlot(sc.syncId, i, 1,
                                SlotActionType.THROW, client.player);
                        times++;
                    }
                    boolean thereAreItems = false;
                    for (int i1 = size; i1 < sc.slots.size(); i1++) {
                        ItemStack stack = sc.slots.get(i1).getStack();
                        ItemStack currStack = sc.slots.get(i).getStack();
                        currNum = currStack.getCount();
                        boolean same2 = ItemStack.areItemsAndComponentsEqual(item2, stack);
                        if (same2 && !stack.isEmpty()) {
                            thereAreItems = true;
                            int i2 = stack.getCount();
                            client.interactionManager.clickSlot(sc.syncId, i1, 0,
                                    SlotActionType.PICKUP, client.player);
                            for (; currNum < tarNum && i2 > 0; i2--) {
                                client.interactionManager.clickSlot(sc.syncId, i, 1,
                                        SlotActionType.PICKUP, client.player);
                                currNum++;
                            }
                            client.interactionManager.clickSlot(sc.syncId, i1, 0,
                                    SlotActionType.PICKUP, client.player);
                        }
                        if (currNum != tarNum) times++;
                    }
                    if (!thereAreItems) times++;
                }
                if (times == 0) {
                    syncPosList.remove(syncBlockPos);
                    syncBlockPos = null;
                }
                client.player.closeHandledScreen();
                syncNum = 2;
            }
        }
    }

    private static void itemsCount(Map<ItemStack, Integer> itemsCount, ItemStack itemStack) {
        Optional<Map.Entry<ItemStack, Integer>> entry = itemsCount.entrySet().stream()
                .filter(e -> ItemStack.areItemsAndComponentsEqual(e.getKey(), itemStack))
                .findFirst();
        if (entry.isPresent()) {
            Integer count = entry.get().getValue();
            count += itemStack.getCount();
            itemsCount.put(entry.get().getKey(), count);
        } else {
            itemsCount.put(itemStack, itemStack.getCount());
        }
    }

    public static LinkedList<BlockPos> filterBlocksByName(String blockName) {
        LinkedList<BlockPos> blocks = new LinkedList<>();
        AreaSelection selection = DataManager.getSelectionManager().getCurrentSelection();
        if (selection == null) return blocks;
        List<Box> boxes = selection.getAllSubRegionBoxes();
        for (Box box : boxes) {
            MyBox myBox = new MyBox(box);
            for (BlockPos pos : myBox) {
                BlockState state = null;
                if (client.world != null) {
                    state = client.world.getBlockState(pos);
                }
                if (Filters.equalsName(blockName, state)) {
                    blocks.add(pos);
                }
            }
        }
        return blocks;
    }

    public static boolean canOpenInv(BlockPos pos) {
        if (client.world == null) return false;
        BlockState blockState = client.world.getBlockState(pos);
        BlockEntity blockEntity = client.world.getBlockEntity(pos);
        boolean isInventory = blockEntity instanceof Inventory;
        try {
            if ((isInventory && blockState.createScreenHandlerFactory(client.world, pos) == null)
                    || (blockEntity instanceof ShulkerBoxBlockEntity entity
                    && !client.world.isSpaceEmpty(ShulkerEntity.calculateBoundingBox(1.0F,
                    blockState.get(FACING), 0.0F, 0.5F, pos.toBottomCenterPos())
                    .offset(pos).contract(1.0E-6))
                    && entity.getAnimationStage() == ShulkerBoxBlockEntity.AnimationStage.CLOSED)) {
                return false;
            } else if (!isInventory) {
                return false;
            }
        } catch (Exception e) {
            return false;
        }
        return true;
    }
}
