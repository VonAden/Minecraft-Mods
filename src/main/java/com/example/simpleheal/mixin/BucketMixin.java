package com.example.simpleheal.mixin;

import com.example.simpleheal.guard.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.item.BucketItem;
@Mixin(BucketItem.class)
public abstract class BucketMixin {
    @Inject(method = "emptyContents", at = @At("HEAD"), cancellable = true)
    private void guardBucket(CallbackInfoReturnable<Boolean> cir) {
        if (GuardSettings.enabled(Protection.LIQUIDS)) cir.setReturnValue(false);
    }
}
