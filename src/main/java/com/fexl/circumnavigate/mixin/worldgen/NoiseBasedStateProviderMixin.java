/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.worldgen;

import com.fexl.circumnavigate.processing.worldgen.WrappedWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.feature.stateproviders.NoiseBasedStateProvider;
import net.minecraft.world.level.levelgen.synth.Noise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Feature state providers scale the whole position (including X/Z). Wrapped sampling needs raw horizontal block
 * coordinates, so only the vertical axis keeps its scale.
 */
@Mixin(NoiseBasedStateProvider.class)
public class NoiseBasedStateProviderMixin {
	@Shadow @Final protected Noise noise;

	@Inject(method = "getNoiseValue", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$getNoiseValue(BlockPos pos, double scale, CallbackInfoReturnable<Float> cir) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		cir.setReturnValue(this.noise.get(pos.getX(), pos.getY() * scale, pos.getZ()));
	}
}
