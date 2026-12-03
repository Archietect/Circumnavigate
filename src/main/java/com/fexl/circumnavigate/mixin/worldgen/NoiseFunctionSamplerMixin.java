/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.worldgen;

import com.fexl.circumnavigate.processing.worldgen.WrappedWorldgen;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.densityfunction.generator.NoiseFunction;
import net.minecraft.world.level.levelgen.synth.Noise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * {@code NoiseFunction.Sampler} bakes the density function's {@code xz_scale} into the coordinates it hands to the
 * noise. That would stretch the torus period, so when wrapping is active the horizontal scale is dropped and only
 * the vertical scale is kept. This is the 26.3 counterpart of upstream's {@code DensityFunctions$NoiseMixin} and
 * {@code BlendedNoiseMixin}.
 */
@Mixin(NoiseFunction.Sampler.class)
public class NoiseFunctionSamplerMixin {
	@Shadow @Final private Noise noise;
	@Shadow @Final private double yScale;

	@Inject(method = "sampleValue", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$sampleValue(SamplerContext context, int blockX, int blockY, int blockZ, CallbackInfoReturnable<Float> cir) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		cir.setReturnValue(this.noise.get(blockX, blockY * this.yScale, blockZ));
	}

	@Inject(method = "sampleVolume", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume, CallbackInfo ci) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		outputBuffer.fill(0.0F);
		this.noise.addToVolume(outputBuffer, volume, 1.0, this.yScale, 1.0F);
		ci.cancel();
	}
}
