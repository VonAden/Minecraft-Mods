package com.example.simpleheal.mixin;

import com.example.simpleheal.guard.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.ShulkerBoxBlock;
@Mixin(BlockItem.class)
public abstract class BlockItemMixin {
    @Shadow public abstract net.minecraft.world.level.block.Block getBlock();
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void guardPlace(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (!context.getLevel().isClientSide() && ((GuardSettings.enabled(Protection.BUILDING) && context.getPlayer() != null)
            || (GuardSettings.enabled(Protection.SHULKERS) && getBlock() instanceof ShulkerBoxBlock)
            || Guard.blockedItem(context.getItemInHand()))) cir.setReturnValue(InteractionResult.FAIL);
    }
}
