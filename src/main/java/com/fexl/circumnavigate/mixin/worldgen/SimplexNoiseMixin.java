/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.worldgen;

import com.fexl.circumnavigate.processing.worldgen.WrappedWorldgen;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Simplex noise is still used directly (rather than wrapped in a {@code NoiseStack}) by end island generation and
 * by the static biome temperature noises. Wrap those consumers too, mirroring upstream's {@code SimplexNoiseMixin}.
 */
@Mixin(SimplexNoise.class)
public class SimplexNoiseMixin {
	@Inject(method = "get(DD)F", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$get2d(double x, double y, CallbackInfoReturnable<Float> cir) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		long seed = WrappedWorldgen.seed((Noise) (Object) this);
		cir.setReturnValue(WrappedWorldgen.sample2d(seed, x, y));
	}

	@Inject(method = "get(DDD)F", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$get3d(double x, double y, double z, CallbackInfoReturnable<Float> cir) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		long seed = WrappedWorldgen.seed((Noise) (Object) this);
		cir.setReturnValue(WrappedWorldgen.sample3d(seed, (Noise) (Object) this, x, y, z));
	}
}
