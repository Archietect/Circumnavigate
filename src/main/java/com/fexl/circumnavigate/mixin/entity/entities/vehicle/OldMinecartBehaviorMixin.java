/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.entity.entities.vehicle;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.minecart.MinecartBehavior;
import net.minecraft.world.entity.vehicle.minecart.OldMinecartBehavior;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 26.3 moved minecart rail movement out of {@code AbstractMinecart} into the behavior classes.
 * Unwrap the rail position the cart resolved so the rest of {@code moveAlongTrack} operates
 * relative to the cart's (possibly outside-the-domain) position.
 */
@Mixin(OldMinecartBehavior.class)
public abstract class OldMinecartBehaviorMixin {
	@ModifyVariable(method = "moveAlongTrack", at = @At("STORE"), ordinal = 0)
	public BlockPos wrapTrackPos(BlockPos pos) {
		MinecartBehavior thiz = (MinecartBehavior) (Object) this;
		return thiz.level().getTransformer().SSO().Block.unwrap(BlockPos.containing(thiz.position()), pos);
	}
}
