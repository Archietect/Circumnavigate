/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.chunk;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Exposes {@code ChunkMap.updateChunkTracking}. Vanilla only calls it from {@code ChunkMap.move}
 * when the player's section position changed, which is not enough after a runtime wrapping change
 * (the player can stay in the same section while the client's chunk coordinates change).
 */
@Mixin(ChunkMap.class)
public interface ChunkMapInvoker {
	@Invoker("updateChunkTracking")
	void circumnavigate$updateChunkTracking(ServerPlayer player);
}
