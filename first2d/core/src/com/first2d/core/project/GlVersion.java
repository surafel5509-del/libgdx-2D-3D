/*******************************************************************************
 * FIRST2D — OpenGL ES version requested by a project.
 ******************************************************************************/
package com.first2d.core.project;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.GL30;
import com.badlogic.gdx.graphics.GL31;
import com.badlogic.gdx.graphics.GL32;

/**
 * The GL API level a generated project asks for. FIRST2D never silently falls
 * back: the manifest declares the requested {@code glEsVersion} so a device that
 * cannot satisfy it filters the app out of the store instead of crashing at
 * startup.
 */
public enum GlVersion {
	GL20("GL20", 0x00020000, 2),
	GL30("GL30", 0x00030000, 3),
	GL31("GL31", 0x00030001, 3),
	GL32("GL32", 0x00030002, 3);

	private final String id;
	private final int manifestValue;
	private final int major;

	GlVersion(String id, int manifestValue, int major) {
		this.id = id;
		this.manifestValue = manifestValue;
		this.major = major;
	}

	public String id() {
		return id;
	}

	/** Value for {@code <uses-feature android:glEsVersion="...">}. */
	public int manifestValue() {
		return manifestValue;
	}

	public int major() {
		return major;
	}

	/** True when this level needs the 3D engine module at runtime. */
	public boolean is3D() {
		return this != GL20;
	}

	/** @return the matching libGDX interface, or {@code null} for {@link #GL20}. */
	public Class<?> glInterface() {
		switch (this) {
		case GL30:
			return GL30.class;
		case GL31:
			return GL31.class;
		case GL32:
			return GL32.class;
		case GL20:
		default:
			return GL20.class;
		}
	}

	public static GlVersion from(String value) {
		if (value == null) {
			throw new IllegalArgumentException("GL version must not be null");
		}
		String v = value.trim();
		for (GlVersion g : values()) {
			if (g.id.equalsIgnoreCase(v) || g.name().equalsIgnoreCase(v)) {
				return g;
			}
		}
		throw new IllegalArgumentException("Unknown GL version: " + value);
	}

	public static GlVersion fromOrNull(String value) {
		try {
			return from(value);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
