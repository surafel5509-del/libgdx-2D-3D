/*******************************************************************************
 * FIRST2D — metadata and on-disk project validation.
 ******************************************************************************/
package com.first2d.core.project;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

import com.first2d.core.files.Paths;

/** Strict validation shared by project creation, opening and ZIP import. */
public class ProjectValidator {

	private static final Charset UTF_8 = Charset.forName("UTF-8");

	/** Validates a metadata record without accessing the filesystem. */
	public List<ProjectIssue> validate(ProjectMetadata metadata) {
		List<ProjectIssue> issues = new ArrayList<ProjectIssue>();
		if (metadata == null) {
			issues.add(ProjectIssue.error("metadata.missing", "metadata", "Project metadata is required."));
			return issues;
		}
		if (metadata.schema() != ProjectMetadata.SCHEMA) {
			issues.add(ProjectIssue.error("schema.unsupported", "schema", "Unsupported project schema: "
					+ metadata.schema() + ". Expected " + ProjectMetadata.SCHEMA + "."));
		}
		String name = metadata.name();
		if (name == null || name.trim().length() == 0) {
			issues.add(ProjectIssue.error("name.empty", "name", "Project name is required."));
		} else {
			if (name.length() > ProjectSettings.MAX_NAME_LENGTH) {
				issues.add(ProjectIssue.error("name.tooLong", "name", "Project name is too long."));
			}
			if (!name.equals(name.trim()) || name.indexOf('/') >= 0 || name.indexOf('\\') >= 0
					|| name.equals(".") || name.equals("..")) {
				issues.add(ProjectIssue.error("name.invalid", "name",
						"Project name contains invalid or path-like characters."));
			}
		}
		String packageName = metadata.packageName();
		if (packageName == null || !ProjectSettings.PACKAGE_PATTERN.matcher(packageName).matches()) {
			issues.add(ProjectIssue.error("package.invalid", "package",
					"Package name must look like com.example.mygame."));
		}
		if (metadata.type() == null) {
			issues.add(ProjectIssue.error("type.missing", "type", "Project type is required."));
		}
		if (metadata.language() == null || metadata.language() == ProjectLanguage.KOTLIN) {
			issues.add(ProjectIssue.error("language.unsupported", "language",
					"Only Java projects are supported by this FIRST2D build."));
		}
		if (metadata.orientation() == null) {
			issues.add(ProjectIssue.error("orientation.missing", "orientation", "Screen orientation is required."));
		}
		if (metadata.target() == null) {
			issues.add(ProjectIssue.error("target.missing", "target", "Target platform is required."));
		}
		issues.addAll(validateDimension("width", metadata.width()));
		issues.addAll(validateDimension("height", metadata.height()));
		if (metadata.graphics() == null) {
			issues.add(ProjectIssue.error("graphics.missing", "graphics", "Graphics configuration is required."));
		} else {
			issues.addAll(metadata.graphics().validate());
		}
		if (metadata.createdAt() < 0L || metadata.modifiedAt() < 0L) {
			issues.add(ProjectIssue.error("timestamps.invalid", "timestamps", "Project timestamps cannot be negative."));
		} else if (metadata.createdAt() > 0L && metadata.modifiedAt() > 0L
				&& metadata.modifiedAt() < metadata.createdAt()) {
			issues.add(ProjectIssue.warning("timestamps.order", "timestamps",
					"Modified time is earlier than creation time."));
		}
		return issues;
	}

	public List<ProjectIssue> validate(ProjectSettings settings) {
		if (settings == null) {
			List<ProjectIssue> issues = new ArrayList<ProjectIssue>();
			issues.add(ProjectIssue.error("settings.missing", "settings", "Project settings are required."));
			return issues;
		}
		return settings.validate();
	}

	private List<ProjectIssue> validateDimension(String field, int value) {
		List<ProjectIssue> issues = new ArrayList<ProjectIssue>();
		if (value < ProjectSettings.MIN_DIMENSION || value > ProjectSettings.MAX_DIMENSION) {
			issues.add(ProjectIssue.error(field + ".range", field, "Resolution is outside the supported range."));
		} else if (value % ProjectSettings.DIMENSION_STEP != 0) {
			issues.add(ProjectIssue.error(field + ".step", field,
					"Resolution must be a multiple of " + ProjectSettings.DIMENSION_STEP + "."));
		}
		return issues;
	}

	/** Finds the current metadata file, falling back to the legacy location. */
	public File metadataFile(File projectRoot) {
		File current = new File(projectRoot, ProjectMetadata.FILE_PATH);
		return current.isFile() ? current : new File(projectRoot, ProjectMetadata.LEGACY_FILE_PATH);
	}

