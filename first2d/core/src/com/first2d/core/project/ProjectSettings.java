/*******************************************************************************
 * FIRST2D — inputs of the create-project wizard.
 ******************************************************************************/
package com.first2d.core.project;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Everything the create-project wizard asks for, plus the validation rules the
 * wizard and {@link ProjectCreator} both enforce. Validation never throws: it
 * returns every problem it found so the UI can show them all at once.
 */
public final class ProjectSettings {

	/** Android package name: at least two segments, Java identifier rules. */
	public static final Pattern PACKAGE_PATTERN = Pattern
			.compile("^[A-Za-z_][A-Za-z0-9_]*(\\.[A-Za-z_][A-Za-z0-9_]*){1,}$");

	/** Directory name of a project: no path separators, no reserved names. */
	public static final Pattern PROJECT_NAME_PATTERN = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9 _.-]{0,63}$");

	public static final int MIN_DIMENSION = 160;
	public static final int MAX_DIMENSION = 4096;
	public static final int DIMENSION_STEP = 16;
	public static final int MAX_NAME_LENGTH = 64;

	private String name = "MyGame";
	private String packageName = "com.example.mygame";
	private ProjectType type = ProjectType.TYPE_2D;
	private ProjectLanguage language = ProjectLanguage.JAVA;
	private Orientation orientation = Orientation.LANDSCAPE;
	private int width = 1280;
	private int height = 720;
	private GraphicsConfig graphics = new GraphicsConfig();
	private TargetPlatform target = TargetPlatform.ANDROID;

	public ProjectSettings() {
	}

	public String name() {
		return name;
	}

	public ProjectSettings name(String name) {
		this.name = name == null ? "" : name.trim();
		return this;
	}

	public String packageName() {
		return packageName;
	}

	public ProjectSettings packageName(String packageName) {
		this.packageName = packageName == null ? "" : packageName.trim();
		return this;
	}

	public ProjectType type() {
		return type;
	}

	public ProjectSettings type(ProjectType type) {
		this.type = type == null ? ProjectType.TYPE_2D : type;
		return this;
	}

	public ProjectLanguage language() {
		return language;
	}

	public ProjectSettings language(ProjectLanguage language) {
		this.language = language == null ? ProjectLanguage.JAVA : language;
		return this;
	}

	public Orientation orientation() {
		return orientation;
	}

	public ProjectSettings orientation(Orientation orientation) {
		this.orientation = orientation == null ? Orientation.LANDSCAPE : orientation;
		return this;
	}

	public int width() {
		return width;
	}

	public ProjectSettings width(int width) {
		this.width = width;
		return this;
	}

	public int height() {
		return height;
	}

	public ProjectSettings height(int height) {
		this.height = height;
		return this;
	}

	public GraphicsConfig graphics() {
		return graphics;
	}

	public ProjectSettings graphics(GraphicsConfig graphics) {
		this.graphics = graphics == null ? new GraphicsConfig() : graphics;
		return this;
	}

	public TargetPlatform target() {
		return target;
	}

	public ProjectSettings target(TargetPlatform target) {
		this.target = target == null ? TargetPlatform.ANDROID : target;
		return this;
	}

	/** @return every validation problem, empty when the settings are usable. */
	public List<ProjectIssue> validate() {
		List<ProjectIssue> issues = new ArrayList<ProjectIssue>();

		if (name.length() == 0) {
			issues.add(ProjectIssue.error("name.empty", "name", "Project name is required."));
		} else if (name.length() > MAX_NAME_LENGTH) {
			issues.add(ProjectIssue.error("name.tooLong", "name",
					"Project name must be at most " + MAX_NAME_LENGTH + " characters."));
		} else if (!PROJECT_NAME_PATTERN.matcher(name).matches()) {
			issues.add(ProjectIssue.error("name.invalid", "name",
					"Project name may only contain letters, digits, spaces, '.', '_' and '-'."));
		} else if (name.equals(".") || name.equals("..")) {
			issues.add(ProjectIssue.error("name.invalid", "name", "That project name is not allowed."));
		}

		if (packageName.length() == 0) {
			issues.add(ProjectIssue.error("package.empty", "package", "Package name is required."));
		} else if (!PACKAGE_PATTERN.matcher(packageName).matches()) {
			issues.add(ProjectIssue.error("package.invalid", "package",
					"Package name must look like com.example.mygame."));
		} else if (packageName.endsWith(".")) {
			issues.add(ProjectIssue.error("package.invalid", "package", "Package name must not end with '.'."));
		}

		if (language == ProjectLanguage.KOTLIN) {
			issues.add(ProjectIssue.error("language.unsupported", "language",
					"Kotlin projects are not supported by this FIRST2D build yet. See docs/FIRST2D_ROADMAP.md."));
		}

		if (orientation == null) {
			issues.add(ProjectIssue.error("orientation.missing", "orientation", "Choose a screen orientation."));
		}

		issues.addAll(validateDimension("width", width));
		issues.addAll(validateDimension("height", height));

		issues.addAll(graphics.validate());
		return issues;
	}

	private List<ProjectIssue> validateDimension(String field, int value) {
		List<ProjectIssue> issues = new ArrayList<ProjectIssue>();
		if (value < MIN_DIMENSION || value > MAX_DIMENSION) {
			issues.add(ProjectIssue.error(field + ".range", field,
					"Resolution must be between " + MIN_DIMENSION + " and " + MAX_DIMENSION + "."));
		} else if (value % DIMENSION_STEP != 0) {
			issues.add(ProjectIssue.error(field + ".step", field,
					"Resolution must be a multiple of " + DIMENSION_STEP + "."));
		}
		return issues;
	}

	public boolean isValid() {
		return validate().isEmpty();
	}

	/** Builds the metadata record for these settings at the current time. */
	public ProjectMetadata toMetadata() {
		long now = System.currentTimeMillis();
		return new ProjectMetadata().name(name).packageName(packageName).type(type).language(language)
				.orientation(orientation).width(width).height(height).graphics(graphics.copy()).target(target)
				.createdAt(now).modifiedAt(now).first2dVersion(ProjectMetadata.FIRST2D_VERSION);
	}

	@Override
	public String toString() {
		return name + " [" + type.id() + "/" + language.id() + "]";
	}
}
