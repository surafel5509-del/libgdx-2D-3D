/*******************************************************************************
 * FIRST2D — dependency-aware asset import into a project's assets directory.
 ******************************************************************************/
package com.first2d.core.assets;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import com.first2d.core.files.Paths;
import com.first2d.core.assets.AssetDependency.Kind;

/**
 * Copies files into {@code assets/} and resolves model dependencies. A partial
 * result is returned when a required dependency is missing; the caller must
 * show that result instead of treating the import as complete.
 */
public class AssetImporter {

	private final AssetDependencyResolver resolver;

	public AssetImporter() {
		this(new AssetDependencyResolver());
	}

	public AssetImporter(AssetDependencyResolver resolver) {
		if (resolver == null) {
			throw new IllegalArgumentException("resolver is required");
		}
		this.resolver = resolver;
	}

	public AssetImportResult importFile(File projectRoot, File source, String targetDirectory) throws IOException {
		return importFiles(projectRoot, Collections.singletonList(source), targetDirectory);
	}

	public AssetImportResult importFolder(File projectRoot, File sourceFolder, String targetDirectory) throws IOException {
		return importFiles(projectRoot, Collections.singletonList(sourceFolder), targetDirectory);
	}

	public AssetImportResult importFiles(File projectRoot, List<File> sources, String targetDirectory) throws IOException {
		if (projectRoot == null || sources == null) {
			throw new IllegalArgumentException("projectRoot and sources are required");
		}
		File assetsRoot = new File(projectRoot, "assets").getCanonicalFile();
		Paths.ensureDirectory(assetsRoot);
		String base = targetDirectory == null || targetDirectory.trim().length() == 0 ? ""
				: Paths.normalizeRelative(targetDirectory.trim());
		AssetImportResult result = new AssetImportResult();
		Set<String> plannedTargets = new HashSet<String>();
		for (File source : sources) {
			if (source == null) {
				result.add(failed("null", base, "No source file was supplied"));
				continue;
			}
			try {
				if (source.isDirectory()) {
					File sourceRoot = source.getCanonicalFile();
					List<SourceAsset> children = new ArrayList<SourceAsset>();
					collect(sourceRoot, sourceRoot, children);
					for (SourceAsset child : children) {
						importOne(projectRoot, assetsRoot, child, base, plannedTargets, result);
					}
				} else if (source.isFile()) {
					File sourceRoot = source.getCanonicalFile().getParentFile();
					importOne(projectRoot, assetsRoot,
							new SourceAsset(source.getCanonicalFile(), source.getName(), sourceRoot), base, plannedTargets,
							result);
				} else {
					result.add(failed(source.getPath(), base, "Source does not exist: " + source));
				}
			} catch (IOException e) {
				result.add(failed(source.getPath(), base, e.getMessage()));
			}
		}
		return result;
	}

	/** Imports one content stream through a temporary file, then removes it. */
	public AssetImportResult importStream(File projectRoot, String fileName, InputStream input, String targetDirectory)
			throws IOException {
		if (input == null) {
			throw new IllegalArgumentException("input is required");
		}
		String safeName = Paths.normalizeRelative(fileName);
		if (safeName.indexOf('/') >= 0) {
			throw new IOException("Stream import requires a single file name");
		}
		File temporaryDirectory = new File(projectRoot, ".first2d/import-" + UUID.randomUUID().toString());
		Paths.ensureDirectory(temporaryDirectory);
		try {
			File temporary = new File(temporaryDirectory, safeName);
			OutputStream out = new FileOutputStream(temporary, false);
			try {
				copy(input, out);
			} finally {
				out.close();
			}
			return importFile(projectRoot, temporary, targetDirectory);
		} finally {
			Paths.deleteRecursively(temporaryDirectory);
		}
	}

