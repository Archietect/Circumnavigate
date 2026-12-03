/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.worldgen;

import com.fexl.circumnavigate.processing.worldgen.GradientNoiseSeed;
import net.minecraft.world.level.levelgen.synth.GradientNoise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Provides the toroidal sampler with a deterministic per-noise seed.
 * <p>
 * Upstream consumed an extra {@code RandomSource.nextLong()} per noise instance, which perturbs the vanilla
 * worldgen seed stream and makes the wrapper incompatible with unmodified generation. Hashing the permutation
 * table instead is equally unique in practice and leaves vanilla's random stream untouched.
 */
@Mixin(GradientNoise.class)
public abstract class GradientNoiseMixin implements GradientNoiseSeed {
	@Shadow @Final protected byte[] perms;
	@Shadow @Final protected double offsetX;
	@Shadow @Final protected double offsetY;
	@Shadow @Final protected double offsetZ;

	@Unique private long circumnavigate$seed;
	@Unique private boolean circumnavigate$seedComputed;

	@Override
	public long circumnavigate$seed() {
		if (!this.circumnavigate$seedComputed) {
			long hash = 0x9E3779B97F4A7C15L;
			hash = mix(hash, Double.doubleToLongBits(this.offsetX));
			hash = mix(hash, Double.doubleToLongBits(this.offsetY));
			hash = mix(hash, Double.doubleToLongBits(this.offsetZ));
			for (byte perm : this.perms) {
				hash = mix(hash, perm);
			}

			this.circumnavigate$seed = splitMix64(hash);
			this.circumnavigate$seedComputed = true;
		}
		return this.circumnavigate$seed;
	}

	@Override
	public double circumnavigate$offsetY() {
		return this.offsetY;
	}

	@Unique
	private static long mix(long hash, long value) {
		return (hash ^ value) * 0x100000001B3L;
	}

	@Unique
	private static long splitMix64(long value) {
		long z = value + 0x9E3779B97F4A7C15L;
		z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
		z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
		return z ^ (z >>> 31);
	}
}
