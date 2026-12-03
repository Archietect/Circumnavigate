/* SPDX-License-Identifier: AGPL-3.0-only */

package com.fexl.circumnavigate.mixin.chunk;

import com.fexl.circumnavigate.accessors.TransformerAccessor;
import com.fexl.circumnavigate.core.DimensionTransformer;
import com.google.common.annotations.VisibleForTesting;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ChunkTrackingView.Positioned;
import net.minecraft.world.level.ChunkPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;

@Mixin(Positioned.class)
public abstract class ChunkTrackingView$PositionedMixin implements TransformerAccessor {

	@Unique private Positioned thiz = (Positioned) (Object) this;

	/**
	 * Wraps the distance check around the view's own transformer instead of relying on the shared
	 * {@code TransformerRequests.chunkMapTransformer} field. The static field is cached for
	 * {@code ChunkTrackingView.isWithinDistance}, which has no way to receive a transformer, but it is
	 * shared by the client and the integrated server in singleplayer, so either thread could overwrite
	 * it between calls. Two things depend on this being reliable:
	 * <ul>
	 *     <li>Chunks that are actually outside the world bounds must never be considered tracked, otherwise
	 *     the ticket system loads them and they get sent to clients where they collide with the wrapped
	 *     copy of the in-bounds chunks (visible holes at the seam).</li>
	 *     <li>In-bounds chunks on the far side of the wrap must be unwrapped against the view center to
	 *     count as close.</li>
	 * </ul>
	 */
	@Inject(method = "contains(IIZ)Z", at = @At("HEAD"), cancellable = true)
	private void containsWrappedChunk(int x, int z, boolean searchAllChunks, CallbackInfoReturnable<Boolean> cir) {
		DimensionTransformer transformer = this.getTransformer();
		if (transformer == null) return;

		DimensionTransformer serverTransformer = transformer.SSO();
		int centerX = thiz.center().x();
		int centerZ = thiz.center().z();

		//Out-of-bounds chunks are never part of a tracking view; the client only receives wrapped copies of
		//in-bounds chunks.
		if (serverTransformer.Chunk.X.isOver(x) || serverTransformer.Chunk.Z.isOver(z)) {
			cir.setReturnValue(false);
			return;
		}

		cir.setReturnValue(ChunkTrackingView.isWithinDistance(
			centerX,
			centerZ,
			thiz.viewDistance(),
			serverTransformer.Chunk.X.unwrap(centerX, x),
			serverTransformer.Chunk.Z.unwrap(centerZ, z),
			searchAllChunks
		));
	}

	/**
	 * Modified to ensure when the player is on a chunk boundary, and login, they will get the correct chunks from both sides of the world. This method is only used on login.
	 *
	 * @author Famro Fexl
	 * @reason Wrapped Worlds require including wrapped chunks in calculations.
	 */
	@Overwrite
	public void forEach(Consumer<ChunkPos> action) {
		for (int x = thiz.minX(); x <= thiz.maxX(); x++) {
			for (int z = thiz.minZ(); z <= thiz.maxZ(); z++) {

				int wrappedX = transformer.Chunk.X.wrap(x);
				int wrappedZ = transformer.Chunk.Z.wrap(z);

				if (((Positioned)(Object)this).contains(wrappedX, wrappedZ)) {
					action.accept(new ChunkPos(wrappedX, wrappedZ));
				}
			}
		}
	}

	/**
	 * Modified to ensure chunks aren't unnecessarily sent or dropped when the player is teleported across the world bounds.
	 *
	 * @author Famro Fexl
	 * @reason Intersections must be wrapped in a Wrapped World.
	 */
	@VisibleForTesting
	@Overwrite
	public boolean squareIntersects(Positioned other) {
		boolean xIntersects = (thiz.minX() <= other.maxX() && thiz.maxX() >= other.minX()) ||
			(thiz.minX() + transformer.xWidth <= other.maxX() && thiz.maxX() + transformer.xWidth >= other.minX()) ||
			(thiz.minX() <= other.maxX() + transformer.xWidth && thiz.maxX() >= other.minX() + transformer.xWidth);

		boolean zIntersects = (thiz.minZ() <= other.maxZ() && thiz.maxZ() >= other.minZ()) ||
			(thiz.minZ() + transformer.zWidth <= other.maxZ() && thiz.maxZ() + transformer.zWidth >= other.minZ()) ||
			(thiz.minZ() <= other.maxZ() + transformer.zWidth && thiz.maxZ() >= other.minZ() + transformer.zWidth);

		return xIntersects && zIntersects;
	}

	DimensionTransformer transformer;

	@Override
	public DimensionTransformer getTransformer() {
		return this.transformer;
	}

	@Override
	public void setTransformer(DimensionTransformer transformer) {
		this.transformer = transformer;
	}
}
