/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.debug;

import com.fexl.circumnavigate.Circumnavigate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.debug.ServerDebugSubscribers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Upstream's dev build broadcast pathfinding, neighbour-update and structure debug packets to every player. 26.3
 * instead checks {@code hasRequiredPermissions}, which only accepts the singleplayer owner (or an operator). Allow
 * every player while {@link Circumnavigate#DEV_MODE} is active so a development dedicated server behaves like the
 * upstream 1.21.1 build.
 */
@Mixin(ServerDebugSubscribers.class)
public class ServerDebugSubscribersMixin {
	@Inject(method = "hasRequiredPermissions", at = @At("HEAD"), cancellable = true)
	private void circumnavigate$hasRequiredPermissions(ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
		if (Circumnavigate.DEV_MODE) {
			cir.setReturnValue(true);
		}
	}
}
