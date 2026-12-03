/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.client.storage;

/**
 * Extra debug renderer toggles, driven by the F6 key combinations added in
 * {@link com.fexl.circumnavigate.mixin.client.debug.KeyboardHandlerMixin}.
 * <p>
 * 26.3 moved debug rendering behind {@code DebugScreenEntries}; these flags let the wrapped-world tooling keep
 * upstream's dev-only renderer switches (neighbour updates, structure pieces, pathfinding, light levels and chunk
 * info) without hiding the vanilla debug screen options.
 */
public final class DebugVariables {
	public static boolean renderNeighborUpdates = false;
	public static boolean renderStructurePieces = false;
	public static boolean renderPathfinding = false;
	public static boolean renderLightDebug = false;
	public static boolean renderChunkInfo = false;

	private DebugVariables() {
	}
}
