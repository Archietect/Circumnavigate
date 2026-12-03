/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.entity;

import com.fexl.circumnavigate.core.DimensionTransformer;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.MovementPacket;
import net.minecraft.network.protocol.game.VecDeltaCodec;
import net.minecraft.server.level.ServerEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerEntity.class)
public abstract class ServerEntityMixin {
	@Shadow @Final private ServerLevel level;
	@Shadow @Final public Entity entity;
	@Shadow @Final private VecDeltaCodec positionCodec;
	@Shadow private int teleportDelay;
	@Shadow private boolean wasOnGround;

	/**
	 * When the wrapped distance between the last sent position and the current one exceeds the distance a relative
	 * move packet can represent, send a full position sync packet instead so the client is teleported across the
	 * world boundary.
	 */
	@Inject(method = "createMovePacket", at = @At("HEAD"), cancellable = true)
	private void wrapPosition(PositionPath position, byte yRot, byte xRot, boolean shouldSendPosition, boolean shouldSendRotation, CallbackInfoReturnable<MovementPacket<ClientGamePacketListener>> cir) {
		DimensionTransformer transformer = this.level.getTransformer();
		Vec3 sentPosition = this.positionCodec.getBase();
		Vec3 currentPosition = position.endPosition();

		if (transformer.Vector3D.sqrDistToBounds(sentPosition, currentPosition) > 8.0) {
			this.wasOnGround = this.entity.onGround();
			this.teleportDelay = 0;
			cir.setReturnValue(ClientboundEntityPositionSyncPacket.of(this.entity, position));
		}
	}
}
