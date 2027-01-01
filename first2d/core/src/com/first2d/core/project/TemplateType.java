/*******************************************************************************
 * FIRST2D — project template identifiers.
 ******************************************************************************/
package com.first2d.core.project;

/**
 * A template is a directory tree of classpath resources under
 * {@code templates/<key>}. Adding a template means adding resources plus one
 * enum constant — nothing else in the kernel changes.
 */
public enum TemplateType {

	DEFAULT_2D("2d", ProjectType.TYPE_2D),
	DEFAULT_3D("3d", ProjectType.TYPE_3D);

	private final String key;
	private final ProjectType type;

	TemplateType(String key, ProjectType type) {
		this.key = key;
		this.type = type;
	}

	/** Resource directory name, e.g. {@code "templates/2d"}. */
	public String key() {
		return key;
	}

	public ProjectType type() {
		return type;
	}

	public static TemplateType forProjectType(ProjectType type) {
		for (TemplateType t : values()) {
			if (t.type == type) {
				return t;
			}
		}
		throw new IllegalArgumentException("No template for project type " + type);
	}
}
