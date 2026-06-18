package com.mimicenzymes.litematicafiller.mixin;

import com.mimicenzymes.litematicafiller.dependency.DependencyChecker;
import com.mimicenzymes.litematicafiller.chesttracker.FillerMemoryUtils;
import com.mimicenzymes.litematicafiller.network.OpenInventoryPacket;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerEntity.class)
public class MixinClientPlayerEntity extends AbstractClientPlayerEntity {
    public MixinClientPlayerEntity(ClientWorld world, GameProfile profile) {
        super(world, profile);
    }

    @Final
    @Shadow
    protected MinecraftClient client;

    @Inject(at = @At("HEAD"), method = "closeHandledScreen")
    public void close(CallbackInfo ci) {
        if (DependencyChecker.HAS_CHEST_TRACKER) {
            FillerMemoryUtils.saveMemory(this.currentScreenHandler);
        }
        OpenInventoryPacket.reSet();
    }
}
