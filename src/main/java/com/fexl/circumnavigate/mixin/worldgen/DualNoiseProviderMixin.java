/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.worldgen;

import com.fexl.circumnavigate.processing.worldgen.WrappedWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.feature.stateproviders.DualNoiseProvider;
import net.minecraft.world.level.levelgen.synth.Noise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * @see NoiseBasedStateProviderMixin
 */
@Mixin(DualNoiseProvider.class)
public class DualNoiseProviderMixin {
	@Shadow @Final private Noise slowNoise;
	@Shadow @Final private float slowScale;

	@Inject(method = "getSlowNoiseValue", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$getSlowNoiseValue(BlockPos pos, CallbackInfoReturnable<Float> cir) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		cir.setReturnValue(this.slowNoise.get(pos.getX(), pos.getY() * this.slowScale, pos.getZ()));
	}
}
