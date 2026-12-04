/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.propagators.chunkTracker.providers;

import com.fexl.circumnavigate.accessors.TransformerAccessor;
import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.mixin.chunk.SectionTrackerMixin;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.chunk.storage.SectionStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(targets = "net.minecraft.world.entity.ai.village.poi.PoiManager$DistanceTracker")
public class PoiManager$DistanceTracker extends SectionTrackerMixin {
	@Unique
	private ServerLevel circumnavigate$level;

	@Inject(method = "<init>", at = @At("TAIL"))
	public void init(PoiManager poiManager, CallbackInfo ci) {
		//This is only initialized in ChunkMap with a ServerLevel, which is why we can assume it is a ServerLevel
		this.circumnavigate$level = (ServerLevel)((SectionStorage<?, ?>) poiManager).levelHeightAccessor;
		((TransformerAccessor) this).setTransformer(this.circumnavigate$level.getTransformer());
	}

	/**
	 * Reads the transformer from the level instead of keeping a copy, so changing the wrapping
	 * settings at runtime (for example with the {@code /circumnavigate} command) is picked up
	 * without having to reach into {@link PoiManager}'s private tracker field.
	 */
	@Override
	public DimensionTransformer getTransformer() {
		return this.circumnavigate$level != null
			? this.circumnavigate$level.getTransformer()
			: DimensionTransformer.DISABLED;
	}
}
