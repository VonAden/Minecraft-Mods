package com.example.simpleheal.mixin;

import com.example.simpleheal.guard.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.entity.item.PrimedTnt;
@Mixin(PrimedTnt.class)
public abstract class TntMixin {
    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void guardTnt(CallbackInfo ci) {
        PrimedTnt tnt = (PrimedTnt)(Object)this;
        if (!tnt.level().isClientSide() && GuardSettings.enabled(Protection.TNT)) {
            tnt.discard();
            ci.cancel();
        }
    }
}
