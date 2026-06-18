package com.mimicenzymes.litematicafiller.network;

import com.mimicenzymes.litematicafiller.config.Configs;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.mob.ShulkerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ChunkTicketType;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;

import java.util.*;

import static net.minecraft.block.ShulkerBoxBlock.FACING;

public class OpenInventoryPacket {

    @NotNull
    static MinecraftClient client = MinecraftClient.getInstance();

    private static final ChunkTicketType<ChunkPos> OPEN_TICKET = ChunkTicketType.create("openInv", Comparator.comparingLong(ChunkPos::toLong), 2);
    public static HashMap<ServerPlayerEntity, TickList> tickMap = new HashMap<>();
    public static boolean openIng = false;
    public static RegistryKey<World> key = null;
    public static BlockPos pos = null;
    public static boolean isRemote = false;
    public static boolean clientTry = false;
    public static long clientTryTime = 0;
    public static long remoteTime = 0;
    public static ArrayList<ServerPlayerEntity> playerlist = new ArrayList<>();

    private static final Identifier OPEN_INVENTORY = Identifier.of("remoteinventory", "open_inventory");
    private static final Identifier OPEN_RETURN = Identifier.of("openreturn", "open_return");
    private static final Identifier HELLO_REMOTE_INTERACTIONS = Identifier.of("hello", "hello_remote_interactions");

    public static class OpenPackage implements CustomPayload {
        public static final Id<OpenPackage> OPEN_INVENTORY_ID = new Id<>(OPEN_INVENTORY);
        public static final PacketCodec<RegistryByteBuf, OpenPackage> CODEC = new PacketCodec<>() {
            @Override
            public void encode(RegistryByteBuf buf, OpenPackage value) {
                buf.writeRegistryKey(value.world);
                buf.writeBlockPos(value.pos);
            }

            @Override
            public OpenPackage decode(RegistryByteBuf buf) {
                OpenPackage openPackage = new OpenPackage();
                openPackage.world = buf.readRegistryKey(RegistryKeys.WORLD);
                openPackage.pos = buf.readBlockPos();
                return openPackage;
            }
        };
        public RegistryKey<World> world = null;
        public BlockPos pos = null;

        public OpenPackage() {}

        @Override
        public Id<? extends CustomPayload> getId() {
            return OPEN_INVENTORY_ID;
        }
    }

    public static class HelloPackage implements CustomPayload {
        public static final Id<HelloPackage> HELLO_REMOTE_INTERACTIONS_ID = new Id<>(HELLO_REMOTE_INTERACTIONS);
        public static final PacketCodec<RegistryByteBuf, HelloPackage> CODEC = new PacketCodec<>() {
            @Override
            public void encode(RegistryByteBuf buf, HelloPackage value) {}

            @Override
            public HelloPackage decode(RegistryByteBuf buf) {
                return new HelloPackage();
            }
        };

        @Override
        public Id<? extends CustomPayload> getId() {
            return HELLO_REMOTE_INTERACTIONS_ID;
        }
    }

    public static class ReturnPackage implements CustomPayload {
        public BlockState state = null;
        public boolean isOpen = false;
        public static final Id<ReturnPackage> OPEN_RETURN_ID = new Id<>(OPEN_RETURN);
        public static final PacketCodec<RegistryByteBuf, ReturnPackage> CODEC = new PacketCodec<>() {
            @Override
            public void encode(RegistryByteBuf buf, ReturnPackage value) {
                buf.writeInt(Block.getRawIdFromState(value.state));
                buf.writeBoolean(value.isOpen);
            }

            @Override
            public ReturnPackage decode(RegistryByteBuf buf) {
                ReturnPackage returnPackage = new ReturnPackage();
                returnPackage.state = Block.getStateFromRawId(buf.readInt());
                returnPackage.isOpen = buf.readBoolean();
                return returnPackage;
            }
        };

        @Override
        public Id<? extends CustomPayload> getId() {
            return OPEN_RETURN_ID;
        }
    }

