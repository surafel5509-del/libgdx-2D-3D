/*******************************************************************************
 * FIRST2D — ZIP entry validation and extraction boundary checks.
 ******************************************************************************/
package com.first2d.core.archive;

import java.io.File;
import java.io.IOException;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import com.first2d.core.files.Paths;

/** Rejects absolute paths, parent traversal, drive syntax and zip bombs. */
public final class ZipSlipGuard {

	public static final long DEFAULT_MAX_UNCOMPRESSED_BYTES = 512L * 1024L * 1024L;
	public static final int DEFAULT_MAX_ENTRIES = 10000;

	private ZipSlipGuard() {
	}

	/** Validates and normalises one ZIP entry name; directory trailing '/' is retained. */
	public static String validateEntryName(String name) throws IOException {
		if (name == null || name.length() == 0 || name.indexOf('\0') >= 0 || name.indexOf('\\') >= 0) {
			throw new IOException("Unsafe ZIP entry name: " + name);
		}
		if (name.startsWith("/") || name.matches("^[A-Za-z]:.*")) {
			throw new IOException("Absolute ZIP entry is not allowed: " + name);
		}
		boolean directory = name.endsWith("/");
		String[] segments = name.split("/", -1);
		StringBuilder out = new StringBuilder();
		for (String segment : segments) {
			if (segment.length() == 0 || segment.equals(".")) {
				continue;
			}
			if (segment.equals("..")) {
				throw new IOException("ZIP Slip entry is not allowed: " + name);
			}
			if (segment.indexOf(':') >= 0) {
				throw new IOException("Drive/URI syntax is not allowed in ZIP entries: " + name);
			}
			if (out.length() > 0) {
				out.append('/');
			}
			out.append(segment);
		}
		if (out.length() == 0) {
			throw new IOException("ZIP entry does not name a file or directory: " + name);
		}
		if (directory) {
			out.append('/');
		}
		return out.toString();
	}

	public static File resolve(File destinationRoot, String entryName) throws IOException {
		String normalized = validateEntryName(entryName);
		if (normalized.endsWith("/")) {
			normalized = normalized.substring(0, normalized.length() - 1);
		}
		return Paths.resolve(destinationRoot, normalized);
	}

	/** Audits every entry before extraction, including known uncompressed sizes. */
	public static void validateZip(ZipFile zip, long maxUncompressedBytes, int maxEntries) throws IOException {
		Enumeration<? extends ZipEntry> entries = zip.entries();
		long total = 0L;
		int count = 0;
		while (entries.hasMoreElements()) {
			ZipEntry entry = entries.nextElement();
			validateEntryName(entry.getName());
			count++;
			if (count > maxEntries) {
				throw new IOException("ZIP contains too many entries (limit " + maxEntries + ")");
			}
			if (!entry.isDirectory()) {
				if (entry.getSize() < 0L) {
					throw new IOException("ZIP entry has no reliable size; extraction will enforce the cap: "
							+ entry.getName());
				}
				// Subtract instead of adding first: a malicious ZipEntry can
				// report a size near Long.MAX_VALUE without overflowing total.
				if (entry.getSize() > maxUncompressedBytes - total) {
					throw new IOException("ZIP uncompressed size exceeds the limit");
				}
				total += entry.getSize();
			}
		}
	}

	/** Build-cache and secret files are not exported or imported. */
	public static boolean isExcluded(String relativePath) {
		try {
			String path = Paths.normalizeRelative(relativePath);
			String[] segments = path.split("/");
			for (String segment : segments) {
				if (segment.equals("build") || segment.equals(".gradle") || segment.equals(".first2d")
						|| segment.equals(".git") || segment.equals("out") || segment.equals("dist")) {
					return true;
				}
			}
			String name = path.substring(path.lastIndexOf('/') + 1);
			return name.equals(".DS_Store") || name.equals("Thumbs.db") || name.equals("local.properties")
					|| name.endsWith(".apk") || name.endsWith(".keystore") || name.endsWith(".jks")
					|| name.endsWith(".class") || name.endsWith(".tmp") || path.equals("first2d/history.log");
		} catch (IOException e) {
			return true;
		}
	}
}
