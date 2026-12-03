/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.client.debug;

import com.fexl.circumnavigate.Circumnavigate;
import com.fexl.circumnavigate.client.storage.DebugVariables;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.debug.ChunkDebugRenderer;
import net.minecraft.client.renderer.debug.DebugRenderer;
import net.minecraft.client.renderer.debug.LightDebugRenderer;
import net.minecraft.client.renderer.debug.NeighborsUpdateRenderer;
import net.minecraft.client.renderer.debug.PathfindingRenderer;
import net.minecraft.client.renderer.debug.StructureRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Port of upstream's {@code DebugRendererMixin}.
 * <p>
 * Upstream called the extra renderers from {@code DebugRenderer.render}. 26.3 replaced that method with a renderer
 * list rebuilt by {@link DebugRenderer#refreshRendererList()}, so the same toggles are applied by appending the
 * matching renderers after the vanilla list has been rebuilt.
 */
@Mixin(DebugRenderer.class)
public class DebugRendererMixin {
	@Shadow @Final private List<DebugRenderer.SimpleDebugRenderer> renderers;

	@Inject(method = "refreshRendererList", at = @At("TAIL"))
	private void circumnavigate$refreshRendererList(CallbackInfo ci) {
		if (!Circumnavigate.DEV_MODE) {
			return;
		}

		Minecraft minecraft = Minecraft.getInstance();
		if (DebugVariables.renderNeighborUpdates) {
			this.renderers.add(new NeighborsUpdateRenderer());
		}
		if (DebugVariables.renderStructurePieces) {
			this.renderers.add(new StructureRenderer());
		}
		if (DebugVariables.renderPathfinding) {
			this.renderers.add(new PathfindingRenderer());
		}
		if (DebugVariables.renderLightDebug && minecraft != null) {
			this.renderers.add(new LightDebugRenderer(minecraft, true, true));
		}
		if (DebugVariables.renderChunkInfo && minecraft != null) {
			this.renderers.add(new ChunkDebugRenderer(minecraft));
		}
	}
}
