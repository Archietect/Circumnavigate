/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.processing.worldgen;

/**
 * Injected into {@code GradientNoise} to expose a stable, lazily computed seed for toroidal sampling.
 */
public interface GradientNoiseSeed {
	long circumnavigate$seed();

	double circumnavigate$offsetY();
}
