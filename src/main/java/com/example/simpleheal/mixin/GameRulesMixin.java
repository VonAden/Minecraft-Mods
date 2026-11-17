package com.example.simpleheal.mixin;

import com.example.simpleheal.guard.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.gamerules.GameRule;
@Mixin(GameRules.class)
public abstract class GameRulesMixin {
    @Inject(method = "get", at = @At("HEAD"), cancellable = true)
    private <T> void guardMobGriefing(GameRule<T> rule, CallbackInfoReturnable<T> cir) {
        // Override reads only: disabling protection restores the world's own value.
        if ((rule == GameRules.MOB_GRIEFING && GuardSettings.enabled(Protection.MOBS))
            || (rule == GameRules.TNT_EXPLODES && GuardSettings.enabled(Protection.TNT))) {
            @SuppressWarnings("unchecked") T disabled = (T) Boolean.FALSE;
            cir.setReturnValue(disabled);
        }
    }
}
