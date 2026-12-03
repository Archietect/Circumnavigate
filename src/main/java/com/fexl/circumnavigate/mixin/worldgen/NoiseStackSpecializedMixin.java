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
 * {@code NoiseStack.Builder#build} swaps in {@code Perlin}/{@code SmearedPerlin} subclasses that override
 * {@code get} and {@code addToVolume}, bypassing {@link NoiseStackMixin}. Keep their fast paths in sync.
 */
@Mixin(targets = {
	"net.minecraft.world.level.levelgen.synth.NoiseStack$Perlin",
	"net.minecraft.world.level.levelgen.synth.NoiseStack$SmearedPerlin"
})
public class NoiseStackSpecializedMixin {
	@Inject(method = "get(DDD)F", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$get(double x, double y, double z, CallbackInfoReturnable<Float> cir) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		cir.setReturnValue(WrappedWorldgen.sampleStack((NoiseStack) (Object) this, x, y, z));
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