	private void importOne(File projectRoot, File assetsRoot, SourceAsset source, String base, Set<String> plannedTargets,
			AssetImportResult result) throws IOException {
		String target = join(base, source.relativePath);
		final String normalizedTarget;
		try {
			normalizedTarget = Paths.normalizeRelative(target);
		} catch (IOException e) {
			result.add(failed(source.file.getPath(), target, e.getMessage()));
			return;
		}
		if (!plannedTargets.add(normalizedTarget)) {
			result.add(failed(source.file.getPath(), normalizedTarget, "Another imported file has the same target path"));
			return;
		}
		File destination = Paths.resolve(assetsRoot, normalizedTarget);
		CopyOutcome copied;
		try {
			copied = copyIfNeeded(source.file, destination);
		} catch (IOException e) {
			result.add(failed(source.file.getPath(), normalizedTarget, e.getMessage()));
			return;
		}
		String type = extension(source.file.getName());
		if (type.length() == 0) {
			type = "unknown";
		}
		if (type.equals("fbx") || type.equals("blend")) {
			result.addWarning(type.toUpperCase(Locale.US) + " was copied as data; no runtime importer is implemented");
		}
		if (copied.status == AssetFileResult.Status.FAILED) {
			result.add(new AssetFileResult(source.file.getPath(), normalizedTarget, copied.status, copied.size, type,
					copied.hash, copied.message));
			return;
		}

		List<AssetDependency> dependencies = Collections.emptyList();
		if (isModel(source.file.getName())) {
			try {
				dependencies = resolver.resolve(source.file, normalizedTarget, source.sourceRoot);
			} catch (IOException e) {
				result.setPartial(true);
				result.add(new AssetFileResult(source.file.getPath(), normalizedTarget,
						AssetFileResult.Status.MISSING_DEPENDENCY, copied.size, type, copied.hash,
						"Could not read model dependencies: " + e.getMessage()));
				return;
			}
		}

		boolean missing = false;
		for (AssetDependency dependency : dependencies) {
			if (!dependency.isResolved()) {
				result.addMissing(dependency);
				missing = true;
				continue;
			}
			try {
				File dependencyDestination = Paths.resolve(assetsRoot, dependency.targetPath());
				CopyOutcome dependencyCopy = copyIfNeeded(dependency.sourceFile(), dependencyDestination);
				String dependencyType = extension(dependency.sourceFile().getName());
				result.add(new AssetFileResult(dependency.sourceFile().getPath(), dependency.targetPath(),
						dependencyCopy.status, dependencyCopy.size, dependencyType.length() == 0 ? "unknown" : dependencyType,
						dependencyCopy.hash, dependencyCopy.message));
				if (dependencyCopy.status == AssetFileResult.Status.FAILED) {
					result.setPartial(true);
				}
			} catch (IOException e) {
				result.addMissing(new AssetDependency(dependency.kind(), dependency.reference(), null,
						dependency.targetPath(), true, e.getMessage()));
				missing = true;
			}
		}
		AssetFileResult.Status status = missing ? AssetFileResult.Status.MISSING_DEPENDENCY : copied.status;
		String message = copied.message;
		if (missing) {
			message = (message == null ? "" : message + "; ") + "One or more required dependencies are missing";
		}
		result.add(new AssetFileResult(source.file.getPath(), normalizedTarget, status, copied.size, type, copied.hash,
				message));
	}

	private static CopyOutcome copyIfNeeded(File source, File destination) throws IOException {
		if (destination.isDirectory()) {
			return new CopyOutcome(AssetFileResult.Status.FAILED, 0L, "", "Destination is a directory");
		}
		String sourceHash = AssetHash.sha256(source);
		if (destination.isFile()) {
			String destinationHash = AssetHash.sha256(destination);
			if (sourceHash.equals(destinationHash)) {
				return new CopyOutcome(AssetFileResult.Status.DUPLICATE, destination.length(), destinationHash,
						"Identical file already exists");
			}
			return new CopyOutcome(AssetFileResult.Status.FAILED, destination.length(), destinationHash,
					"A different file already exists at this path");
		}
		if (destination.exists()) {
			return new CopyOutcome(AssetFileResult.Status.FAILED, destination.length(), "", "Destination already exists");
		}
		Paths.ensureDirectory(destination.getParentFile());
		boolean complete = false;
		try {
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
			complete = true;
			return new CopyOutcome(AssetFileResult.Status.OK, destination.length(), sourceHash, "Imported");
		} finally {
			if (!complete && destination.exists()) {
				destination.delete();
			}
		}
	}

	private static void collect(File root, File file, List<SourceAsset> out) throws IOException {
		if (Paths.isSymbolicLink(file)) {
			throw new IOException("Symbolic links are not imported: " + file);
		}
		if (file.isDirectory()) {
			File[] children = file.listFiles();
			if (children == null) {
				throw new IOException("Could not list import folder: " + file);
			}
			for (File child : children) {
				collect(root, child, out);
			}
		} else if (file.isFile()) {
			out.add(new SourceAsset(file.getCanonicalFile(), Paths.relative(root, file), root));
		}
	}

	private static boolean isModel(String name) {
		String extension = extension(name);
		return extension.equals("gltf") || extension.equals("glb") || extension.equals("obj") || extension.equals("mtl");
	}

	private static String extension(String name) {
		int dot = name.lastIndexOf('.');
		return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.US);
	}

	private static String join(String base, String relative) {
		return base.length() == 0 ? relative : base + "/" + relative;
	}

	private static AssetFileResult failed(String source, String target, String message) {
		return new AssetFileResult(source, target, AssetFileResult.Status.FAILED, 0L, "unknown", "", message);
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

	private static final class SourceAsset {
		final File file;
		final String relativePath;
		final File sourceRoot;

		SourceAsset(File file, String relativePath, File sourceRoot) {
			this.file = file;
			this.relativePath = relativePath;
			this.sourceRoot = sourceRoot;
		}
	}

	private static final class CopyOutcome {
		final AssetFileResult.Status status;
		final long size;
		final String hash;
		final String message;

		CopyOutcome(AssetFileResult.Status status, long size, String hash, String message) {
			this.status = status;
			this.size = size;
			this.hash = hash;
			this.message = message;
		}
	}
}
