/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.worldgen;

import com.fexl.circumnavigate.processing.worldgen.WrappedWorldgen;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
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
 * Shifted noise with a Y shift.
 * <p>
 * Upstream's {@code DensityFunctions$ShiftedNoiseMixin} kept the vertical shift but discarded the two horizontal
 * ones and the horizontal scale factor: a horizontal offset moves the torus angle away from the true block
 * coordinate, which would open a seam. This port does the same.
 */
@Mixin(NoiseFunction.ShiftedXyzSampler.class)
public class NoiseFunctionShiftedXyzSamplerMixin {
	@Shadow @Final private DensitySampler shiftY;
	@Shadow @Final private Noise noise;
	@Shadow @Final private double yScale;

	@Inject(method = "sampleValue", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$sampleValue(SamplerContext context, int blockX, int blockY, int blockZ, CallbackInfoReturnable<Float> cir) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		cir.setReturnValue(this.circumnavigate$sample(context, blockX, blockY, blockZ));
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
					outputBuffer.set(index, this.circumnavigate$sample(context, volume.blockX(ix), volume.blockY(iy), volume.blockZ(iz)));
					index++;
				}
			}
		}
	}

	@Unique
	private float circumnavigate$sample(SamplerContext context, int blockX, int blockY, int blockZ) {
		double y = blockY * this.yScale + this.shiftY.sampleValue(context, blockX, blockY, blockZ);
		return this.noise.get(blockX, y, blockZ);
	}
}
