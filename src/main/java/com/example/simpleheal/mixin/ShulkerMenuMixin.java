package com.example.simpleheal.mixin;

import com.example.simpleheal.guard.GuardSettings;
import com.example.simpleheal.guard.Protection;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ShulkerBoxMenu.class)
public abstract class ShulkerMenuMixin {
    @Inject(method = "stillValid", at = @At("HEAD"), cancellable = true)
    private void guardOpenBox(CallbackInfoReturnable<Boolean> cir) {
        if (GuardSettings.enabled(Protection.SHULKERS)) cir.setReturnValue(false);
    }
}
