/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.commands;

import com.fexl.circumnavigate.core.DimensionTransformer;
import com.fexl.circumnavigate.core.WrappingManager;
import com.fexl.circumnavigate.options.DimensionWrappingSettings;
import com.fexl.circumnavigate.options.WorldWrappingPresets;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.DimensionArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.Locale;

/**
 * Server-side commands for inspecting and changing wrapping settings at runtime.
 *
 * <p>The same command tree is registered as {@code /circumnavigate} and {@code /circ}.
 * All changes are persisted to {@code level.dat} and pushed to every connected client,
 * including clients that are currently in another dimension.</p>
 */
public final class CircumnavigateCommand {
	private static final SuggestionProvider<CommandSourceStack> AXIS_SUGGESTIONS = (context, builder) -> {
		builder.suggest("X");
		builder.suggest("Z");
		return builder.buildFuture();
	};

	private static final SuggestionProvider<CommandSourceStack> PRESET_SUGGESTIONS = (context, builder) -> {
		for (WorldWrappingPresets.WorldWrappingPreset preset : WorldWrappingPresets.getPresets()) {
			builder.suggest("\"" + preset.name() + "\"");
		}
		return builder.buildFuture();
	};

	private CircumnavigateCommand() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(build("circumnavigate"));
		dispatcher.register(build("circ"));
	}

	private static LiteralArgumentBuilder<CommandSourceStack> build(String name) {
		return Commands.literal(name)
			.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
			.executes(context -> info(context, context.getSource().getLevel()))
			.then(Commands.literal("info")
				.executes(context -> info(context, context.getSource().getLevel()))
				.then(Commands.argument("dimension", DimensionArgument.dimension())
					.executes(context -> info(context, DimensionArgument.getDimension(context, "dimension")))))
			.then(Commands.literal("list")
				.executes(CircumnavigateCommand::list))
			.then(Commands.literal("set")
				.then(Commands.argument("dimension", DimensionArgument.dimension())
					.then(Commands.argument("xMin", IntegerArgumentType.integer())
						.then(Commands.argument("xMax", IntegerArgumentType.integer())
							.then(Commands.argument("zMin", IntegerArgumentType.integer())
								.then(Commands.argument("zMax", IntegerArgumentType.integer())
									.executes(context -> set(context,
										DimensionArgument.getDimension(context, "dimension"),
										IntegerArgumentType.getInteger(context, "xMin"),
										IntegerArgumentType.getInteger(context, "xMax"),
										IntegerArgumentType.getInteger(context, "zMin"),
										IntegerArgumentType.getInteger(context, "zMax"),
										null, 0, false))
									.then(Commands.argument("shiftAxis", StringArgumentType.word())
										.suggests(AXIS_SUGGESTIONS)
										.then(Commands.argument("shiftAmount", IntegerArgumentType.integer())
											.then(Commands.argument("useWrappedWorldGen", BoolArgumentType.bool())
												.executes(context -> {
													DimensionWrappingSettings.Axis axis = parseAxis(StringArgumentType.getString(context, "shiftAxis"));
													if (axis == null) {
														context.getSource().sendFailure(Component.literal("Unknown shift axis. Use X or Z."));
														return 0;
													}
													return set(context,
														DimensionArgument.getDimension(context, "dimension"),
														IntegerArgumentType.getInteger(context, "xMin"),
														IntegerArgumentType.getInteger(context, "xMax"),
														IntegerArgumentType.getInteger(context, "zMin"),
														IntegerArgumentType.getInteger(context, "zMax"),
														axis,
														IntegerArgumentType.getInteger(context, "shiftAmount"),
														BoolArgumentType.getBool(context, "useWrappedWorldGen"));
												}))))))))))
			.then(Commands.literal("bounds")
				.then(Commands.argument("dimension", DimensionArgument.dimension())
					.then(Commands.argument("min", IntegerArgumentType.integer())
						.then(Commands.argument("max", IntegerArgumentType.integer())
							.executes(context -> bounds(context,
								DimensionArgument.getDimension(context, "dimension"),
								IntegerArgumentType.getInteger(context, "min"),
								IntegerArgumentType.getInteger(context, "max")))))))
			.then(Commands.literal("shift")
				.then(Commands.argument("dimension", DimensionArgument.dimension())
					.then(Commands.argument("axis", StringArgumentType.word())
						.suggests(AXIS_SUGGESTIONS)
						.then(Commands.argument("amount", IntegerArgumentType.integer())
							.executes(context -> shift(context,
								DimensionArgument.getDimension(context, "dimension"),
								StringArgumentType.getString(context, "axis"),
								IntegerArgumentType.getInteger(context, "amount")))))))
			.then(Commands.literal("wrappedworldgen")
				.then(Commands.argument("dimension", DimensionArgument.dimension())
					.then(Commands.argument("enabled", BoolArgumentType.bool())
						.executes(context -> wrappedWorldGen(context,
							DimensionArgument.getDimension(context, "dimension"),
							BoolArgumentType.getBool(context, "enabled"))))))
			.then(Commands.literal("preset")
				.then(Commands.argument("preset", StringArgumentType.string())
					.suggests(PRESET_SUGGESTIONS)
					.executes(context -> preset(context, StringArgumentType.getString(context, "preset")))))
			.then(Commands.literal("disable")
				.then(Commands.argument("dimension", DimensionArgument.dimension())
					.executes(context -> disable(context, DimensionArgument.getDimension(context, "dimension")))))
			.then(Commands.literal("save")
				.executes(CircumnavigateCommand::save));
	}

	private static int info(CommandContext<CommandSourceStack> context, ServerLevel level) {
		CommandSourceStack source = context.getSource();
		DimensionTransformer transformer = level.getTransformer();
		String dimension = level.dimension().identifier().toString();

		if (!transformer.isWrapped()) {
			source.sendSuccess(() -> Component.literal("Wrapping is disabled for " + dimension + "."), false);
			return 1;
		}

		source.sendSuccess(() -> Component.literal("Wrapping for " + dimension + ": " + describe(transformer.wrappingSettings)), false);
		return 1;
	}

	private static int list(CommandContext<CommandSourceStack> context) {
		CommandSourceStack source = context.getSource();
		MinecraftServer server = source.getServer();

		for (ServerLevel level : server.getAllLevels()) {
			DimensionTransformer transformer = level.getTransformer();
			String dimension = level.dimension().identifier().toString();
			if (transformer.isWrapped()) {
				source.sendSuccess(() -> Component.literal(dimension + ": " + describe(transformer.wrappingSettings)), false);
			} else {
				source.sendSuccess(() -> Component.literal(dimension + ": disabled"), false);
			}
		}

		return 1;
	}

	private static int set(CommandContext<CommandSourceStack> context, ServerLevel level, int xMin, int xMax, int zMin, int zMax, DimensionWrappingSettings.Axis axis, int shiftAmount, boolean useWrappedWorldGen) {
		MinecraftServer server = context.getSource().getServer();
		DimensionWrappingSettings current = WrappingManager.getDimensionSettings(server, level.dimension());

		DimensionWrappingSettings.Axis resolvedAxis = axis != null
			? axis
			: current != null ? current.shiftAxis() : DimensionWrappingSettings.Axis.X;
		int resolvedShiftAmount = axis != null
			? shiftAmount
			: current != null ? current.shiftAmount() : 0;
		boolean resolvedWorldGen = axis != null
			? useWrappedWorldGen
			: current == null || current.useWrappedWorldGen();

		return apply(context, level.dimension(), new DimensionWrappingSettings(
			xMin, xMax, zMin, zMax, resolvedAxis, resolvedShiftAmount, resolvedWorldGen
		));
	}

	private static int bounds(CommandContext<CommandSourceStack> context, ServerLevel level, int min, int max) {
		MinecraftServer server = context.getSource().getServer();
		DimensionWrappingSettings current = WrappingManager.getDimensionSettings(server, level.dimension());

		DimensionWrappingSettings.Axis axis = current != null ? current.shiftAxis() : DimensionWrappingSettings.Axis.X;
		int shiftAmount = current != null ? current.shiftAmount() : 0;
		boolean useWrappedWorldGen = current == null || current.useWrappedWorldGen();

		return apply(context, level.dimension(), new DimensionWrappingSettings(
			min, max, min, max, axis, shiftAmount, useWrappedWorldGen
		));
	}

	private static int shift(CommandContext<CommandSourceStack> context, ServerLevel level, String axisName, int amount) {
		MinecraftServer server = context.getSource().getServer();
		DimensionWrappingSettings current = WrappingManager.getDimensionSettings(server, level.dimension());
		if (current == null) {
			context.getSource().sendFailure(Component.literal("Wrapping is disabled for that dimension. Use /circumnavigate set first."));
			return 0;
		}

		DimensionWrappingSettings.Axis axis = parseAxis(axisName);
		if (axis == null) {
			context.getSource().sendFailure(Component.literal("Unknown shift axis. Use X or Z."));
			return 0;
		}

		return apply(context, level.dimension(), new DimensionWrappingSettings(
			current.xChunkBoundMin(),
			current.xChunkBoundMax(),
			current.zChunkBoundMin(),
			current.zChunkBoundMax(),
			axis,
			amount,
			current.useWrappedWorldGen()
		));
	}

	private static int wrappedWorldGen(CommandContext<CommandSourceStack> context, ServerLevel level, boolean enabled) {
		MinecraftServer server = context.getSource().getServer();
		DimensionWrappingSettings current = WrappingManager.getDimensionSettings(server, level.dimension());
		if (current == null) {
			context.getSource().sendFailure(Component.literal("Wrapping is disabled for that dimension. Use /circumnavigate set first."));
			return 0;
		}

		return apply(context, level.dimension(), new DimensionWrappingSettings(
			current.xChunkBoundMin(),
			current.xChunkBoundMax(),
			current.zChunkBoundMin(),
			current.zChunkBoundMax(),
			current.shiftAxis(),
			current.shiftAmount(),
			enabled
		));
	}

	private static int preset(CommandContext<CommandSourceStack> context, String name) {
		WorldWrappingPresets.WorldWrappingPreset preset = findPreset(name);
		if (preset == null) {
			context.getSource().sendFailure(Component.literal("Unknown preset: " + name));
			return 0;
		}

		WrappingManager.applyPreset(context.getSource().getServer(), preset);
		context.getSource().sendSuccess(() -> Component.literal(
			"Applied preset " + preset.name() + " to the overworld and nether."
		), true);
		return 1;
	}

	private static int disable(CommandContext<CommandSourceStack> context, ServerLevel level) {
		String error = WrappingManager.applyDimension(context.getSource().getServer(), level.dimension(), null);
		if (error != null) {
			context.getSource().sendFailure(Component.literal(error));
			return 0;
		}

		context.getSource().sendSuccess(() -> Component.literal(
			"Disabled wrapping for " + level.dimension().identifier() + "."
		), true);
		return 1;
	}

	private static int save(CommandContext<CommandSourceStack> context) {
		WrappingManager.save(context.getSource().getServer());
		context.getSource().sendSuccess(() -> Component.literal("Saved wrapping settings."), false);
		return 1;
	}

	private static int apply(CommandContext<CommandSourceStack> context, ResourceKey<Level> dimension, DimensionWrappingSettings settings) {
		CommandSourceStack source = context.getSource();
		String error = WrappingManager.applyDimension(source.getServer(), dimension, settings);
		if (error != null) {
			source.sendFailure(Component.literal(error));
			return 0;
		}

		source.sendSuccess(() -> Component.literal(
			"Updated wrapping for " + dimension.identifier() + ": " + describe(settings)
		), true);
		return 1;
	}

	private static DimensionWrappingSettings.Axis parseAxis(String value) {
		try {
			return DimensionWrappingSettings.Axis.valueOf(value.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException exception) {
			return null;
		}
	}

	private static WorldWrappingPresets.WorldWrappingPreset findPreset(String name) {
		for (WorldWrappingPresets.WorldWrappingPreset preset : WorldWrappingPresets.getPresets()) {
			if (preset.name().equalsIgnoreCase(name)) {
				return preset;
			}
		}
		return null;
	}

	private static String describe(DimensionWrappingSettings settings) {
		return "X[" + settings.xChunkBoundMin() + ", " + settings.xChunkBoundMax() + "]"
			+ " Z[" + settings.zChunkBoundMin() + ", " + settings.zChunkBoundMax() + "]"
			+ " shift=" + settings.shiftAxis() + ":" + settings.shiftAmount()
			+ " wrappedWorldGen=" + settings.useWrappedWorldGen();
	}
}
