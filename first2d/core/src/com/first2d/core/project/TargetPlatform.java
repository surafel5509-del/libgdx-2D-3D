/*******************************************************************************
 * FIRST2D — build target of a project.
 ******************************************************************************/
package com.first2d.core.project;

/**
 * Where the generated project is meant to run. Both values produce an Android
 * Gradle project; {@link #ANDROID_DESKTOP} additionally adds the LWJGL3 desktop
 * launcher so the same code can be previewed on a workstation.
 */
public enum TargetPlatform {
	ANDROID("ANDROID"),
	ANDROID_DESKTOP("ANDROID_DESKTOP");

	private final String id;

	TargetPlatform(String id) {
		this.id = id;
	}

	public String id() {
		return id;
	}

	public boolean isDesktop() {
		return this == ANDROID_DESKTOP;
	}

	public static TargetPlatform from(String value) {
		if (value == null) {
			throw new IllegalArgumentException("Target platform must not be null");
		}
		String v = value.trim();
		for (TargetPlatform t : values()) {
			if (t.id.equalsIgnoreCase(v) || t.name().equalsIgnoreCase(v)) {
				return t;
			}
		}
		throw new IllegalArgumentException("Unknown target platform: " + value);
	}

	public static TargetPlatform fromOrNull(String value) {
		try {
			return from(value);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
