/*
 * SPDX-License-Identifier: AGPL-3.0-only
 */

package com.fexl.circumnavigate.accessors;

import com.fexl.circumnavigate.core.DimensionTransformer;

public interface TransformerAccessor {
	DimensionTransformer getTransformer();
	void setTransformer(DimensionTransformer transformer);

	/**
	 * Replaces the transformer and refreshes any cached state that was derived from it.
	 * Most implementations only need to replace the field, but composite trackers
	 * (such as the distance manager) also have to push the new transformer to their
	 * child trackers.
	 */
	default void refreshTransformer(DimensionTransformer transformer) {
		setTransformer(transformer);
	}
}
