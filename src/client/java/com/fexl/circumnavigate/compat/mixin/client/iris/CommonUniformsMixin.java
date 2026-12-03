/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.compat.mixin.client.iris;

import com.fexl.circumnavigate.core.DimensionTransformer;
import net.irisshaders.iris.gl.uniform.UniformHolder;
import net.irisshaders.iris.gl.uniform.UniformUpdateFrequency;
import net.irisshaders.iris.shaderpack.properties.PackDirectives;
import net.irisshaders.iris.uniforms.CommonUniforms;
import net.irisshaders.iris.uniforms.FrameUpdateNotifier;
import net.minecraft.client.Minecraft;
import org.joml.Vector2i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Exposes the wrapping width to Iris shader packs.
 * <p>
 * Shader packs need to know the finite world's dimensions to reproduce the wrap in their own vertex transforms.
 * The uniform is {@code dimensionBounds}, in chunks, matching the upstream 1.21.1 build.
 */
@Mixin(CommonUniforms.class)
public class CommonUniformsMixin {
	@Inject(method = "generalCommonUniforms", at = @At("HEAD"))
	private static void circumnavigate$generalCommonUniforms(UniformHolder uniforms, FrameUpdateNotifier updateNotifier, PackDirectives directives, CallbackInfo ci) {
		uniforms.uniform2i(UniformUpdateFrequency.PER_FRAME, "dimensionBounds", CommonUniformsMixin::circumnavigate$getDimensionBounds);
	}

	private static Vector2i circumnavigate$getDimensionBounds() {
		Minecraft minecraft = Minecraft.getInstance();
		DimensionTransformer transformer = minecraft.level != null ? minecraft.level.getTransformer() : DimensionTransformer.DISABLED;
		return new Vector2i(transformer.xWidth, transformer.zWidth);
	}
}