    public static void init() {
        if (com.mimicenzymes.litematicafiller.dependency.DependencyChecker.HAS_PRINTER) {
            System.out.println("[OpenInventoryPacket] Printer detected, skipping payload registration to avoid conflicts.");
            return;
        }
        try { PayloadTypeRegistry.playC2S().register(OpenPackage.OPEN_INVENTORY_ID, OpenPackage.CODEC); } catch (IllegalArgumentException ignored) {}
        try { PayloadTypeRegistry.playC2S().register(ReturnPackage.OPEN_RETURN_ID, ReturnPackage.CODEC); } catch (IllegalArgumentException ignored) {}
        try { PayloadTypeRegistry.playC2S().register(HelloPackage.HELLO_REMOTE_INTERACTIONS_ID, HelloPackage.CODEC); } catch (IllegalArgumentException ignored) {}
        try { PayloadTypeRegistry.playS2C().register(OpenPackage.OPEN_INVENTORY_ID, OpenPackage.CODEC); } catch (IllegalArgumentException ignored) {}
        try { PayloadTypeRegistry.playS2C().register(ReturnPackage.OPEN_RETURN_ID, ReturnPackage.CODEC); } catch (IllegalArgumentException ignored) {}
        try { PayloadTypeRegistry.playS2C().register(HelloPackage.HELLO_REMOTE_INTERACTIONS_ID, HelloPackage.CODEC); } catch (IllegalArgumentException ignored) {}
    }

    public static void registerReceivePacket() {
        ServerPlayNetworking.registerGlobalReceiver(OpenPackage.OPEN_INVENTORY_ID, (payload, context) -> {
            BlockPos pos = null;
            RegistryKey<World> world = null;

            // 处理不同模组的 Payload 类
            if (payload instanceof OpenPackage p) {
                pos = p.pos;
                world = p.world;
            } else {
                try {
                    // 尝试通过反射从 printer 的 OpenPackage 中获取数据
                    java.lang.reflect.Field posField = payload.getClass().getDeclaredField("pos");
                    java.lang.reflect.Field worldField = payload.getClass().getDeclaredField("world");
                    posField.setAccessible(true);
                    worldField.setAccessible(true);
                    pos = (BlockPos) posField.get(payload);
                    world = (RegistryKey<World>) worldField.get(payload);
                } catch (Exception e) {
                    System.err.println("[OpenInventoryPacket] Failed to extract data from unknown OpenPackage: " + e.getMessage());
                }
            }

            if (pos != null && world != null) {
                final BlockPos finalPos = pos;
                final RegistryKey<World> finalWorld = world;
                context.player().getServer().execute(() -> openInv(context.player().getServer(), context.player(), finalPos, finalWorld));
            }
        });
    }

    public static void registerClientReceivePacket() {
        ClientPlayNetworking.registerGlobalReceiver(ReturnPackage.OPEN_RETURN_ID, (payload, context) -> {
            BlockState state = null;
            boolean isOpen = false;

            if (payload instanceof ReturnPackage p) {
                state = p.state;
                isOpen = p.isOpen;
            } else {
                try {
                    java.lang.reflect.Field stateField = payload.getClass().getDeclaredField("state");
                    java.lang.reflect.Field isOpenField = payload.getClass().getDeclaredField("isOpen");
                    stateField.setAccessible(true);
                    isOpenField.setAccessible(true);
                    state = (BlockState) stateField.get(payload);
                    isOpen = (boolean) isOpenField.get(payload);
                } catch (Exception e) {
                    System.err.println("[OpenInventoryPacket] Failed to extract data from unknown ReturnPackage: " + e.getMessage());
                }
            }

            if (state != null) {
                final BlockState finalState = state;
                final boolean finalIsOpen = isOpen;
                client.execute(() -> openReturn(finalIsOpen, finalState));
            }
        });

        ClientPlayNetworking.registerGlobalReceiver(HelloPackage.HELLO_REMOTE_INTERACTIONS_ID, (payload, context) -> {
            isRemote = true;
            client.execute(() -> {
                if (Configs.AUTO_INVENTORY.getBooleanValue()) {
                    actionBar("已自动启用远程交互容器!!!");
                    Configs.CLOUD_INVENTORY.setBooleanValue(true);
                }
            });
        });
    }

