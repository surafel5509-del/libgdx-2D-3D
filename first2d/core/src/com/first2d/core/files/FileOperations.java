/*******************************************************************************
 * FIRST2D — safe project file explorer operations.
 ******************************************************************************/

package com.first2d.core.files;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** File operations rooted at one project directory. Every method resolves paths through {@link Paths}; no method accepts an
 * arbitrary absolute destination. Mutating methods journal their intent before touching the filesystem. */
public class FileOperations {

	private static final Charset UTF_8 = Charset.forName("UTF-8");
	private static final int BUFFER_SIZE = 1024 * 1024;
	private static final int MAX_SEARCH_RESULTS = 500;

	private final File root;

	public FileOperations (File root) throws IOException {
		if (root == null) {
			throw new IOException("Project root is required");
		}
		this.root = root.getCanonicalFile();
		if (!this.root.isDirectory()) {
			throw new IOException("Project root is not a directory: " + root);
		}
	}

	public File root () {
		return root;
	}

	public FileEntry createFile (String relative) throws IOException {
		File file = Paths.resolve(root, relative);
		if (file.exists()) {
			throw new IOException("File already exists: " + relative);
		}
		Paths.ensureDirectory(file.getParentFile());
		FileJournal.append(root, "CREATE_FILE", relative);
		if (!file.createNewFile()) {
			throw new IOException("Could not create file: " + relative);
		}
		return FileEntry.fromFile(root, file);
	}

	public FileEntry createDirectory (String relative) throws IOException {
		File directory = Paths.resolve(root, relative);
		if (directory.exists()) {
			if (!directory.isDirectory()) {
				throw new IOException("A file already exists at: " + relative);
			}
			return FileEntry.fromFile(root, directory);
		}
		FileJournal.append(root, "CREATE_DIRECTORY", relative);
		Paths.ensureDirectory(directory);
		return FileEntry.fromFile(root, directory);
	}

	public FileEntry rename (String oldPath, String newPath, boolean force) throws IOException {
		File source = Paths.resolveExisting(root, oldPath);
		File destination = Paths.resolve(root, newPath);
		checkNotRoot(oldPath);
		checkProtected(oldPath, force);
		checkProtected(newPath, force);
		if (destination.exists()) {
			throw new IOException("Destination already exists: " + newPath);
		}
		if (source.isDirectory() && Paths.isInside(source, destination)) {
			throw new IOException("Cannot move a directory into itself");
		}
		Paths.ensureDirectory(destination.getParentFile());
		FileJournal.append(root, "RENAME", oldPath + " -> " + newPath);
		if (!source.renameTo(destination)) {
			throw new IOException("Could not rename " + oldPath + " to " + newPath);
		}
		return FileEntry.fromFile(root, destination);
	}

	public void delete (String relative, boolean force) throws IOException {
		checkNotRoot(relative);
		checkProtected(relative, force);
		File file = Paths.resolveExisting(root, relative);
		FileJournal.append(root, "DELETE", relative);
		Paths.deleteRecursively(file);
	}

	public FileEntry copy (String sourcePath, String destinationPath) throws IOException {
		File source = Paths.resolveExisting(root, sourcePath);
		File destination = Paths.resolve(root, destinationPath);
		checkNotRoot(sourcePath);
		if (destination.exists()) {
			throw new IOException("Destination already exists: " + destinationPath);
		}
		if (source.isDirectory() && Paths.isInside(source, destination)) {
			throw new IOException("Cannot copy a directory into itself");
		}
		Paths.ensureDirectory(destination.getParentFile());
		FileJournal.append(root, "COPY", sourcePath + " -> " + destinationPath);
		copyTree(source, destination);
		return FileEntry.fromFile(root, destination);
	}

	public FileEntry move (String sourcePath, String destinationPath, boolean force) throws IOException {
		return rename(sourcePath, destinationPath, force);
	}

	public FileEntry duplicate (String sourcePath) throws IOException {
		File source = Paths.resolveExisting(root, sourcePath);
		String parent = parentOf(sourcePath);
		String name = source.getName();
		String extension = "";
		int dot = name.lastIndexOf('.');
		if (dot > 0) {
			extension = name.substring(dot);
			name = name.substring(0, dot);
		}
		for (int i = 1; i < 1000; i++) {
			String suffix = i == 1 ? "-copy" : "-copy-" + i;
			String candidate = parent.length() == 0 ? name + suffix + extension : parent + "/" + name + suffix + extension;
			if (!Paths.resolve(root, candidate).exists()) {
				return copy(sourcePath, candidate);
			}
		}
		throw new IOException("Could not find a free duplicate name for " + sourcePath);
	}

	public FileEntry duplicate (String sourcePath, String desiredName) throws IOException {
		if (desiredName == null || desiredName.indexOf('/') >= 0 || desiredName.indexOf('\\') >= 0) {
			throw new IOException("Duplicate name must be a single file name");
		}
		String parent = parentOf(sourcePath);
		String destination = parent.length() == 0 ? desiredName : parent + "/" + desiredName;
		return copy(sourcePath, destination);
	}

