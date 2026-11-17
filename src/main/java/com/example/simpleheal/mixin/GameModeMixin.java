package com.example.simpleheal.mixin;

import com.example.simpleheal.guard.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.phys.BlockHitResult;
@Mixin(ServerPlayerGameMode.class)
public abstract class GameModeMixin {
    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    private void guardBreak(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (GuardSettings.enabled(Protection.BUILDING)) cir.setReturnValue(false);
    }
    @Inject(method = "useItem", at = @At("HEAD"), cancellable = true)
    private void guardUse(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, CallbackInfoReturnable<InteractionResult> cir) {
        if (Guard.blockedItem(stack)) cir.setReturnValue(InteractionResult.FAIL);
    }
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void guardUseOn(ServerPlayer player, Level level, ItemStack stack, InteractionHand hand, BlockHitResult hit, CallbackInfoReturnable<InteractionResult> cir) {
        if (Guard.blockedItem(stack) || (GuardSettings.enabled(Protection.SHULKERS)
            && level.getBlockState(hit.getBlockPos()).getBlock() instanceof ShulkerBoxBlock)) cir.setReturnValue(InteractionResult.FAIL);
    }
}
