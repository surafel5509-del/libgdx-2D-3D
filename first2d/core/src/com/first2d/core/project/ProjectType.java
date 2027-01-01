/*******************************************************************************
 * FIRST2D — project type.
 ******************************************************************************/
package com.first2d.core.project;

/**
 * The two kinds of game project FIRST2D can create. The identifier is what is
 * persisted in {@code first2d/project.json}; the enum constant name is never
 * written to disk, so renaming a constant is a source-compatible change.
 */
public enum ProjectType {
	TYPE_2D("2D"),
	TYPE_3D("3D");

	private final String id;

	ProjectType(String id) {
		this.id = id;
	}

	/** Stable, persisted identifier, e.g. {@code "2D"}. */
	public String id() {
		return id;
	}

	public boolean is3D() {
		return this == TYPE_3D;
	}

	public boolean is2D() {
		return this == TYPE_2D;
	}

	/** Case-insensitive lookup by {@link #id()} or enum name. */
	public static ProjectType from(String value) {
		if (value == null) {
			throw new IllegalArgumentException("Project type must not be null");
		}
		String v = value.trim();
		for (ProjectType t : values()) {
			if (t.id.equalsIgnoreCase(v) || t.name().equalsIgnoreCase(v)) {
				return t;
			}
		}
		throw new IllegalArgumentException("Unknown project type: " + value);
	}

	/** @return the type or {@code null} when the value cannot be parsed. */
	public static ProjectType fromOrNull(String value) {
		try {
			return from(value);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
