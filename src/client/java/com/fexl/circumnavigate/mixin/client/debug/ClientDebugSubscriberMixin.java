/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.client.debug;

import com.fexl.circumnavigate.Circumnavigate;
import net.minecraft.client.multiplayer.ClientDebugSubscriber;
import net.minecraft.util.debug.DebugSubscription;
import net.minecraft.util.debug.DebugSubscriptions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

/**
 * 26.3 replaced the hidden 1.21.1 debug packets with opt-in subscriptions.
 * <p>
 * Upstream sent pathfinding, neighbour-update and structure packets unconditionally in dev mode. Requesting the
 * matching subscriptions here gives the F6 renderers the same data without changing vanilla's release behaviour
 * (production clients subscribe to nothing extra).
 */
@Mixin(ClientDebugSubscriber.class)
public class ClientDebugSubscriberMixin {
	@Inject(method = "requestedSubscriptions", at = @At("RETURN"))
	private void circumnavigate$requestedSubscriptions(CallbackInfoReturnable<Set<DebugSubscription<?>>> cir) {
		if (!Circumnavigate.DEV_MODE) {
			return;
		}

		Set<DebugSubscription<?>> subscriptions = cir.getReturnValue();
		subscriptions.add(DebugSubscriptions.ENTITY_PATHS);
		subscriptions.add(DebugSubscriptions.NEIGHBOR_UPDATES);
		subscriptions.add(DebugSubscriptions.STRUCTURES);
	}
}
