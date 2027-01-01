/*******************************************************************************
 * FIRST2D — complete project generation from validated templates.
 ******************************************************************************/
package com.first2d.core.project;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import com.first2d.core.files.Paths;

/** Creates a complete 2D or 3D project from classpath or directory templates. */
public class ProjectCreator {

	private static final Charset UTF_8 = Charset.forName("UTF-8");
	private final TemplateSource templates;
	private final ProjectValidator validator;

	public ProjectCreator() {
		this(ClasspathTemplateSource.forTemplates(ProjectCreator.class.getClassLoader()));
	}

	public ProjectCreator(TemplateSource templates) {
		this(templates, new ProjectValidator());
	}

	public ProjectCreator(TemplateSource templates, ProjectValidator validator) {
		if (templates == null || validator == null) {
			throw new IllegalArgumentException("templates and validator are required");
		}
		this.templates = templates;
		this.validator = validator;
	}

	/** @return the newly created project directory. */
	public File create(ProjectSettings settings, File parentDirectory) throws IOException {
		List<ProjectIssue> issues = validator.validate(settings);
		if (ProjectValidator.hasErrors(issues)) {
			throw new ProjectException(issues);
		}
		if (parentDirectory == null || !parentDirectory.isDirectory()) {
			throw new IOException("Parent directory does not exist: " + parentDirectory);
		}
		TemplateType templateType = TemplateType.forProjectType(settings.type());
		String templateRoot = templateType.key();
		List<String> entries = templates.list(templateRoot);
		if (entries == null || entries.isEmpty()) {
			throw new IOException("Template is empty: " + templateRoot + " (" + templates.describe() + ")");
		}

		Set<String> files = new LinkedHashSet<String>();
		Set<String> directories = new LinkedHashSet<String>();
		for (String entry : entries) {
			String normalized = Paths.normalizeRelative(entry);
			String prefix = templateRoot + "/";
			if (!normalized.startsWith(prefix)) {
				throw new IOException("Template entry is outside " + templateRoot + ": " + entry);
			}
			String relative = normalized.substring(prefix.length());
			if (relative.length() == 0 || relative.equals("index")) {
				continue;
			}
			if (relative.endsWith("/.keep") || relative.equals(".keep")) {
				directories.add(relative.equals(".keep") ? "" : relative.substring(0, relative.length() - "/.keep".length()));
				continue;
			}
			if (relative.equals(ProjectMetadata.FILE_PATH)) {
				// Metadata is generated from ProjectSettings, never trusted from a template.
				continue;
			}
			if (!files.add(relative)) {
				throw new IOException("Duplicate template entry: " + relative);
			}
		}
		validateRequiredEntries(files, settings);

		File parent = parentDirectory.getCanonicalFile();
		File destination = new File(parent, settings.name());
		if (destination.exists()) {
			throw new IOException("Project already exists: " + destination);
		}
		File temporary = new File(parent, "." + settings.name() + ".tmp-" + UUID.randomUUID().toString());
		if (!temporary.mkdir()) {
			throw new IOException("Could not create staging directory: " + temporary);
		}
		boolean moved = false;
		try {
			for (String directory : directories) {
				String targetDirectory = substitute(directory, settings);
				if (targetDirectory.length() > 0) {
					Paths.ensureDirectory(Paths.resolve(temporary, targetDirectory));
				}
			}
			for (String relative : files) {
				String targetRelative = substitute(relative, settings);
				Paths.normalizeRelative(targetRelative);
				copyTemplateEntry(templateRoot + "/" + relative, Paths.resolve(temporary, targetRelative), settings);
			}
			validator.writeMetadata(temporary, settings.toMetadata());
			List<ProjectIssue> generatedIssues = validator.validateProject(temporary);
			if (ProjectValidator.hasErrors(generatedIssues)) {
				throw new ProjectException(generatedIssues);
			}
			if (!temporary.renameTo(destination)) {
				throw new IOException("Could not move staged project into place: " + destination);
			}
			moved = true;
			return destination;
		} finally {
			if (!moved) {
				Paths.deleteRecursively(temporary);
			}
		}
	}

	private void validateRequiredEntries(Set<String> entries, ProjectSettings settings) throws IOException {
		String packagePath = "<PACKAGE_PATH>";
		String[] required = { "build.gradle", "settings.gradle", "gradle.properties", "README.md",
				"core/build.gradle", "android/build.gradle", "core/src/main/java/" + packagePath + "/MainGame.java",
				"core/src/main/java/" + packagePath + "/screens/RootScreen.java",
				"android/src/main/AndroidManifest.xml", "android/src/main/java/" + packagePath + "/AndroidLauncher.java",
				"android/src/main/res/values/strings.xml", "android/src/main/res/values/styles.xml" };
		for (String path : required) {
			if (!entries.contains(path)) {
				throw new IOException("Template " + settings.type().id() + " is missing required file: " + path);
			}
		}
	}

