/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.entity.entities.vehicle;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.minecart.MinecartBehavior;
import net.minecraft.world.entity.vehicle.minecart.NewMinecartBehavior;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * See {@link OldMinecartBehaviorMixin}; the experimental minecart behavior resolves its rail
 * position the same way.
 */
@Mixin(NewMinecartBehavior.class)
public abstract class NewMinecartBehaviorMixin {
	@ModifyVariable(method = "moveAlongTrack", at = @At("STORE"), ordinal = 0)
	public BlockPos wrapTrackPos(BlockPos pos) {
		MinecartBehavior thiz = (MinecartBehavior) (Object) this;
		return thiz.level().getTransformer().SSO().Block.unwrap(BlockPos.containing(thiz.position()), pos);
	}
}