    public static void helloRemote(ServerPlayerEntity player) {
        if (com.mimicenzymes.litematicafiller.dependency.DependencyChecker.HAS_PRINTER) {
            try {
                Class<?> helloClass = Class.forName("me.aleksilassila.litematica.printer.printer.zxy.inventory.OpenInventoryPacket$HelloPackage");
                CustomPayload hello = (CustomPayload) helloClass.getDeclaredConstructor().newInstance();
                ServerPlayNetworking.send(player, hello);
                return;
            } catch (Exception e) {
                System.err.println("[OpenInventoryPacket] Failed to send printer HelloPackage: " + e.getMessage());
            }
        }
        ServerPlayNetworking.send(player, new HelloPackage());
    }

    public static void openInv(MinecraftServer server, ServerPlayerEntity player, BlockPos pos, RegistryKey<World> key) {
        ServerWorld world = server.getWorld(key);
        if (world == null) return;
        BlockState blockState = world.getBlockState(pos);
        if (blockState == null) {
            world.getChunkManager().addTicket(OPEN_TICKET, new ChunkPos(pos), 2, new ChunkPos(pos));
        }
        playerlist.add(player);
        if (blockState == null) return;
        tickMap.put(player, new TickList(blockState.getBlock(), world, pos, blockState));
        BlockEntity blockEntity = world.getBlockEntity(pos);
        boolean isInv = isContainer(blockEntity);

        if (!isInv || blockState.isAir() || (blockEntity instanceof ShulkerBoxBlockEntity entity &&
                !client.world.isSpaceEmpty(ShulkerEntity.calculateBoundingBox(1.0F, blockState.get(FACING), 0.0F, 0.5F, pos.toBottomCenterPos()).offset(pos).contract(1.0E-6)) &&
                entity.getAnimationStage() == ShulkerBoxBlockEntity.AnimationStage.CLOSED)) {
            System.out.println("openFail" + pos);
            openReturn(player, blockState, false);
            return;
        }

        ActionResult r = blockState.onUse(world, player, new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false));

