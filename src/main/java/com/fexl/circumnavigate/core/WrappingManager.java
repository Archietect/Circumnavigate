/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.core;

import com.fexl.circumnavigate.accessors.TransformerAccessor;
import com.fexl.circumnavigate.accessors.WorldWrappingSettingsAccessor;
import com.fexl.circumnavigate.mixin.chunk.ChunkMapInvoker;
import com.fexl.circumnavigate.network.packet.DimensionWrappingPayload;
import com.fexl.circumnavigate.options.DimensionWrappingSettings;
import com.fexl.circumnavigate.options.WorldWrappingPresets;
import com.fexl.circumnavigate.options.WorldWrappingSettings;
import com.fexl.circumnavigate.options.WrappingOptions;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.protocol.game.ClientboundSetChunkCacheRadiusPacket;
import net.minecraft.network.protocol.game.ClientboundSetSimulationDistancePacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.DistanceManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Applies wrapping settings to a running server.
 *
 * <p>Changing the bounds of a live world is more involved than changing the value in
 * {@code level.dat}: every cached transformer (the level itself, the chunk distance
 * manager and its child trackers, and each player's tracking view) has to be replaced,
 * players and entities that ended up outside the new bounds have to be wrapped back
 * inside them, and clients have to be told both the new settings and the new chunk
 * coordinates. This class keeps all of that in one place so the command implementation
 * stays small.</p>
 */
public final class WrappingManager {
	private WrappingManager() {
	}

	/**
	 * @return the world wrapping settings stored on the server's level data, or {@code null}
	 * if the world was not created with wrapping settings.
	 */
	public static WorldWrappingSettings getSettings(MinecraftServer server) {
		if (server.getWorldData() instanceof WorldWrappingSettingsAccessor accessor) {
			return accessor.getWorldWrappingSettings();
		}
		return null;
	}

	/**
	 * @return the settings for a single dimension, or {@code null} when it is not wrapped.
	 */
	public static DimensionWrappingSettings getDimensionSettings(MinecraftServer server, ResourceKey<Level> dimension) {
		WorldWrappingSettings settings = getSettings(server);
		return settings == null ? null : settings.dimensions().get(dimension);
	}

	/**
	 * Applies a preset to the overworld and nether, matching the single-player settings screen.
	 */
	public static void applyPreset(MinecraftServer server, WorldWrappingPresets.WorldWrappingPreset preset) {
		applyDimension(server, Level.OVERWORLD, preset.getOverworldSettings());
		applyDimension(server, Level.NETHER, preset.getNetherSettings());
	}

	/**
	 * Changes the wrapping settings for one dimension. Passing {@code null} disables wrapping
	 * for that dimension.
	 *
	 * @return an error message when the settings are invalid, otherwise {@code null}.
	 */
	public static String applyDimension(MinecraftServer server, ResourceKey<Level> dimension, DimensionWrappingSettings settings) {
		if (settings != null) {
			String error = validate(settings);
			if (error != null) {
				return error;
			}
		}

		WorldWrappingSettings oldSettings = getSettings(server);
		Map<ResourceKey<Level>, DimensionWrappingSettings> dimensions = oldSettings != null
			? new HashMap<>(oldSettings.dimensions())
			: new HashMap<>();

		if (settings == null) {
			dimensions.remove(dimension);
		} else {
			dimensions.put(dimension, settings);
		}

		WrappingOptions options = oldSettings != null ? oldSettings.options() : new WrappingOptions(1);
		if (server.getWorldData() instanceof WorldWrappingSettingsAccessor accessor) {
			accessor.setWorldWrappingSettings(new WorldWrappingSettings(options, dimensions));
		}

		ServerLevel targetLevel = null;
		for (ServerLevel level : server.getAllLevels()) {
			if (level.dimension().equals(dimension)) {
				targetLevel = level;
				break;
			}
		}

		List<ServerPlayer> players = targetLevel == null
			? List.of()
			: new ArrayList<>(targetLevel.players());

		// Phase 1: forget the chunks the clients currently know about while the old transformer
		// is still active, so the forget packets carry the old client coordinates. This is
		// necessary even when the old transformer was disabled: those chunks are at plain
		// server coordinates and would otherwise collide with the new wrapped copies. The view
		// is cleared at the same time so a teleport triggered below cannot diff against the
		// stale view and send a mix of old and new coordinates.
		for (ServerPlayer player : players) {
			forgetTrackedChunks(player);
		}

		// Phase 2: send the new transformer before any packet built with it. The client
		// processes play payloads in packet order, so this has to happen after the forget
		// packets and before the new centre/chunk/teleport packets. The client keeps a
		// transformer per dimension, so every player needs the update, not just the players
		// currently inside the changed dimension.
		DimensionWrappingSettings payloadSettings = settings != null
			? settings
			: DimensionTransformer.DISABLED.wrappingSettings;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (ServerPlayNetworking.canSend(player, DimensionWrappingPayload.TYPE)) {
				ServerPlayNetworking.send(player, new DimensionWrappingPayload(dimension, payloadSettings));
			}
		}

		// Phase 3: swap the server-side transformer and rebuild the tracking views.
		if (targetLevel != null) {
			applyToLevel(targetLevel, settings, players);
		}

		save(server);
		return null;
	}

	/**
	 * Persists the current settings to {@code level.dat}.
	 */
	public static void save(MinecraftServer server) {
		// flush = false keeps this command cheap; level.dat itself is written synchronously.
		server.saveEverything(true, false, true);
	}

	/**
	 * Removes every chunk the player's client currently has from the client's chunk storage.
	 * The view is replaced with {@link ChunkTrackingView#EMPTY} so the next update sends the
	 * cache centre and marks the whole new view as pending.
	 */
	private static void forgetTrackedChunks(ServerPlayer player) {
		ChunkTrackingView oldView = player.getChunkTrackingView();
		if (oldView instanceof ChunkTrackingView.Positioned positioned) {
			//Views created before the runtime change carry the old transformer. A missing
			//transformer can only happen for a view that was never populated, in which case
			//there is nothing to forget (forEach would fail without one).
			if (((TransformerAccessor) (Object) positioned).getTransformer() != null) {
				oldView.forEach(chunkPos -> player.connection.chunkSender.dropChunk(player, chunkPos));
			}
		}
		player.setChunkTrackingView(ChunkTrackingView.EMPTY);
	}

	private static void applyToLevel(ServerLevel level, DimensionWrappingSettings settings, List<ServerPlayer> players) {
		DimensionTransformer newTransformer = settings == null
			? DimensionTransformer.DISABLED
			: new DimensionTransformer(settings, false);

		// Swap the transformer everywhere it is cached before any new packets are sent.
		level.setTransformer(newTransformer);

		// The chunk distance manager caches the transformer and pushes it to its four child
		// trackers. The POI tracker reads the level transformer directly.
		DistanceManager distanceManager = level.getChunkSource().chunkMap.getDistanceManager();
		((TransformerAccessor) distanceManager).refreshTransformer(newTransformer);

		wrapEntities(level, newTransformer);

		// The maximum usable view distance depends on the world width, so the server-side
		// distance has to be re-limited before the views are rebuilt. setViewDistance also
		// refreshes the tracking views itself; the explicit update below covers the case where
		// the value did not change.
		int viewDistance = level.getServer().getPlayerList().getViewDistance();
		int simulationDistance = level.getServer().getPlayerList().getSimulationDistance();
		int limitedViewDistance = newTransformer.limitViewDistance(viewDistance);
		int limitedSimulationDistance = newTransformer.limitViewDistance(simulationDistance);
		level.getChunkSource().setViewDistance(limitedViewDistance);
		level.getChunkSource().setSimulationDistance(limitedSimulationDistance);

		ChunkMapInvoker chunkMap = (ChunkMapInvoker) level.getChunkSource().chunkMap;
		for (ServerPlayer player : players) {
			level.getChunkSource().move(player);
			chunkMap.circumnavigate$updateChunkTracking(player);

			// The maximum usable view distance depends on the world width, so the client has
			// to be told the new limit even if it did not change its options. Vanilla sends
			// the requested distance clamped to the server-side view distance; mirror that so
			// the client does not wait for chunks outside the wrapped world.
			if (player.requestedViewDistance() > 0) {
				player.connection.send(new ClientboundSetChunkCacheRadiusPacket(
					Mth.clamp(player.requestedViewDistance(), 2, limitedViewDistance)
				));
			}
			player.connection.send(new ClientboundSetSimulationDistancePacket(limitedSimulationDistance));
		}
	}

	/**
	 * Wraps players and entities that are outside the new bounds back inside them. Players
	 * also have their tracked client position adjusted so the chunk packets that follow use
	 * the same coordinate space as the client.
	 */
	private static void wrapEntities(ServerLevel level, DimensionTransformer transformer) {
		for (ServerPlayer player : new ArrayList<>(level.players())) {
			double oldX = player.getX();
			double oldZ = player.getZ();
			double oldClientX = player.getClientX();
			double oldClientZ = player.getClientZ();

			double serverX = transformer.Coord.X.wrap(oldX);
			double serverZ = transformer.Coord.Z.wrap(oldZ);
			double clientX = transformer.Coord.X.unwrap(oldClientX, serverX);
			double clientZ = transformer.Coord.Z.unwrap(oldClientZ, serverZ);

			boolean moved = serverX != oldX || serverZ != oldZ || clientX != oldClientX || clientZ != oldClientZ;

			// Update the client coordinate reference before sending the teleport packet: the
			// packet transformer unwraps the server position against this reference.
			player.setClientX(clientX);
			player.setClientZ(clientZ);

			if (moved) {
				player.teleportTo(serverX, player.getY(), serverZ);
			}
		}

		List<Entity> entities = new ArrayList<>();
		level.getAllEntities().forEach(entities::add);

		for (Entity entity : entities) {
			if (entity instanceof ServerPlayer) {
				continue;
			}

			double x = entity.getX();
			double z = entity.getZ();
			if (!transformer.Coord.X.isOver(x) && !transformer.Coord.Z.isOver(z)) {
				continue;
			}

			entity.teleportTo(
				transformer.Coord.X.wrap(x),
				entity.getY(),
				transformer.Coord.Z.wrap(z)
			);
		}
	}

	/**
	 * @return an error message when the settings would produce an unusable world.
	 */
	public static String validate(DimensionWrappingSettings settings) {
		if (settings.xChunkBoundMin() >= settings.xChunkBoundMax()) {
			return "The X minimum must be smaller than the X maximum.";
		}
		if (settings.zChunkBoundMin() >= settings.zChunkBoundMax()) {
			return "The Z minimum must be smaller than the Z maximum.";
		}

		long xWidth = (long) settings.xChunkBoundMax() - settings.xChunkBoundMin();
		long zWidth = (long) settings.zChunkBoundMax() - settings.zChunkBoundMin();
		if (xWidth < CoordinateConstants.MIN_LEVEL_WIDTH) {
			return "The X width must be at least " + CoordinateConstants.MIN_LEVEL_WIDTH + " chunks.";
		}
		if (zWidth < CoordinateConstants.MIN_LEVEL_WIDTH) {
			return "The Z width must be at least " + CoordinateConstants.MIN_LEVEL_WIDTH + " chunks.";
		}

		long limit = CoordinateConstants.DISABLING_CHUNK_POS;
		if (Math.abs((long) settings.xChunkBoundMin()) >= limit
			|| Math.abs((long) settings.xChunkBoundMax()) >= limit
			|| Math.abs((long) settings.zChunkBoundMin()) >= limit
			|| Math.abs((long) settings.zChunkBoundMax()) >= limit) {
			return "The bounds are outside the supported chunk range.";
		}

		return null;
	}
}
