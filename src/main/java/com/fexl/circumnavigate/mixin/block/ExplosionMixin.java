/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.block;

import com.fexl.circumnavigate.core.DimensionTransformer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Explosions are resolved server-side in 26.3 ({@code Explosion} is an interface implemented by
 * {@link ServerExplosion}), so the wrapping hooks live here.
 */
@Mixin(ServerExplosion.class)
public class ExplosionMixin {
	@Final @Shadow private ServerLevel level;
	@Final @Shadow private Vec3 center;

	@Redirect(method = "calculateExplodedPositions", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;containing(DDD)Lnet/minecraft/core/BlockPos;"))
	public BlockPos wrapBlockPos(double x, double y, double z) {
		return level.getTransformer().SSO().Block.wrap(BlockPos.containing(x, y, z));
	}

	@Redirect(method = "hurtEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;distanceToSqr(Lnet/minecraft/world/phys/Vec3;)D"))
	public double unwrapEntityDistance(Entity entity, Vec3 center) {
		DimensionTransformer transformer = level.getTransformer().SSO();
		double x = transformer.Coord.X.unwrap(entity.getX(), center.x);
		double z = transformer.Coord.Z.unwrap(entity.getZ(), center.z);
		return entity.position().distanceToSqr(x, entity.getY(), z);
	}

	@Redirect(method = "hurtEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getEyePosition()Lnet/minecraft/world/phys/Vec3;"))
	public Vec3 unwrapEyePosition(Entity entity) {
		DimensionTransformer transformer = level.getTransformer().SSO();
		Vec3 eye = entity.getEyePosition();
		return new Vec3(transformer.Coord.X.unwrap(eye.x, center.x), eye.y, transformer.Coord.Z.unwrap(eye.z, center.z));
	}

	@Redirect(method = "hurtEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;position()Lnet/minecraft/world/phys/Vec3;"))
	public Vec3 unwrapPosition(Entity entity) {
		DimensionTransformer transformer = level.getTransformer().SSO();
		Vec3 position = entity.position();
		return new Vec3(transformer.Coord.X.unwrap(position.x, center.x), position.y, transformer.Coord.Z.unwrap(position.z, center.z));
	}
}
