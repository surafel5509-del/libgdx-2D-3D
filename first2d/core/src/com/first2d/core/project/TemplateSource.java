/*******************************************************************************
 * FIRST2D — access to template resources.
 *
 * <p>Templates are read through this interface because they live on the
 * classpath in a plain JVM test and inside the APK's assets on Android, and
 * neither environment can list classpath directories the same way.
 ******************************************************************************/
package com.first2d.core.project;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;

public interface TemplateSource {

	/** @param resourcePath slash-separated path inside the template root, never null. */
	InputStream open(String resourcePath) throws IOException;

	/**
	 * @param dirPath slash-separated directory relative to the template root, or
	 *            {@code ""} for the root itself.
	 * @return slash-separated paths of every file below {@code dirPath}, relative
	 *         to the template root. Empty directories are represented by a
	 *         {@code .keep} marker file inside them.
	 */
	List<String> list(String dirPath) throws IOException;

	/** Human-readable description used in error messages. */
	String describe();
}
