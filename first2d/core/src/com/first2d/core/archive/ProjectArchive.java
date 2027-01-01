/*******************************************************************************
 * FIRST2D — portable project ZIP export and safe import.
 ******************************************************************************/
package com.first2d.core.archive;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import com.first2d.core.files.Paths;
import com.first2d.core.project.ProjectIssue;
import com.first2d.core.project.ProjectMetadata;
import com.first2d.core.project.ProjectValidator;

/** Exports complete projects and imports them without trusting ZIP paths. */
public class ProjectArchive {

	private static final Charset UTF_8 = Charset.forName("UTF-8");
	private static final long MAX_METADATA_BYTES = 1024L * 1024L;
	private final ProjectValidator validator;

	public ProjectArchive() {
		this(new ProjectValidator());
	}

	public ProjectArchive(ProjectValidator validator) {
		if (validator == null) {
			throw new IllegalArgumentException("validator is required");
		}
		this.validator = validator;
	}

	/** Writes a new archive and replaces an existing destination only after success. */
	public ArchiveReport exportProject(File projectRoot, File zipFile) throws IOException {
		validator.requireValid(projectRoot);
		File root = projectRoot.getCanonicalFile();
		File archive = zipFile.getCanonicalFile();
		if (archive.isDirectory()) {
			throw new IOException("Archive destination is a directory: " + archive);
		}
		File parent = archive.getParentFile();
		Paths.ensureDirectory(parent);
		File temporary = new File(parent, "." + archive.getName() + ".tmp-" + UUID.randomUUID().toString());
		ExportContext context = new ExportContext();
		ZipOutputStream out = null;
		boolean complete = false;
		try {
			out = new ZipOutputStream(new FileOutputStream(temporary, false));
			writeTree(root, root, archive, temporary, out, context);
			out.finish();
			out.close();
			out = null;
			if (archive.exists() && !archive.delete()) {
				throw new IOException("Could not replace existing archive: " + archive);
			}
			if (!temporary.renameTo(archive)) {
				throw new IOException("Could not move completed archive into place");
			}
			complete = true;
			return new ArchiveReport(archive, root, context.files, context.bytes);
		} finally {
			if (out != null) {
				try {
					out.close();
				} catch (IOException ignored) {
				}
			}
			if (!complete && temporary.exists()) {
				temporary.delete();
			}
		}
	}

	private static void writeTree(File root, File file, File archive, File temporary, ZipOutputStream out,
			ExportContext context) throws IOException {
		if (Paths.isSymbolicLink(file)) {
			throw new IOException("Symbolic links are not exported: " + file);
		}
		String relative = Paths.relative(root, file);
		if (file.equals(archive) || file.equals(temporary) || relative.length() > 0 && ZipSlipGuard.isExcluded(relative)) {
			return;
		}
		if (file.isDirectory()) {
			if (relative.length() > 0) {
				ZipEntry entry = new ZipEntry(relative + "/");
				entry.setTime(file.lastModified());
				out.putNextEntry(entry);
				out.closeEntry();
				context.directories++;
			}
			File[] children = file.listFiles();
			if (children == null) {
				throw new IOException("Could not list project directory: " + file);
			}
			for (File child : children) {
				writeTree(root, child, archive, temporary, out, context);
			}
		} else if (file.isFile()) {
			if (relative.length() == 0) {
				throw new IOException("Invalid project root file");
			}
			ZipEntry entry = new ZipEntry(relative);
			entry.setTime(file.lastModified());
			out.putNextEntry(entry);
			InputStream in = new FileInputStream(file);
			try {
				context.bytes += copy(in, out, Long.MAX_VALUE, context.bytes);
			} finally {
				in.close();
			}
			out.closeEntry();
			context.files++;
		}
	}

	public ArchiveReport importProject(File zipFile, File workspace) {
		return importProject(zipFile, workspace, new ImportOptions());
	}

