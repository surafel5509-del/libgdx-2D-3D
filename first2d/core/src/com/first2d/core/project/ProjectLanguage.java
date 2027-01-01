/*******************************************************************************
 * FIRST2D — programming language of a project.
 ******************************************************************************/
package com.first2d.core.project;

/**
 * Languages a generated project can be written in.
 *
 * <p>{@link #KOTLIN} is modelled because the editor tokenizer, the project model
 * and the template engine already carry it, but it is not {@link #isSupported()
 * supported} yet: the Kotlin Gradle plugin and stdlib wiring have to be
 * validated on a real device before FIRST2D may offer it. The UI hides the
 * option rather than offering something that cannot build.
 */
public enum ProjectLanguage {
	JAVA("JAVA", true),
	KOTLIN("KOTLIN", false);

	private final String id;
	private final boolean supported;

	ProjectLanguage(String id, boolean supported) {
		this.id = id;
		this.supported = supported;
	}

	public String id() {
		return id;
	}

	/** True when FIRST2D can currently generate a building project in this language. */
	public boolean isSupported() {
		return supported;
	}

	public static ProjectLanguage from(String value) {
		if (value == null) {
			throw new IllegalArgumentException("Project language must not be null");
		}
		String v = value.trim();
		for (ProjectLanguage l : values()) {
			if (l.id.equalsIgnoreCase(v) || l.name().equalsIgnoreCase(v)) {
				return l;
			}
		}
		throw new IllegalArgumentException("Unknown project language: " + value);
	}

	public static ProjectLanguage fromOrNull(String value) {
		try {
			return from(value);
		} catch (IllegalArgumentException e) {
			return null;
		}
	}
}