	private void copyTemplateEntry(String resourcePath, File destination, ProjectSettings settings) throws IOException {
		Paths.ensureDirectory(destination.getParentFile());
		InputStream in = templates.open(resourcePath);
		if (in == null) {
			throw new IOException("Template resource disappeared: " + resourcePath);
		}
		try {
			OutputStream out = new FileOutputStream(destination, false);
			try {
				if (isText(resourcePath)) {
					String text = new String(readAll(in), UTF_8);
					out.write(substitute(text, settings).getBytes(UTF_8));
				} else {
					copy(in, out);
				}
			} finally {
				out.close();
			}
		} finally {
			in.close();
		}
		if (resourcePath.endsWith("/gradlew") || resourcePath.equals("gradlew")) {
			destination.setExecutable(true, false);
		}
	}

	private static String substitute(String text, ProjectSettings settings) {
		Map<String, String> tokens = new HashMap<String, String>();
		tokens.put("<PACKAGE>", settings.packageName());
		tokens.put("<PACKAGE_PATH>", settings.packageName().replace('.', '/'));
		tokens.put("<NAME>", settings.name());
		tokens.put("<NAME_XML>", xml(settings.name()));
		tokens.put("<WIDTH>", Integer.toString(settings.width()));
		tokens.put("<HEIGHT>", Integer.toString(settings.height()));
		tokens.put("<ORIENTATION>", settings.orientation().id());
		tokens.put("<MANIFEST_ORIENTATION>", manifestOrientation(settings.orientation()));
		tokens.put("<GL>", settings.graphics().gl().id());
		tokens.put("<GL_ES_VERSION>", glEsVersion(settings.graphics().gl()));
		tokens.put("<USE_GL30>", Boolean.toString(settings.graphics().gl() != GlVersion.GL20));
		tokens.put("<SAMPLES>", Integer.toString(settings.graphics().samples()));
		tokens.put("<VSYNC>", Boolean.toString(settings.graphics().vsync()));
		tokens.put("<CONTINUOUS_RENDERING>", Boolean.toString(settings.graphics().continuousRendering()));
		tokens.put("<TARGET>", settings.target().id());
		tokens.put("<FIRST2D_VERSION>", ProjectMetadata.FIRST2D_VERSION);
		tokens.put("<ENGINE_VERSION>", settings.toMetadata().engineVersion());

		// Longest first: <NAME_XML> must not be partially replaced by <NAME>.
		List<String> tokenNames = new ArrayList<String>(tokens.keySet());
		Collections.sort(tokenNames, new Comparator<String>() {
			@Override
			public int compare(String a, String b) {
				return b.length() - a.length();
			}
		});
		for (String tokenName : tokenNames) {
			text = text.replace(tokenName, tokens.get(tokenName));
		}
		return text;
	}

	private static String manifestOrientation(Orientation orientation) {
		switch (orientation) {
		case PORTRAIT:
			return "portrait";
		case SENSOR:
			return "fullSensor";
		case LANDSCAPE:
		default:
			return "landscape";
		}
	}

	private static String glEsVersion(GlVersion gl) {
		String hex = Integer.toHexString(gl.manifestValue());
		StringBuilder out = new StringBuilder("0x");
		for (int i = hex.length(); i < 8; i++) {
			out.append('0');
		}
		return out.append(hex).toString();
	}

	private static String xml(String value) {
		return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")
				.replace("'", "&apos;");
	}

	private static boolean isText(String path) {
		String name = path.substring(path.lastIndexOf('/') + 1);
		if (name.equals("gradlew") || name.equals("gradlew.bat")) {
			return true;
		}
		String extension = "";
		int dot = name.lastIndexOf('.');
		if (dot >= 0) {
			extension = name.substring(dot + 1).toLowerCase();
		}
		return extension.equals("java") || extension.equals("gradle") || extension.equals("properties")
				|| extension.equals("xml") || extension.equals("json") || extension.equals("md") || extension.equals("txt")
				|| extension.equals("glsl") || extension.equals("vert") || extension.equals("frag")
				|| extension.equals("yaml") || extension.equals("yml") || extension.equals("pro")
				|| extension.equals("keep");
	}

	private static byte[] readAll(InputStream in) throws IOException {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		copy(in, out);
		return out.toByteArray();
	}

	private static void copy(InputStream in, OutputStream out) throws IOException {
		byte[] buffer = new byte[8192];
		int count;
		while ((count = in.read(buffer)) >= 0) {
			if (count > 0) {
				out.write(buffer, 0, count);
			}
		}
	}
}