	public List<FileEntry> list (String directory) throws IOException {
		File dir = directory == null || directory.length() == 0 ? root : Paths.resolveExisting(root, directory);
		if (!dir.isDirectory()) {
			throw new IOException("Not a directory: " + directory);
		}
		File[] children = dir.listFiles();
		if (children == null) {
			throw new IOException("Could not list directory: " + directory);
		}
		List<FileEntry> result = new ArrayList<FileEntry>();
		for (File child : children) {
			if (Paths.isSymbolicLink(child)) {
				continue;
			}
			result.add(FileEntry.fromFile(root, child));
		}
		Collections.sort(result, new Comparator<FileEntry>() {
			@Override
			public int compare (FileEntry a, FileEntry b) {
				if (a.isDirectory() != b.isDirectory()) {
					return a.isDirectory() ? -1 : 1;
				}
				return a.name().compareToIgnoreCase(b.name());
			}
		});
		return result;
	}

	public FileEntry info (String relative) throws IOException {
		return FileEntry.fromFile(root, Paths.resolveExisting(root, relative));
	}

	public boolean exists (String relative) throws IOException {
		if (relative == null || relative.length() == 0) {
			return true;
		}
		return Paths.resolve(root, relative).exists();
	}

	public String readText (String relative) throws IOException {
		File file = Paths.resolveExisting(root, relative);
		if (!file.isFile()) {
			throw new IOException("Not a file: " + relative);
		}
		FileInputStream in = new FileInputStream(file);
		try {
			return new String(readAll(in), UTF_8);
		} finally {
			in.close();
		}
	}

	public void writeText (String relative, String text) throws IOException {
		if (FileJournal.PATH.equals(Paths.normalizeRelative(relative))) {
			throw new IOException("The operation journal is read-only");
		}
		File file = Paths.resolve(root, relative);
		Paths.ensureDirectory(file.getParentFile());
		if (file.isDirectory()) {
			throw new IOException("Cannot overwrite a directory: " + relative);
		}
		FileJournal.append(root, "WRITE", relative);
		FileOutputStream out = new FileOutputStream(file, false);
		try {
			out.write((text == null ? "" : text).getBytes(UTF_8));
		} finally {
			out.close();
		}
	}

	/** Case-insensitive name/path/extension search, bounded to 500 hits. */
	public List<FileEntry> search (String query, int maxResults) throws IOException {
		String needle = query == null ? "" : query.trim().toLowerCase(Locale.US);
		int limit = maxResults <= 0 ? MAX_SEARCH_RESULTS : Math.min(maxResults, MAX_SEARCH_RESULTS);
		List<FileEntry> result = new ArrayList<FileEntry>();
		if (needle.length() == 0) {
			return result;
		}
		searchTree(root, "", needle, limit, result);
		return result;
	}

	private void searchTree (File directory, String prefix, String needle, int limit, List<FileEntry> result) throws IOException {
		if (result.size() >= limit) {
			return;
		}
		File[] children = directory.listFiles();
		if (children == null) {
			return;
		}
		for (File child : children) {
			if (Paths.isSymbolicLink(child) || isExcludedDirectory(child)) {
				continue;
			}
			String path = prefix.length() == 0 ? child.getName() : prefix + "/" + child.getName();
			if (path.toLowerCase(Locale.US).contains(needle)) {
				result.add(FileEntry.fromFile(root, child));
				if (result.size() >= limit) {
					return;
				}
			}
			if (child.isDirectory()) {
				searchTree(child, path, needle, limit, result);
			}
		}
	}

	private static boolean isExcludedDirectory (File file) {
		String name = file.getName();
		return name.equals("build") || name.equals(".gradle") || name.equals(".first2d") || name.equals(".git")
			|| name.equals("out") || name.equals("dist");
	}

	private void checkProtected (String path, boolean force) throws IOException {
		if (!force && ProtectedPaths.isProtected(root, path)) {
			throw new IOException(
				"Refusing to modify protected project file '" + path + "'. Confirm this destructive action explicitly to continue.");
		}
	}

	private static void checkNotRoot (String path) throws IOException {
		if (path == null || path.length() == 0 || ".".equals(path) || "/".equals(path)) {
			throw new IOException("The project root cannot be renamed or deleted");
		}
	}

	private static String parentOf (String path) {
		String normalized = path == null ? "" : path.replace('\\', '/');
		int slash = normalized.lastIndexOf('/');
		return slash < 0 ? "" : normalized.substring(0, slash);
	}

	private static void copyTree (File source, File destination) throws IOException {
		if (Paths.isSymbolicLink(source)) {
			throw new IOException("Symbolic links are not copied: " + source);
		}
		if (source.isDirectory()) {
			Paths.ensureDirectory(destination);
			File[] children = source.listFiles();
			if (children == null) {
				throw new IOException("Could not list directory: " + source);
			}
			for (File child : children) {
				copyTree(child, new File(destination, child.getName()));
			}
		} else {
			copyFile(source, destination);
		}
	}

	private static void copyFile (File source, File destination) throws IOException {
		InputStream in = new FileInputStream(source);
		try {
			OutputStream out = new FileOutputStream(destination, false);
			try {
				copy(in, out);
			} finally {
				out.close();
			}
		} finally {
			in.close();
		}
	}

	private static void copy (InputStream in, OutputStream out) throws IOException {
		byte[] buffer = new byte[BUFFER_SIZE];
		int count;
		while ((count = in.read(buffer)) >= 0) {
			if (count > 0) {
				out.write(buffer, 0, count);
			}
		}
	}

	private static byte[] readAll (InputStream in) throws IOException {
		java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
		copy(in, out);
		return out.toByteArray();
	}
}
