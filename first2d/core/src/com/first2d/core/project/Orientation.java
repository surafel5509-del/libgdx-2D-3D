/*******************************************************************************
 * FIRST2D — screen orientation of a project.
 ******************************************************************************/

package com.first2d.core.project;

public enum Orientation {
	LANDSCAPE("LANDSCAPE", true), PORTRAIT("PORTRAIT", false),
	/** Follows the device sensor; the manifest does not lock an orientation. */
	SENSOR("SENSOR", true);

	private final String id;
	private final boolean locked;

	Orientation (String id, boolean locked) {
		this.id = id;
		this.locked = locked;
	}

	public String id () {
		return id;
	}

	/** False only for {@link #SENSOR}, where the activity must not request a fixed orientation. */
	public boolean isLocked () {
		return locked;
	}

	public static Orientation from (String value) {
		if (value == null) {
			throw new IllegalArgumentException("Orientation must not be null");
		}
		String v = value.trim();
		for (Orientation o : values()) {
			if (o.id.equalsIgnoreCase(v) || o.name().equalsIgnoreCase(v)) {
				return o;
			}
		}
		throw new IllegalArgumentException("Unknown orientation: " + value);
	}

	public static Orientation fromOrNull (String value) {
		try {
			return from(value);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
