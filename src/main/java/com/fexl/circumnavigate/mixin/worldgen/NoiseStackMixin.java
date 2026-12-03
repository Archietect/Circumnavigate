/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.worldgen;

import com.fexl.circumnavigate.processing.worldgen.WrappedWorldgen;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.synth.NoiseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces the octave sum with a toroidal octave sum when wrapped world generation is enabled.
 * <p>
 * This is the 26.3 equivalent of upstream's {@code NormalNoise}/{@code PerlinNoise} mixins: it is the single
 * choke point through which every density, biome, surface-rule and feature noise is sampled.
 */
@Mixin(NoiseStack.class)
public class NoiseStackMixin {
	@Inject(method = "get(DDD)F", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$get(double x, double y, double z, CallbackInfoReturnable<Float> cir) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		cir.setReturnValue(WrappedWorldgen.sampleStack((NoiseStack) (Object) this, x, y, z));
	}

	@Inject(method = "get(DD)F", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$get2d(double x, double z, CallbackInfoReturnable<Float> cir) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		cir.setReturnValue(WrappedWorldgen.sampleStack2d((NoiseStack) (Object) this, x, z));
	}

	@Inject(method = "addToVolume", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$addToVolume(DensityBuffer buffer, DensityVolume volume, double xzScale, double yScale, float amplitude, CallbackInfo ci) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		WrappedWorldgen.addToVolume((NoiseStack) (Object) this, buffer, volume, xzScale, yScale, amplitude);
		ci.cancel();
	}
}
