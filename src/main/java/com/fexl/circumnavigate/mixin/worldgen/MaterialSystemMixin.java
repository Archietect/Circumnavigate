/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.worldgen;

import com.fexl.circumnavigate.processing.worldgen.WrappedWorldgen;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.BlockColumn;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.material.MaterialSystem;
import net.minecraft.world.level.levelgen.synth.Noise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.3 counterpart of upstream's {@code SurfaceSystemMixin}.
 * <p>
 * The badlands and frozen-ocean surface extensions scale the noise coordinates by a per-feature factor
 * ({@code x * 0.2}, {@code x * 0.75}, {@code x * 1.28}, ...). A scale factor multiplies the apparent torus
 * period, which would put a seam through every iceberg and eroded badlands. Upstream reimplements both methods
 * with the horizontal scale moved out of the noise lookup, so the torus angle stays tied to the true block
 * coordinate; this port does the same.
 */
@Mixin(MaterialSystem.class)
public class MaterialSystemMixin {
	@Shadow @Final private static BlockState PACKED_ICE;
	@Shadow @Final private static BlockState SNOW_BLOCK;
	@Shadow @Final private BlockState defaultBlock;
	@Shadow @Final private int seaLevel;
	@Shadow @Final private Noise badlandsPillarNoise;
	@Shadow @Final private Noise badlandsPillarRoofNoise;
	@Shadow @Final private Noise badlandsSurfaceNoise;
	@Shadow @Final private Noise icebergPillarNoise;
	@Shadow @Final private Noise icebergPillarRoofNoise;
	@Shadow @Final private Noise icebergSurfaceNoise;
	@Shadow @Final private PositionalRandomFactory noiseRandom;

	@Inject(method = "erodedBadlandsExtension", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$erodedBadlandsExtension(BlockColumn column, int blockX, int blockZ, int height, LevelHeightAccessor level, CallbackInfo ci) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		ci.cancel();

		double pillar = Math.min(
			Math.abs(this.badlandsSurfaceNoise.get(blockX, 0.0, blockZ) * 8.25),
			this.badlandsPillarNoise.get(blockX * 0.2, 0.0, blockZ * 0.2) * 15.0
		);
		if (!(pillar <= 0.0)) {
			double pillarFloor = Math.abs(this.badlandsPillarRoofNoise.get(blockX, 0.0, blockZ) * 1.5);
			double extensionTop = 64.0 + Math.min(pillar * pillar * 2.5, Math.ceil(pillarFloor * 50.0) + 24.0);
			int startY = Mth.floor(extensionTop);
			if (height <= startY) {
				for (int y = startY; y >= level.getMinY(); y--) {
					BlockState oldState = column.getBlock(y);
					if (oldState.is(this.defaultBlock.getBlock())) {
						break;
					}
					if (oldState.is(Blocks.WATER)) {
						return;
					}
				}

				for (int y = startY; y >= level.getMinY() && column.getBlock(y).isAir(); y--) {
					column.setBlock(y, this.defaultBlock);
				}
			}
		}
	}

	@Inject(method = "frozenOceanExtension", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$frozenOceanExtension(int minSurfaceLevel, Biome surfaceBiome, BlockColumn column, BlockPos.MutableBlockPos blockPos, int blockX, int blockZ, int height, CallbackInfo ci) {
		if (!WrappedWorldgen.isEnabled()) {
			return;
		}
		ci.cancel();

		double iceberg = Math.min(
			Math.abs(this.icebergSurfaceNoise.get(blockX, 0.0, blockZ) * 8.25),
			this.icebergPillarNoise.get(blockX, 0.0, blockZ) * 15.0
		);
		if (!(iceberg <= 1.8)) {
			double icebergRoof = Math.abs(this.icebergPillarRoofNoise.get(blockX, 0.0, blockZ) * 1.5);
			double top = Math.min(iceberg * iceberg * 1.2, Math.ceil(icebergRoof * 40.0) + 14.0);
			if (surfaceBiome.shouldMeltFrozenOceanIcebergSlightly(blockPos.set(blockX, this.seaLevel, blockZ), this.seaLevel)) {
				top -= 2.0;
			}

			if (!(top <= 2.0)) {
				double extensionBottom = (double) this.seaLevel - top - 7.0;
				top += (double) this.seaLevel;
				double extensionTop = top;
				RandomSource random = this.noiseRandom.at(blockX, 0, blockZ);
				int maxSnowDepth = 2 + random.nextInt(4);
				int minSnowHeight = this.seaLevel + 18 + random.nextInt(10);
				int snowDepth = 0;

				for (int y = Math.max(height, (int) top + 1); y >= minSurfaceLevel; y--) {
					if (column.getBlock(y).isAir() && y < (int) extensionTop && random.nextDouble() > 0.01
						|| column.getBlock(y).is(Blocks.WATER) && y > (int) extensionBottom && y < this.seaLevel && random.nextDouble() > 0.15) {
						if (snowDepth <= maxSnowDepth && y > minSnowHeight) {
							column.setBlock(y, SNOW_BLOCK);
							snowDepth++;
						} else {
							column.setBlock(y, PACKED_ICE);
						}
					}
				}
			}
		}
	}
}
