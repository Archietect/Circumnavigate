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
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Shifted noise with only horizontal shifts.
 * <p>
 * Mirrors {@link NoiseFunctionShiftedXyzSamplerMixin}: the horizontal scale and shifts are discarded so the torus
 * angle stays tied to the true block coordinate, while the vertical scale is kept.
 */
@Mixin(NoiseFunction.ShiftedXzSampler.class)
public class NoiseFunctionShiftedXzSamplerMixin {
	@Shadow @Final private Noise noise;
	@Shadow @Final private double yScale;

	@Inject(method = "sampleValue", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$sampleValue(SamplerContext context, int blockX, int blockY, int blockZ, CallbackInfoReturnable<Float> cir) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		cir.setReturnValue(this.circumnavigate$sample(blockX, blockY, blockZ));
	}

	@Inject(method = "sampleVolume", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume, CallbackInfo ci) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		ci.cancel();

		int index = 0;
		for (int iz = 0; iz < volume.sizeZ(); iz++) {
			for (int ix = 0; ix < volume.sizeX(); ix++) {
				for (int iy = 0; iy < volume.sizeY(); iy++) {
					outputBuffer.set(index, this.circumnavigate$sample(volume.blockX(ix), volume.blockY(iy), volume.blockZ(iz)));
					index++;
				}
			}
		}
	}

	@Unique
	private float circumnavigate$sample(int blockX, int blockY, int blockZ) {
		return this.noise.get(blockX, blockY * this.yScale, blockZ);
	}
}
