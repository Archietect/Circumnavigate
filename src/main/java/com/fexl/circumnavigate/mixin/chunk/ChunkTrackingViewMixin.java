/* SPDX-License-Identifier: AGPL-3.0-only */

package com.fexl.circumnavigate.mixin.chunk;

import com.fexl.circumnavigate.accessors.TransformerAccessor;
import com.fexl.circumnavigate.core.DimensionTransformer;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

import java.util.function.Consumer;

@Mixin(ChunkTrackingView.class)
public interface ChunkTrackingViewMixin {
	/**
	 * The wrapped distance check lives in {@link ChunkTrackingView$PositionedMixin#containsWrappedChunk(int, int, boolean, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable)}
	 * so that it can use the transformer stored on the view. {@code isWithinDistance} itself is intentionally left
	 * vanilla: it is also called from the client's section occlusion graph, where coordinates must not be wrapped or
	 * rejected.
	 */

	/**
	 * @author Famro Fexl
	 * @reason World wrapping includes wrapped chunks, and each chunk must be wrapped in order to be properly checked.
	 */
	@Overwrite
	static void difference(ChunkTrackingView oldChunkTrackingView, ChunkTrackingView newChunkTrackingView, Consumer<ChunkPos> chunkMarker, Consumer<ChunkPos> chunkDropper) {
		if (oldChunkTrackingView.equals(newChunkTrackingView)) return;

		if (oldChunkTrackingView instanceof ChunkTrackingView.Positioned positioned
			&& newChunkTrackingView instanceof ChunkTrackingView.Positioned positioned2)
			if (((PositionedAccessorMixin) (Object) positioned).squareIntersectsAM(positioned2)) {

				DimensionTransformer transformer = ((TransformerAccessor) (Object) positioned).getTransformer();

				//This prevents mass calculation of unneeded chunks and keeps chunk bandwidth predictable when crossing borders
				int minX = Math.min(positioned.minX(), transformer.Chunk.X.unwrap(positioned.minX(), positioned2.minX()));
				int minZ = Math.min(positioned.minZ(), transformer.Chunk.Z.unwrap(positioned.minZ(), positioned2.minZ()));
				int maxX = Math.max(positioned.maxX(), transformer.Chunk.X.unwrap(positioned.maxX(), positioned2.maxX()));
				int maxZ = Math.max(positioned.maxZ(), transformer.Chunk.Z.unwrap(positioned.maxZ(), positioned2.maxZ()));

				for (int x = minX; x <= maxX; x++) {
					for (int z = minZ; z <= maxZ; z++) {

						int wrappedX = transformer.Chunk.X.wrap(x);
						int wrappedZ = transformer.Chunk.Z.wrap(z);

						boolean inOld = positioned.contains(wrappedX, wrappedZ);
						boolean inNew = positioned2.contains(wrappedX, wrappedZ);
						if (inOld != inNew) {
							if (inNew) {
								//Chunk exists in new
								chunkMarker.accept(new ChunkPos(wrappedX, wrappedZ));
							} else {
								//Chunk exists in old
								chunkDropper.accept(new ChunkPos(wrappedX, wrappedZ));
							}
						}
					}
				}

				return;
			}

		oldChunkTrackingView.forEach(chunkDropper);
		newChunkTrackingView.forEach(chunkMarker);
	}
}
