/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.entity.collisions;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.google.common.collect.Lists;
import net.minecraft.server.level.ServerEntityGetter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(ServerEntityGetter.class)
public interface ServerEntityGetterMixin {
	/**
	 * Support wrapped distances when searching for nearby players.
	 */
	@Inject(method = "getNearbyPlayers", at = @At("HEAD"), cancellable = true)
	default void includeWrappedPlayers(TargetingConditions predicate, LivingEntity target, AABB area, CallbackInfoReturnable<List<Player>> cir) {
		ServerLevel level = ((ServerEntityGetter) this).getLevel();
		List<Player> list = Lists.<Player>newArrayList();

		for (Player player : level.players()) {
			DimensionTransformer transformer = player.level().getTransformer();
			if (area.contains(transformer.Coord.X.unwrap(area.minX, player.getX()), player.getY(), transformer.Coord.Z.unwrap(area.minZ, player.getZ())) && predicate.test(level, target, player)) {
				list.add(player);
			}
		}

		cir.setReturnValue(list);
	}
}
