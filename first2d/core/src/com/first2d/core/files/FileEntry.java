/*******************************************************************************
 * FIRST2D — immutable file-explorer entry.
 ******************************************************************************/

package com.first2d.core.files;

import java.io.File;

/** A project-relative file or directory, with display metadata. */
public final class FileEntry {

	private final String path;
	private final boolean directory;
	private final long size;
	private final long modifiedAt;
	private final String extension;

	public FileEntry (String path, boolean directory, long size, long modifiedAt) {
		this.path = path == null ? "" : path;
		this.directory = directory;
		this.size = size;
		this.modifiedAt = modifiedAt;
		int slash = this.path.lastIndexOf('/');
		String name = slash >= 0 ? this.path.substring(slash + 1) : this.path;
		int dot = name.lastIndexOf('.');
		this.extension = dot > 0 && dot < name.length() - 1 ? name.substring(dot + 1).toLowerCase() : "";
	}

	public static FileEntry fromFile (File root, File file) {
		try {
			return new FileEntry(Paths.relative(root, file), file.isDirectory(), file.isDirectory() ? 0L : file.length(),
				file.lastModified());
		} catch (Exception e) {
			throw new IllegalArgumentException("File is outside the project root: " + file, e);
		}
	}

	public String path () {
		return path;
	}

	public String name () {
		int slash = path.lastIndexOf('/');
		return slash >= 0 ? path.substring(slash + 1) : path;
	}

	public boolean isDirectory () {
		return directory;
	}

	public long size () {
		return size;
	}

	public long modifiedAt () {
		return modifiedAt;
	}

	public String extension () {
		return extension;
	}

	@Override
	public String toString () {
		return path + (directory ? "/" : " (" + size + " bytes)");
	}
}
