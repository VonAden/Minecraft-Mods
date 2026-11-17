package com.example.simpleheal.mixin;

import com.example.simpleheal.guard.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.vehicle.minecart.MinecartTNT;
@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
    @Shadow @Final private Entity source;
    @Inject(method = "explode", at = @At("HEAD"), cancellable = true)
    private void guardExplosion(CallbackInfoReturnable<Integer> cir) {
        if (GuardSettings.enabled(Protection.EXPLOSIONS)
            || (GuardSettings.enabled(Protection.TNT) && (source instanceof PrimedTnt || source instanceof MinecartTNT))) cir.setReturnValue(0);
    }
}
