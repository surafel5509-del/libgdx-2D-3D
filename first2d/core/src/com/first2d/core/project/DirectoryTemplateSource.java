/*******************************************************************************
 * FIRST2D — {@link TemplateSource} backed by a directory on disk.
 *
 * <p>Used by the JVM test suite and by the future {@code first2d-tools} CLI,
 * where the templates are read straight out of the source tree.
 ******************************************************************************/

package com.first2d.core.project;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DirectoryTemplateSource implements TemplateSource {

	private final File root;

	/** @param root the directory that contains {@code templates/<key>} folders. */
	public DirectoryTemplateSource (File root) {
		if (root == null) {
			throw new IllegalArgumentException("root is required");
		}
		this.root = root;
	}

	@Override
	public InputStream open (String resourcePath) throws IOException {
		return new FileInputStream(resolve(resourcePath));
	}

	@Override
	public List<String> list (String dirPath) throws IOException {
		File dir = dirPath == null || dirPath.length() == 0 ? root : new File(root, dirPath);
		if (!dir.isDirectory()) {
			throw new IOException("Template directory not found: " + dir.getAbsolutePath());
		}
		List<String> out = new ArrayList<String>();
		collect(dir, dirPath, out);
		Collections.sort(out);
		return out;
	}

	private void collect (File dir, String prefix, List<String> out) {
		File[] children = dir.listFiles();
		if (children == null) {
			return;
		}
		for (File child : children) {
			String path = prefix == null || prefix.length() == 0 ? child.getName() : prefix + "/" + child.getName();
			if (child.isDirectory()) {
				collect(child, path, out);
			} else {
				out.add(path);
			}
		}
	}

	@Override
	public String describe () {
		return "directory " + root.getAbsolutePath();
	}

	private File resolve (String resourcePath) {
		if (resourcePath == null || resourcePath.length() == 0) {
			throw new IllegalArgumentException("resourcePath is required");
		}
		if (resourcePath.startsWith("/") || resourcePath.contains("..")) {
			throw new IllegalArgumentException("Invalid template path: " + resourcePath);
		}
		return new File(root, resourcePath);
	}
}