	/**
	 * Imports into a staging directory and returns a report rather than leaving a
	 * partial project on validation or extraction failure.
	 */
	public ArchiveReport importProject(File zipFile, File workspace, ImportOptions options) {
		ArchiveReport report = new ArchiveReport(zipFile, null, 0, 0L);
		File stage = null;
		try {
			if (options == null) {
				options = new ImportOptions();
			}
			File workspaceRoot = workspace.getCanonicalFile();
			Paths.ensureDirectory(workspaceRoot);
			ZipFile zip = new ZipFile(zipFile);
			try {
				ZipSlipGuard.validateZip(zip, options.maxUncompressedBytes(), options.maxEntries());
				MetadataInfo metadataInfo = findMetadata(zip);
				if (metadataInfo == null) {
					report.addError("No FIRST2D project metadata was found in the archive");
					return report;
				}
				ProjectMetadata metadata = readMetadata(zip, metadataInfo.entry);
				List<ProjectIssue> issues = validator.validate(metadata);
				if (ProjectValidator.hasErrors(issues)) {
					for (ProjectIssue issue : issues) {
						report.addError(issue.toString());
					}
					return report;
				}
				validateSingleRoot(zip, metadataInfo.prefix);
				File destination = destinationFor(workspaceRoot, metadata.name(), options);
				if (destination == null) {
					report.addError("Project already exists and duplicate policy is FAIL: " + metadata.name());
					return report;
				}

				stage = new File(workspaceRoot, ".first2d/import-" + UUID.randomUUID().toString());
				Paths.ensureDirectory(stage);
				ImportContext context = new ImportContext(options.maxUncompressedBytes());
				Enumeration<? extends ZipEntry> entries = zip.entries();
				while (entries.hasMoreElements()) {
					ZipEntry entry = entries.nextElement();
					String name = ZipSlipGuard.validateEntryName(entry.getName());
					if (ZipSlipGuard.isExcluded(name)) {
						report.addWarning("Excluded cache/secret entry: " + name);
						continue;
					}
					File output = ZipSlipGuard.resolve(stage, name);
					if (entry.isDirectory()) {
						Paths.ensureDirectory(output);
					} else {
						extractEntry(zip, entry, output, context);
						context.files++;
					}
				}
				File extractedRoot = metadataInfo.prefix.length() == 0 ? stage
						: new File(stage, metadataInfo.prefix);
				if (!extractedRoot.isDirectory()) {
					report.addError("Archive does not contain the detected project directory");
					return report;
				}
				List<ProjectIssue> structureIssues = validator.validateProject(extractedRoot);
				if (ProjectValidator.hasErrors(structureIssues)) {
					for (ProjectIssue issue : structureIssues) {
						report.addError(issue.toString());
					}
					return report;
				}
				if (destination.exists()) {
					report.addError("Destination appeared during import: " + destination);
					return report;
				}
				if (!extractedRoot.renameTo(destination)) {
					report.addError("Could not move imported project into the workspace");
					return report;
				}
				ArchiveReport success = new ArchiveReport(zipFile, destination, context.files, context.bytes);
				for (String warning : report.warnings()) {
					success.addWarning(warning);
				}
				return success;
			} finally {
				zip.close();
			}
		} catch (IOException e) {
			report.addError(e.getMessage() == null ? e.toString() : e.getMessage());
			return report;
		} catch (RuntimeException e) {
			report.addError("Archive validation failed: " + e.getMessage());
			return report;
		} finally {
			if (stage != null) {
				try {
					Paths.deleteRecursively(stage);
				} catch (IOException ignored) {
				}
			}
		}
	}