        if ((r != null && (!r.equals(ActionResult.CONSUME) && !r.equals(ActionResult.SUCCESS)))) {
            System.out.println("openFail" + pos);
            openReturn(player, blockState, false);
            return;
        }
        openReturn(player, blockState, true);
    }

    public static void sendOpenInventory(BlockPos pos, RegistryKey<World> key) {
        OpenInventoryPacket.pos = null;
        OpenInventoryPacket.key = null;
        if (client.player != null && !client.player.currentScreenHandler.equals(client.player.playerScreenHandler))
            client.player.closeHandledScreen();
        openIng = true;
        OpenInventoryPacket.pos = pos;
        OpenInventoryPacket.key = key;

        if (com.mimicenzymes.litematicafiller.dependency.DependencyChecker.HAS_PRINTER) {
            try {
                Class<?> openClass = Class.forName("me.aleksilassila.litematica.printer.printer.zxy.inventory.OpenInventoryPacket$OpenPackage");
                CustomPayload openPkg = (CustomPayload) openClass.getDeclaredConstructor().newInstance();
                java.lang.reflect.Field worldField = openClass.getDeclaredField("world");
                java.lang.reflect.Field posField = openClass.getDeclaredField("pos");
                worldField.setAccessible(true);
                posField.setAccessible(true);
                worldField.set(openPkg, key);
                posField.set(openPkg, pos);
                ClientPlayNetworking.send(openPkg);
                return;
            } catch (Exception e) {
                System.err.println("[OpenInventoryPacket] Failed to send printer OpenPackage: " + e.getMessage());
            }
        }

        OpenPackage openPackage = new OpenPackage();
        openPackage.world = key;
        openPackage.pos = pos;
        ClientPlayNetworking.send(openPackage);
    }

    public static void openReturn(boolean open, BlockState state) {
        if (clientTry) {
            actionBar("已自动启用远程交互容器!!!");
            Configs.CLOUD_INVENTORY.setBooleanValue(true);
            key = null;
            pos = null;
            remoteTime = 0;
            openIng = false;
            clientTry = false;
            return;
        }
        if (open) {
            com.mimicenzymes.litematicafiller.chesttracker.FillerMemoryUtils.blockState = state;
        } else {
            if (key != null) {
                String translationKey = key.getValue().toTranslationKey();
                if (client.player != null)
                    client.player.sendMessage(Text.of("打开容器失败 \n位于" + translationKey + "  " + pos.toCenterPos().toString()), false);

                com.mimicenzymes.litematicafiller.chesttracker.FillerMemoryUtils.getLoadedBank().ifPresent(bank ->
                        bank.removeMemory(key.getValue(), pos));
            }
            if (MinecraftClient.getInstance().player != null) {
                MinecraftClient.getInstance().player.closeHandledScreen();
            }
            openIng = false;
            key = null;
            pos = null;
        }
    }

    public static void openReturn(ServerPlayerEntity player, BlockState state, boolean open) {
        if (com.mimicenzymes.litematicafiller.dependency.DependencyChecker.HAS_PRINTER) {
            try {
                Class<?> returnClass = Class.forName("me.aleksilassila.litematica.printer.printer.zxy.inventory.OpenInventoryPacket$ReturnPackage");
                CustomPayload returnPkg = (CustomPayload) returnClass.getDeclaredConstructor().newInstance();
                java.lang.reflect.Field stateField = returnClass.getDeclaredField("state");
                java.lang.reflect.Field isOpenField = returnClass.getDeclaredField("isOpen");
                stateField.setAccessible(true);
                isOpenField.setAccessible(true);
                stateField.set(returnPkg, state);
                isOpenField.set(returnPkg, open);
                ServerPlayNetworking.send(player, returnPkg);
                return;
            } catch (Exception e) {
                System.err.println("[OpenInventoryPacket] Failed to send printer ReturnPackage: " + e.getMessage());
            }
        }
        ReturnPackage returnPackage = new ReturnPackage();
        returnPackage.state = state;
        returnPackage.isOpen = open;
        ServerPlayNetworking.send(player, returnPackage);
    }

    public static void reSet() {
        key = null;
        pos = null;
        openIng = false;
    }

    public static void tick() {
        if (!Configs.AUTO_INVENTORY.getBooleanValue()) return;
        if (remoteTime != 0 && !isRemote && remoteTime + 3000L < System.currentTimeMillis()) {
            if (!clientTry) {
                clientTryTime = System.currentTimeMillis();
                sendOpenInventory(new BlockPos(0, -999, 0), client.player.clientWorld.getRegistryKey());
            }
            clientTry = true;
            if (clientTryTime + 3000L < System.currentTimeMillis() && clientTry) {
                actionBar("已自动关闭远程交互容器");
                Configs.CLOUD_INVENTORY.setBooleanValue(false);
                remoteTime = 0;
                clientTry = false;
            }
        }
    }

    public static boolean isContainer(BlockEntity blockEntity) {
        return blockEntity instanceof Inventory;
    }

    public static void actionBar(String message) {
        if (MinecraftClient.getInstance().inGameHud != null) {
            MinecraftClient.getInstance().inGameHud.setOverlayMessage(Text.of(message), false);
        }
    }

    public static class TickList {
        public Block block;
        public ServerWorld world;
        public BlockPos pos;
        public BlockState blockState;

        public TickList(Block block, ServerWorld world, BlockPos pos, BlockState state) {
            this.block = block;
            this.world = world;
            this.pos = pos;
            this.blockState = state;
        }
    }
}
