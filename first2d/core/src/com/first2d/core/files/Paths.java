/*******************************************************************************
 * FIRST2D — canonical, project-relative path utilities.
 ******************************************************************************/
package com.first2d.core.files;

import java.io.File;
import java.io.IOException;

/**
 * Path rules shared by the project, file, asset and archive subsystems.
 *
 * <p>This class deliberately uses {@link File} rather than {@code java.nio.file}
 * because the core is also used on Android API 21. All public paths are slash
 * separated and relative to a project/workspace root.
 */
public final class Paths {

	public static final int MAX_PATH_LENGTH = 4096;

	private Paths() {
	}

	/** Validates and normalises a relative path. No filesystem access is performed. */
	public static String normalizeRelative(String path) throws IOException {
		if (path == null) {
			throw new IOException("Path is required");
		}
		if (path.length() == 0 || path.length() > MAX_PATH_LENGTH) {
			throw new IOException("Path is empty or too long");
		}
		if (path.indexOf('\0') >= 0 || path.indexOf('\\') >= 0 || path.indexOf('\n') >= 0 || path.indexOf('\r') >= 0) {
			throw new IOException("Path contains an unsupported character: " + path);
		}
		if (path.startsWith("/") || path.matches("^[A-Za-z]:.*")) {
			throw new IOException("Absolute paths are not allowed: " + path);
		}
		String[] segments = path.split("/", -1);
		StringBuilder out = new StringBuilder(path.length());
		for (String segment : segments) {
			if (segment.length() == 0 || segment.equals(".")) {
				continue;
			}
			if (segment.equals("..")) {
				throw new IOException("Parent path segments are not allowed: " + path);
			}
			if (segment.indexOf(':') >= 0) {
				throw new IOException("Drive/URI syntax is not allowed in paths: " + path);
			}
			if (out.length() > 0) {
				out.append('/');
			}
			out.append(segment);
		}
		if (out.length() == 0) {
			throw new IOException("Path does not name a file or directory");
		}
		return out.toString();
	}

	/** Resolves a path and guarantees that it remains below the canonical root. */
	public static File resolve(File root, String relative) throws IOException {
		if (root == null) {
			throw new IOException("Root is required");
		}
		String normalized = normalizeRelative(relative);
		File canonicalRoot = root.getCanonicalFile();
		File result = new File(canonicalRoot, normalized).getCanonicalFile();
		if (!isInside(canonicalRoot, result)) {
			throw new IOException("Path escapes the project root: " + relative);
		}
		return result;
	}

	/**
	 * Resolves an existing path without following a symlink in any path segment.
	 * The root itself may be a symlink; it is canonicalised once and used as the
	 * trust boundary.
	 */
	public static File resolveExisting(File root, String relative) throws IOException {
		String normalized = normalizeRelative(relative);
		File canonicalRoot = root.getCanonicalFile();
		File current = canonicalRoot;
		for (String segment : normalized.split("/")) {
			current = new File(current, segment);
			if (current.exists() && !current.getCanonicalFile().equals(current.getAbsoluteFile())) {
				throw new IOException("Symbolic links are not followed: " + normalized);
			}
		}
		File result = current.getCanonicalFile();
		if (!isInside(canonicalRoot, result)) {
			throw new IOException("Path escapes the project root: " + relative);
		}
		return result;
	}

	public static boolean isInside(File root, File candidate) throws IOException {
		String rootPath = root.getCanonicalPath();
		String candidatePath = candidate.getCanonicalPath();
		return candidatePath.equals(rootPath) || candidatePath.startsWith(rootPath + File.separator);
	}

	/** Returns a slash-separated path relative to {@code root}, or throws. */
	public static String relative(File root, File file) throws IOException {
		String rootPath = root.getCanonicalPath();
		String filePath = file.getCanonicalPath();
		if (!isInside(root, file)) {
			throw new IOException("File is outside the project root: " + file);
		}
		if (filePath.equals(rootPath)) {
			return "";
		}
		return filePath.substring(rootPath.length() + 1).replace(File.separatorChar, '/');
	}

	public static boolean isSymbolicLink(File file) throws IOException {
		return file.exists() && !file.getCanonicalFile().equals(file.getAbsoluteFile());
	}

	public static void ensureDirectory(File directory) throws IOException {
		if (directory.isDirectory()) {
			return;
		}
		if (directory.exists()) {
			throw new IOException("Not a directory: " + directory);
		}
		if (!directory.mkdirs() && !directory.isDirectory()) {
			throw new IOException("Could not create directory: " + directory);
		}
	}

	public static void deleteRecursively(File file) throws IOException {
		if (!file.exists()) {
			return;
		}
		if (file.isDirectory() && !isSymbolicLink(file)) {
			File[] children = file.listFiles();
			if (children == null) {
				throw new IOException("Could not list directory: " + file);
			}
			for (File child : children) {
				deleteRecursively(child);
			}
		}
		if (!file.delete() && file.exists()) {
			throw new IOException("Could not delete: " + file);
		}
	}
}