	public ProjectMetadata readMetadata(File projectRoot) throws IOException {
		File file = metadataFile(projectRoot);
		if (!file.isFile()) {
			throw new IOException("Project metadata not found: " + ProjectMetadata.FILE_PATH);
		}
		FileInputStream in = new FileInputStream(file);
		try {
			java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
			byte[] buffer = new byte[8192];
			int count;
			while ((count = in.read(buffer)) >= 0) {
				if (count > 0) {
					out.write(buffer, 0, count);
				}
			}
			return ProjectMetadata.fromJson(new String(out.toByteArray(), UTF_8));
		} finally {
			in.close();
		}
	}

	/** Writes the current metadata location, creating its parent directory. */
	public void writeMetadata(File projectRoot, ProjectMetadata metadata) throws IOException {
		List<ProjectIssue> issues = validate(metadata);
		if (hasErrors(issues)) {
			throw new ProjectException(issues);
		}
		File file = Paths.resolve(projectRoot, ProjectMetadata.FILE_PATH);
		Paths.ensureDirectory(file.getParentFile());
		FileOutputStream out = new FileOutputStream(file, false);
		try {
			out.write(metadata.toJson().getBytes(UTF_8));
		} finally {
			out.close();
		}
	}

	/**
	 * Validates both metadata and the minimum generated-project structure. The
	 * returned list contains all findings; callers can present them together.
	 */
	public List<ProjectIssue> validateProject(File projectRoot) {
		List<ProjectIssue> issues = new ArrayList<ProjectIssue>();
		if (projectRoot == null || !projectRoot.isDirectory()) {
			issues.add(ProjectIssue.error("project.root", "root", "Project directory does not exist."));
			return issues;
		}
		File metadataFile = metadataFile(projectRoot);
		if (!metadataFile.isFile()) {
			issues.add(ProjectIssue.error("metadata.missing", "metadata",
					"Missing " + ProjectMetadata.FILE_PATH + " or legacy project.json."));
			return issues;
		}
		ProjectMetadata metadata;
		try {
			metadata = readMetadata(projectRoot);
		} catch (IOException e) {
			issues.add(ProjectIssue.error("metadata.invalid", "metadata", e.getMessage()));
			return issues;
		}
		issues.addAll(validate(metadata));
		if (metadataFile.getName().equals(ProjectMetadata.LEGACY_FILE_PATH)
				&& !new File(projectRoot, ProjectMetadata.FILE_PATH).exists()) {
			issues.add(ProjectIssue.warning("metadata.legacy", "metadata",
					"Legacy project.json will be migrated when the project is opened."));
		}
		if (!hasErrors(issues)) {
			validateStructure(projectRoot, metadata, issues);
		}
		return issues;
	}

	private void validateStructure(File root, ProjectMetadata metadata, List<ProjectIssue> issues) {
		String[] directories = { "core/src/main/java", "android/src/main", "assets" };
		for (String directory : directories) {
			if (!new File(root, directory).isDirectory()) {
				issues.add(ProjectIssue.error("structure.directory", directory,
						"Required project directory is missing: " + directory));
			}
		}
		String[] files = { "build.gradle", "settings.gradle", "gradle.properties",
				"android/src/main/AndroidManifest.xml" };
		for (String file : files) {
			if (!new File(root, file).isFile()) {
				issues.add(ProjectIssue.error("structure.file", file, "Required project file is missing: " + file));
			}
		}
		String packagePath = metadata.packageName().replace('.', '/');
		String mainGame = "core/src/main/java/" + packagePath + "/MainGame.java";
		String launcher = "android/src/main/java/" + packagePath + "/AndroidLauncher.java";
		if (!new File(root, mainGame).isFile()) {
			issues.add(ProjectIssue.error("structure.mainGame", mainGame,
					"MainGame.java is missing for package " + metadata.packageName() + "."));
		}
		if (!new File(root, launcher).isFile()) {
			issues.add(ProjectIssue.error("structure.launcher", launcher,
					"AndroidLauncher.java is missing for package " + metadata.packageName() + "."));
		}
	}

	public void requireValid(File projectRoot) throws ProjectException {
		List<ProjectIssue> issues = validateProject(projectRoot);
		if (hasErrors(issues)) {
			throw new ProjectException(issues);
		}
	}

	public static boolean hasErrors(List<ProjectIssue> issues) {
		for (ProjectIssue issue : issues) {
			if (issue.isError()) {
				return true;
			}
		}
		return false;
	}
}
