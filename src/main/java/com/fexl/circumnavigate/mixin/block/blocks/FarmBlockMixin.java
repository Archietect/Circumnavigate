/* SPDX-License-Identifier: AGPL-3.0-only */

package com.fexl.circumnavigate.mixin.block.blocks;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.injected.DimensionTransformerInjector;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Keeps vanilla farmland hydration checks continuous across the wrapped world seam. */
@Mixin(FarmBlock.class)
public abstract class FarmBlockMixin {
	@WrapOperation(
		method = "isNearWater",
		at = @At(
			value = "INVOKE",
			target = "Lnet/minecraft/world/level/LevelReader;getFluidState(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/material/FluidState;"
		),
		require = 1
	)
	private static FluidState wrapWaterProbe(LevelReader world, BlockPos pos, Operation<FluidState> original) {
		DimensionTransformer transformer = null;
		if (world instanceof Level level) {
			transformer = level.getTransformer();
		} else if (world instanceof DimensionTransformerInjector accessor) {
			transformer = accessor.getTransformer();
		}

		if (transformer == null) {
			return original.call(world, pos);
		}

		return original.call(world, transformer.SSO().Block.wrap(pos));
	}
}
