/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.debug;

import com.fexl.circumnavigate.Circumnavigate;
import net.minecraft.SharedConstants;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Debug tooling parity with the upstream mod.
 * <p>
 * Upstream flipped {@code IS_RUNNING_IN_IDE} on in dev mode so vanilla would transmit its hidden debug data
 * (pathfinding, neighbour updates, structure pieces). 26.3 replaced those hidden-only debug packets with debug
 * subscriptions, and {@code ServerDebugSubscribers#hasRequiredPermissions} still grants the singleplayer host
 * access to every subscription when {@code IS_RUNNING_IN_IDE} is set - so the same switch keeps the same feature
 * working, without the packeted workarounds the 1.21 build needed.
 */
@Mixin(SharedConstants.class)
public class SharedConstantsMixin {
	@Shadow public static boolean IS_RUNNING_IN_IDE;

	@Inject(method = "<clinit>", at = @At("TAIL"))
	private static void circumnavigate$clinit(CallbackInfo ci) {
		if (!Circumnavigate.DEV_MODE) {
			return;
		}

		IS_RUNNING_IN_IDE = true;
	}
}
