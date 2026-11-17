package com.example.simpleheal.mixin;

import com.example.simpleheal.guard.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void guardExplosion(CallbackInfo ci) {
        if (GuardSettings.enabled(Protection.EXPLOSIONS)) ci.cancel();
    }
    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void guardSpawn(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if ((GuardSettings.enabled(Protection.TNT) && (entity instanceof PrimedTnt || entity instanceof MinecartTNT))
            || (GuardSettings.enabled(Protection.ROCKETS) && entity instanceof FireworkRocketEntity)) {
            entity.discard();
            cir.setReturnValue(false);
        }
    }
}
