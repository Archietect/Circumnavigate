/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.worldgen;

import net.minecraft.world.level.levelgen.synth.SmearedPerlinNoise;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(SmearedPerlinNoise.class)
public interface SmearedPerlinNoiseAccessor {
	@Accessor("fudgeYScale")
	double circumnavigate$fudgeYScale();
}
