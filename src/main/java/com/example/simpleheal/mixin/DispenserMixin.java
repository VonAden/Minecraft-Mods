package com.example.simpleheal.mixin;

import com.example.simpleheal.guard.Guard;
import net.minecraft.core.dispenser.DispenseItemBehavior;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(DispenserBlock.class)
public abstract class DispenserMixin {
    @Inject(method = "getDispenseMethod", at = @At("HEAD"), cancellable = true)
    private void guardDispenser(Level level, ItemStack stack, CallbackInfoReturnable<DispenseItemBehavior> cir) {
        if (Guard.blockedItem(stack)) cir.setReturnValue(DispenseItemBehavior.NOOP);
    }
}
