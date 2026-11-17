package com.example.simpleheal.mixin;

import com.example.simpleheal.guard.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
@Mixin(FireworkRocketEntity.class)
public abstract class RocketMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void guardRocket(CallbackInfo ci) {
        FireworkRocketEntity rocket = (FireworkRocketEntity)(Object)this;
        if (!rocket.level().isClientSide() && GuardSettings.enabled(Protection.ROCKETS)) {
            rocket.discard();
            ci.cancel();
        }
    }
    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void guardRocketExplosion(CallbackInfo ci) {
        if (GuardSettings.enabled(Protection.EXPLOSIONS) || GuardSettings.enabled(Protection.ROCKETS)) {
            ((FireworkRocketEntity)(Object)this).discard();
            ci.cancel();
        }
    }
}
