/*******************************************************************************
 * FIRST2D — files that need an explicit destructive-action confirmation.
 ******************************************************************************/
package com.first2d.core.files;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Centralises the engine/project files that must not be removed accidentally. */
public final class ProtectedPaths {

	private static final Set<String> ESSENTIAL = new HashSet<String>(Arrays.asList(
			"first2d/project.json", "project.json", "build.gradle", "settings.gradle", "gradle.properties",
			"android/src/main/AndroidManifest.xml", "first2d/history.log"));

	private ProtectedPaths() {
	}

	/**
	 * Returns true for metadata/build files and for the project-structure roots.
	 * Descendants of {@code core} and {@code android} remain editable as normal
	 * source files; deleting the roots themselves requires confirmation.
	 */
	public static boolean isProtected(File root, String path) {
		try {
			String normalized = Paths.normalizeRelative(path);
			return isProtected(normalized);
		} catch (IOException e) {
			// An invalid path is never safe to delete or rename.
			return true;
		}
	}

	public static boolean isProtected(String path) {
		try {
			String normalized = Paths.normalizeRelative(path);
			if (ESSENTIAL.contains(normalized)) {
				return true;
			}
			return normalized.equals("core") || normalized.equals("android") || normalized.equals("first2d")
					|| normalized.startsWith("first2d/");
		} catch (IOException e) {
			return true;
		}
	}

	/** Exact engine files which always need confirmation, even for a rename. */
	public static boolean isEssential(String path) {
		try {
			return ESSENTIAL.contains(Paths.normalizeRelative(path));
		} catch (IOException e) {
			return true;
		}
	}

	public static Set<String> essentialPaths() {
		return new HashSet<String>(ESSENTIAL);
	}
}