	private static MetadataInfo findMetadata(ZipFile zip) throws IOException {
		MetadataInfo result = null;
		Enumeration<? extends ZipEntry> entries = zip.entries();
		while (entries.hasMoreElements()) {
			ZipEntry entry = entries.nextElement();
			String name = ZipSlipGuard.validateEntryName(entry.getName());
			String suffix = null;
			if (name.equals(ProjectMetadata.FILE_PATH) || name.endsWith("/" + ProjectMetadata.FILE_PATH)) {
				suffix = ProjectMetadata.FILE_PATH;
			} else if (name.equals(ProjectMetadata.LEGACY_FILE_PATH) || name.endsWith("/" + ProjectMetadata.LEGACY_FILE_PATH)) {
				suffix = ProjectMetadata.LEGACY_FILE_PATH;
			}
			if (suffix != null) {
				if (result != null) {
					throw new IOException("Archive contains multiple project metadata files");
				}
				String prefix = name.substring(0, name.length() - suffix.length());
				if (prefix.endsWith("/")) {
					prefix = prefix.substring(0, prefix.length() - 1);
				}
				result = new MetadataInfo(entry, prefix);
			}
		}
		return result;
	}

	private ProjectMetadata readMetadata(ZipFile zip, ZipEntry entry) throws IOException {
		if (entry.getSize() > MAX_METADATA_BYTES) {
			throw new IOException("Project metadata is too large");
		}
		InputStream in = zip.getInputStream(entry);
		try {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buffer = new byte[8192];
			int count;
			long total = 0L;
			while ((count = in.read(buffer)) >= 0) {
				if (count > 0) {
					total += count;
					if (total > MAX_METADATA_BYTES) {
						throw new IOException("Project metadata exceeds the size limit");
					}
					out.write(buffer, 0, count);
				}
			}
			return ProjectMetadata.fromJson(new String(out.toByteArray(), UTF_8));
		} finally {
			in.close();
		}
	}

	private static void validateSingleRoot(ZipFile zip, String prefix) throws IOException {
		if (prefix.length() == 0) {
			return;
		}
		Enumeration<? extends ZipEntry> entries = zip.entries();
		while (entries.hasMoreElements()) {
			String name = ZipSlipGuard.validateEntryName(entries.nextElement().getName());
			String withoutTrailingSlash = name.endsWith("/") ? name.substring(0, name.length() - 1) : name;
			if (!withoutTrailingSlash.equals(prefix) && !withoutTrailingSlash.startsWith(prefix + "/")) {
				throw new IOException("Archive contains files outside its project root: " + name);
			}
		}
	}

	private static File destinationFor(File workspace, String name, ImportOptions options) throws IOException {
		File destination = new File(workspace, name);
		if (!destination.exists()) {
			return destination;
		}
		if (options.duplicatePolicy() == ImportOptions.DuplicatePolicy.FAIL) {
			return null;
		}
		for (int i = 2; i < 10000; i++) {
			File candidate = new File(workspace, name + "-" + i);
			if (!candidate.exists()) {
				return candidate;
			}
		}
		return null;
	}

	private static void extractEntry(ZipFile zip, ZipEntry entry, File output, ImportContext context) throws IOException {
		Paths.ensureDirectory(output.getParentFile());
		InputStream in = zip.getInputStream(entry);
		boolean complete = false;
		try {
			OutputStream out = new FileOutputStream(output, false);
			try {
				context.bytes += copy(in, out, context.maxBytes - context.bytes, context.bytes);
			} finally {
				out.close();
			}
			complete = true;
		} finally {
			in.close();
			if (!complete && output.exists()) {
				output.delete();
			}
		}
	}

	private static long copy(InputStream in, OutputStream out, long remaining, long alreadyWritten) throws IOException {
		byte[] buffer = new byte[8192];
		int count;
		long written = 0L;
		while ((count = in.read(buffer)) >= 0) {
			if (count > 0) {
				if (written + count > remaining) {
					throw new IOException("ZIP uncompressed size exceeds the import limit");
				}
				out.write(buffer, 0, count);
				written += count;
			}
		}
		return written;
	}

	private static final class MetadataInfo {
		final ZipEntry entry;
		final String prefix;

		MetadataInfo(ZipEntry entry, String prefix) {
			this.entry = entry;
			this.prefix = prefix;
		}
	}

	private static final class ExportContext {
		int files;
		int directories;
		long bytes;
	}

	private static final class ImportContext {
		final long maxBytes;
		long bytes;
		int files;

		ImportContext(long maxBytes) {
			this.maxBytes = maxBytes;
		}
	}
}
