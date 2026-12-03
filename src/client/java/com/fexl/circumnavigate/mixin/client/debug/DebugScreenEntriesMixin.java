/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.mixin.client.debug;

import com.fexl.circumnavigate.Circumnavigate;
import com.fexl.circumnavigate.client.gui.debug.WrappingDebugEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

/**
 * Registers the wrapping info entry and adds it to the default F3 profile.
 * <p>
 * The entry has to be registered from {@code DebugScreenEntries}' own initialiser: the profile map is built
 * there, and the debug list resolves entries by id when it is first rebuilt.
 */
@Mixin(DebugScreenEntries.class)
public class DebugScreenEntriesMixin {
	@Shadow @Final @Mutable private static Map<DebugScreenProfile, Map<Identifier, DebugScreenEntryStatus>> PROFILES;

	@Inject(method = "<clinit>", at = @At("TAIL"))
	private static void circumnavigate$registerWrappingEntry(CallbackInfo ci) {
		// 26.3 renders F3 entries in Identifier order (path first, then namespace), not registration order. Upstream
		// spliced its lines in right after the block/chunk position lines, so pick a path that sorts between
		// "player_position" and "player_section_position" to land at the same place.
		Identifier id = Identifier.fromNamespaceAndPath(Circumnavigate.MOD_ID, "player_position_wrapping");
		DebugScreenEntries.register(id, new WrappingDebugEntry());

		Map<DebugScreenProfile, Map<Identifier, DebugScreenEntryStatus>> profiles = new HashMap<>(PROFILES);
		Map<Identifier, DebugScreenEntryStatus> defaultProfile = new HashMap<>(profiles.get(DebugScreenProfile.DEFAULT));
		defaultProfile.put(id, DebugScreenEntryStatus.IN_OVERLAY);
		profiles.put(DebugScreenProfile.DEFAULT, Map.copyOf(defaultProfile));
		PROFILES = Map.copyOf(profiles);
	}
}
