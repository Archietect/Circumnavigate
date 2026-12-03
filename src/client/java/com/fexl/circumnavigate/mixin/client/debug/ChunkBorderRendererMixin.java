/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.client.debug;

import com.fexl.circumnavigate.core.DimensionTransformer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.debug.ChunkBorderRenderer;
import net.minecraft.core.SectionPos;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.util.ARGB;
import net.minecraft.util.debug.DebugValueAccess;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Changes the debug chunk borders so that they appear purple at the dimension borders.
 * <p>
 * Upstream replaced {@code ChunkBorderRenderer#render} outright and re-emitted the same line soup with purple at
 * the wrap seam. 26.3 renders debug shapes through gizmos, so the same geometry is emitted with
 * {@link Gizmos#line} instead of a {@code VertexConsumer}. The only thing that cannot be reproduced is the
 * per-vertex alpha fade at the end of each segment, since a gizmo line carries a single colour.
 */
@Mixin(ChunkBorderRenderer.class)
public class ChunkBorderRendererMixin {
	@Shadow @Final private Minecraft minecraft;

	@Unique private static final float THICK_WIDTH = 4.0F;
	@Unique private static final float THIN_WIDTH = 1.0F;
	@Unique private static final float MAJOR_WIDTH = 2.0F;

	@Unique private static final int CELL_BORDER = ARGB.color(255, 0, 155, 155);
	@Unique private static final int YELLOW = ARGB.color(255, 255, 255, 0);
	@Unique private static final int MINOR_RED = ARGB.colorFromFloat(0.5F, 1.0F, 0.0F, 0.0F);
	@Unique private static final int MAJOR_BLUE = ARGB.colorFromFloat(1.0F, 0.25F, 0.25F, 1.0F);
	@Unique private static final int DARK_PURPLE = ARGB.color(255, 75, 0, 130);
	@Unique private static final int PURPLE = ARGB.color(255, 255, 0, 255);

	// TODO: computationally expensive?
	// TODO: doesn't work in dimensions where the min and max bounds aren't opposites (i.g. -32 -> 32)
	@Unique
	private boolean circumnavigate$onBounds(int chunkPos, int iter, int bounds, int width) {
		return (chunkPos + iter / 16) % width == bounds;
	}

	// TODO: doesn't work in dimensions where the min and max bounds aren't opposites (i.g. -32 -> 32)
	@Inject(method = "emitGizmos", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$emitGizmos(double camX, double camY, double camZ, DebugValueAccess debugValues, Frustum frustum, float partialTicks, CallbackInfo ci) {
		DimensionTransformer transformer = this.minecraft.level.getTransformer();
		if (!transformer.isWrapped()) {
			return;
		}
		ci.cancel();

		int xChunkBoundMin = transformer.wrappingSettings.xChunkBoundMin();
		int zChunkBoundMin = transformer.wrappingSettings.zChunkBoundMin();
		int xChunkBoundMax = transformer.wrappingSettings.xChunkBoundMax();
		int zChunkBoundMax = transformer.wrappingSettings.zChunkBoundMax();
		int xWidth = transformer.xWidth;
		int zWidth = transformer.zWidth;

		Entity entity = this.minecraft.getCameraEntity();
		float ymin = (float) this.minecraft.level.getMinY();
		float ymax = (float) (this.minecraft.level.getMaxY() + 1);
		SectionPos cameraPos = SectionPos.of(entity.blockPosition());
		double xstart = cameraPos.minBlockX();
		double zstart = cameraPos.minBlockZ();
		int chunkX = cameraPos.x();
		int chunkZ = cameraPos.z();

		// Red lines showing distant chunk borders
		for (int x = -16; x <= 32; x += 16) {
			for (int z = -16; z <= 32; z += 16) {
				boolean onBound = circumnavigate$onBounds(chunkX, x, xChunkBoundMin, xWidth)
					|| circumnavigate$onBounds(chunkX, x, xChunkBoundMax, xWidth)
					|| circumnavigate$onBounds(chunkZ, z, zChunkBoundMin, zWidth)
					|| circumnavigate$onBounds(chunkZ, z, zChunkBoundMax, zWidth);

				Gizmos.line(
					new Vec3(xstart + (double) x, (double) ymin, zstart + (double) z),
					new Vec3(xstart + (double) x, (double) ymax, zstart + (double) z),
					onBound ? DARK_PURPLE : MINOR_RED,
					THICK_WIDTH
				);
			}
		}

		// Yellow/green vertical for north and south
		for (int x = 2; x < 16; x += 2) {
			int color = x % 4 == 0 ? CELL_BORDER : YELLOW;
			Gizmos.line(new Vec3(xstart + (double) x, (double) ymin, zstart), new Vec3(xstart + (double) x, (double) ymax, zstart), color, THIN_WIDTH);
			Gizmos.line(new Vec3(xstart + (double) x, (double) ymin, zstart + 16.0), new Vec3(xstart + (double) x, (double) ymax, zstart + 16.0), color, THIN_WIDTH);
		}

		// Yellow/green vertical for east and west
		for (int z = 2; z < 16; z += 2) {
			int color = z % 4 == 0 ? CELL_BORDER : YELLOW;
			Gizmos.line(new Vec3(xstart, (double) ymin, zstart + (double) z), new Vec3(xstart, (double) ymax, zstart + (double) z), color, THIN_WIDTH);
			Gizmos.line(new Vec3(xstart + 16.0, (double) ymin, zstart + (double) z), new Vec3(xstart + 16.0, (double) ymax, zstart + (double) z), color, THIN_WIDTH);
		}

		// Yellow/green horizontal for all directions
		for (int y = this.minecraft.level.getMinY(); y <= this.minecraft.level.getMaxY() + 1; y += 2) {
			int color = y % 8 == 0 ? CELL_BORDER : YELLOW;
			Gizmos.line(new Vec3(xstart, (double) y, zstart), new Vec3(xstart, (double) y, zstart + 16.0), color, THIN_WIDTH);
			Gizmos.line(new Vec3(xstart, (double) y, zstart + 16.0), new Vec3(xstart + 16.0, (double) y, zstart + 16.0), color, THIN_WIDTH);
			Gizmos.line(new Vec3(xstart + 16.0, (double) y, zstart + 16.0), new Vec3(xstart + 16.0, (double) y, zstart), color, THIN_WIDTH);
			Gizmos.line(new Vec3(xstart + 16.0, (double) y, zstart), new Vec3(xstart, (double) y, zstart), color, THIN_WIDTH);
		}

		// Blue vertical for immediate chunk corners
		for (int x = 0; x <= 16; x += 16) {
			for (int z = 0; z <= 16; z += 16) {
				boolean onBound = circumnavigate$onBounds(chunkX, x, xChunkBoundMin, xWidth)
					|| circumnavigate$onBounds(chunkX, x, xChunkBoundMax, xWidth)
					|| circumnavigate$onBounds(chunkZ, z, zChunkBoundMin, zWidth)
					|| circumnavigate$onBounds(chunkZ, z, zChunkBoundMax, zWidth);

				Gizmos.line(
					new Vec3(xstart + (double) x, (double) ymin, zstart + (double) z),
					new Vec3(xstart + (double) x, (double) ymax, zstart + (double) z),
					onBound ? PURPLE : MAJOR_BLUE,
					THICK_WIDTH
				);
			}
		}

		// Blue horizontal for chunk segment borders
		for (int y = this.minecraft.level.getMinY(); y <= this.minecraft.level.getMaxY(); y += 16) {
			boolean north = circumnavigate$onBounds(chunkX, 0, xChunkBoundMin, xWidth) || circumnavigate$onBounds(chunkX, 0, xChunkBoundMax, xWidth);
			boolean south = circumnavigate$onBounds(chunkZ + 1, 0, zChunkBoundMin, zWidth) || circumnavigate$onBounds(chunkZ + 1, 0, zChunkBoundMax, zWidth);
			boolean east = circumnavigate$onBounds(chunkX + 1, 0, xChunkBoundMin, xWidth) || circumnavigate$onBounds(chunkX + 1, 0, xChunkBoundMax, xWidth);
			boolean west = circumnavigate$onBounds(chunkZ, 0, zChunkBoundMin, zWidth) || circumnavigate$onBounds(chunkZ, 0, zChunkBoundMax, zWidth);

			// Northwest to southwest
			Gizmos.line(new Vec3(xstart, (double) y, zstart), new Vec3(xstart, (double) y, zstart + 16.0), north ? PURPLE : MAJOR_BLUE, MAJOR_WIDTH);
			// Southwest to southeast
			Gizmos.line(new Vec3(xstart, (double) y, zstart + 16.0), new Vec3(xstart + 16.0, (double) y, zstart + 16.0), south ? PURPLE : MAJOR_BLUE, MAJOR_WIDTH);
			// Southeast to northeast
			Gizmos.line(new Vec3(xstart + 16.0, (double) y, zstart + 16.0), new Vec3(xstart + 16.0, (double) y, zstart), east ? PURPLE : MAJOR_BLUE, MAJOR_WIDTH);
			// Northeast to northwest
			Gizmos.line(new Vec3(xstart + 16.0, (double) y, zstart), new Vec3(xstart, (double) y, zstart), west ? PURPLE : MAJOR_BLUE, MAJOR_WIDTH);
		}
	}
}
