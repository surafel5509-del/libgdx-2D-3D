/*******************************************************************************
 * FIRST2D — external dependency discovery for glTF, GLB, OBJ and MTL assets.
 ******************************************************************************/
package com.first2d.core.assets;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.RandomAccessFile;
import java.io.StringReader;
import java.net.URLDecoder;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.first2d.core.files.Paths;
import com.first2d.core.assets.AssetDependency.Kind;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

/**
 * Finds files referenced by a model without downloading anything. Target paths
 * are normalized relative to {@code assets/}; a reference that would escape
 * that directory is rejected. Missing and remote dependencies are returned as
 * unresolved records, never silently dropped.
 */
public class AssetDependencyResolver {

	private static final Charset UTF_8 = Charset.forName("UTF-8");
	private static final long MAX_JSON_CHUNK = 64L * 1024L * 1024L;

	public List<AssetDependency> resolve(File modelFile, String modelTargetPath) throws IOException {
		if (modelFile == null || !modelFile.isFile()) {
			throw new IOException("Model file does not exist: " + modelFile);
		}
		return resolve(modelFile, modelTargetPath, modelFile.getCanonicalFile().getParentFile());
	}

	/**
	 * Resolves dependencies without allowing a reference to leave the import
	 * source tree. The source root is the imported folder, or the parent folder
	 * for a single-file import.
	 */
	public List<AssetDependency> resolve(File modelFile, String modelTargetPath, File sourceRoot) throws IOException {
		if (modelFile == null || !modelFile.isFile() || sourceRoot == null) {
			throw new IOException("Model file and source root are required");
		}
		Context context = new Context(sourceRoot.getCanonicalFile());
		resolveFile(modelFile.getCanonicalFile(), Paths.normalizeRelative(modelTargetPath), context);
		return new ArrayList<AssetDependency>(context.dependencies.values());
	}

	private void resolveFile(File file, String targetPath, Context context) throws IOException {
		String extension = extension(file.getName());
		if (extension.equals("gltf")) {
			parseGltf(readText(file), file, targetPath, context);
		} else if (extension.equals("glb")) {
			parseGlb(file, targetPath, context);
		} else if (extension.equals("obj")) {
			parseObj(file, targetPath, context);
		} else if (extension.equals("mtl")) {
			parseMtl(file, targetPath, context);
		}
	}

	private void parseGltf(String json, File owner, String ownerTarget, Context context) throws IOException {
		JsonValue root;
		try {
			root = new JsonReader().parse(new StringReader(json));
		} catch (RuntimeException e) {
			throw new IOException("Invalid glTF JSON in " + owner + ": " + e.getMessage(), e);
		}
		if (root == null || !root.isObject()) {
			throw new IOException("glTF root is not a JSON object: " + owner);
		}
		addJsonArray(root.get("buffers"), Kind.BUFFER, owner, ownerTarget, context);
		addJsonArray(root.get("images"), Kind.IMAGE, owner, ownerTarget, context);
	}

	private void addJsonArray(JsonValue array, Kind kind, File owner, String ownerTarget, Context context)
			throws IOException {
		if (array == null || !array.isArray()) {
			return;
		}
		for (JsonValue item = array.child; item != null; item = item.next) {
			if (!item.isObject()) {
				continue;
			}
			String uri = item.getString("uri", null);
			if (uri != null) {
				addReference(owner, ownerTarget, uri, kind, context);
			}
		}
	}

	private void parseGlb(File file, String targetPath, Context context) throws IOException {
		RandomAccessFile input = new RandomAccessFile(file, "r");
		try {
			if (input.length() < 12L) {
				throw new IOException("GLB file is shorter than its header: " + file);
			}
			input.seek(0L);
			if (input.readUnsignedByte() != 'g' || input.readUnsignedByte() != 'l'
					|| input.readUnsignedByte() != 'T' || input.readUnsignedByte() != 'F') {
				throw new IOException("Invalid GLB magic: " + file);
			}
			long version = readLittleInt(input);
			long declaredLength = readLittleInt(input);
			if (version != 2L) {
				throw new IOException("Unsupported GLB version " + version + ": " + file);
			}
			if (declaredLength < 12L || declaredLength > input.length()) {
				throw new IOException("Invalid GLB declared length: " + file);
			}
			long offset = 12L;
			boolean foundJson = false;
			while (offset + 8L <= declaredLength) {
				input.seek(offset);
				long chunkLength = readLittleInt(input);
				long chunkType = readLittleInt(input);
				if (chunkLength < 0L || offset + 8L + chunkLength > declaredLength) {
					throw new IOException("Invalid GLB chunk bounds: " + file);
				}
				if (chunkType == 0x4e4f534aL) { // JSON
					if (foundJson || chunkLength > MAX_JSON_CHUNK || chunkLength > Integer.MAX_VALUE) {
						throw new IOException("Invalid or duplicate GLB JSON chunk: " + file);
					}
					byte[] bytes = new byte[(int)chunkLength];
					input.readFully(bytes);
					parseGltf(new String(bytes, UTF_8), file, targetPath, context);
					foundJson = true;
				}
				offset += 8L + chunkLength;
			}
			if (!foundJson) {
				throw new IOException("GLB has no JSON chunk: " + file);
			}
		} finally {
			input.close();
		}
	}

	private static long readLittleInt(RandomAccessFile input) throws IOException {
		long b0 = input.readUnsignedByte();
		long b1 = input.readUnsignedByte();
		long b2 = input.readUnsignedByte();
		long b3 = input.readUnsignedByte();
		return b0 | (b1 << 8) | (b2 << 16) | (b3 << 24);
	}

	private void parseObj(File file, String targetPath, Context context) throws IOException {
		BufferedReader reader = reader(file);
		try {
			String line;
			while ((line = reader.readLine()) != null) {
				List<String> tokens = tokenize(line);
				if (tokens.size() < 2) {
					continue;
				}
				String keyword = tokens.get(0);
				if (keyword.equals("mtllib")) {
					for (int i = 1; i < tokens.size(); i++) {
						addReference(file, targetPath, tokens.get(i), Kind.MATERIAL, context);
					}
				} else if (isTextureKeyword(keyword)) {
					addReference(file, targetPath, tokens.get(tokens.size() - 1), Kind.IMAGE, context);
				}
			}
		} finally {
			reader.close();
		}
	}

	private void parseMtl(File file, String targetPath, Context context) throws IOException {
		BufferedReader reader = reader(file);
		try {
			String line;
			while ((line = reader.readLine()) != null) {
				List<String> tokens = tokenize(line);
				if (tokens.size() < 2 || !isTextureKeyword(tokens.get(0))) {
					continue;
				}
				addReference(file, targetPath, tokens.get(tokens.size() - 1), Kind.IMAGE, context);
			}
		} finally {
			reader.close();
		}
	}

	private static boolean isTextureKeyword(String keyword) {
		return keyword.equals("map_Kd") || keyword.equals("map_Ka") || keyword.equals("map_Ks")
				|| keyword.equals("map_Bump") || keyword.equals("bump") || keyword.equals("map_d")
				|| keyword.equals("map_Ns") || keyword.equals("map_Pr") || keyword.equals("map_Pm")
				|| keyword.equals("map_Ke") || keyword.equals("map_refl");
	}

	private void addReference(File owner, String ownerTarget, String reference, Kind kind, Context context)
			throws IOException {
		if (reference == null) {
			return;
		}
		reference = reference.trim();
		if (reference.length() == 0 || reference.startsWith("data:")) {
			return;
		}
		if (reference.matches("^[A-Za-z][A-Za-z0-9+.-]*:.*")) {
			context.dependencies.put(reference, new AssetDependency(kind, reference, null, "", true,
					"Remote/external URI was not downloaded; import this dependency locally"));
			return;
		}
		String decoded;
		try {
			// Preserve literal '+' characters in file names while decoding %XX.
			decoded = URLDecoder.decode(reference.replace("+", "%2B"), "UTF-8");
		} catch (Exception e) {
			context.dependencies.put(reference, new AssetDependency(kind, reference, null, "", true,
					"Invalid percent-encoding in dependency URI"));
			return;
		}
		if (decoded.indexOf('\0') >= 0 || decoded.startsWith("/") || decoded.indexOf('\\') >= 0
				|| decoded.matches("^[A-Za-z]:.*")) {
			context.dependencies.put(reference, new AssetDependency(kind, reference, null, "", true,
					"Unsafe dependency path"));
			return;
		}
		final String target;
		try {
			target = dependencyTarget(ownerTarget, decoded);
		} catch (IOException e) {
			context.dependencies.put(reference, new AssetDependency(kind, reference, null, "", true, e.getMessage()));
			return;
		}
		File source = new File(owner.getParentFile(), decoded).getCanonicalFile();
		String error = null;
		try {
			if (!Paths.isInside(context.sourceRoot, source)) {
				error = "Dependency escapes the import source directory: " + decoded;
			} else {
				try {
					rejectSymbolicLinks(owner, decoded);
				} catch (IOException e) {
					error = e.getMessage();
				}
				if (error == null && !source.isFile()) {
					error = "Referenced file is missing: " + decoded;
				}
			}
		} catch (IOException e) {
			error = "Could not validate dependency path: " + e.getMessage();
		}
		AssetDependency dependency = new AssetDependency(kind, reference, error == null ? source : null, target, true,
				error);
		AssetDependency previous = context.dependencies.get(target);
		if (previous == null || previous.sourceFile() == null && dependency.sourceFile() != null) {
			context.dependencies.put(target, dependency);
		}
		if (dependency.isResolved() && isContainer(dependency.sourceFile())) {
			String visitKey = dependency.sourceFile().getPath() + "@" + target;
			if (context.visiting.add(visitKey)) {
				try {
					resolveFile(dependency.sourceFile(), target, context);
				} finally {
					context.visiting.remove(visitKey);
				}
			}
		}
	}

	private static boolean isContainer(File file) {
		String extension = extension(file.getName());
		return extension.equals("mtl") || extension.equals("obj") || extension.equals("gltf") || extension.equals("glb");
	}

	/** Checks each lexical path component before canonicalization can hide a link. */
	private static void rejectSymbolicLinks(File owner, String reference) throws IOException {
		File current = owner.getParentFile();
		for (String segment : reference.split("/")) {
			if (segment.length() == 0 || segment.equals(".")) {
				continue;
			}
			if (segment.equals("..")) {
				current = current == null ? null : current.getParentFile();
				if (current == null) {
					return;
				}
				continue;
			}
			current = new File(current, segment);
			if (!current.getCanonicalFile().equals(current.getAbsoluteFile())) {
				throw new IOException("Symbolic links are not imported: " + reference);
			}
		}
	}

	private static String dependencyTarget(String ownerTarget, String reference) throws IOException {
		int slash = ownerTarget.lastIndexOf('/');
		String parent = slash < 0 ? "" : ownerTarget.substring(0, slash);
		String combined = parent.length() == 0 ? reference : parent + "/" + reference;
		List<String> segments = new ArrayList<String>();
		for (String segment : combined.split("/")) {
			if (segment.length() == 0 || segment.equals(".")) {
				continue;
			}
			if (segment.equals("..")) {
				if (segments.isEmpty()) {
					throw new IOException("Dependency escapes the assets directory: " + reference);
				}
				segments.remove(segments.size() - 1);
			} else {
				if (segment.indexOf(':') >= 0 || segment.indexOf('\0') >= 0) {
					throw new IOException("Unsafe dependency path: " + reference);
				}
				segments.add(segment);
			}
		}
		if (segments.isEmpty()) {
			throw new IOException("Dependency does not name a file: " + reference);
		}
		StringBuilder out = new StringBuilder();
		for (String segment : segments) {
			if (out.length() > 0) {
				out.append('/');
			}
			out.append(segment);
		}
		return out.toString();
	}

	private static BufferedReader reader(File file) throws IOException {
		return new BufferedReader(new InputStreamReader(new FileInputStream(file), UTF_8));
	}

	private static String readText(File file) throws IOException {
		StringBuilder out = new StringBuilder();
		BufferedReader reader = reader(file);
		try {
			String line;
			while ((line = reader.readLine()) != null) {
				out.append(line).append('\n');
			}
		} finally {
			reader.close();
		}
		return out.toString();
	}

	private static List<String> tokenize(String line) {
		List<String> tokens = new ArrayList<String>();
		StringBuilder token = new StringBuilder();
		char quote = 0;
		for (int i = 0; i < line.length(); i++) {
			char c = line.charAt(i);
			if (quote != 0) {
				if (c == quote) {
					quote = 0;
				} else {
					token.append(c);
				}
			} else if (c == '\'' || c == '"') {
				quote = c;
			} else if (Character.isWhitespace(c)) {
				if (token.length() > 0) {
					tokens.add(token.toString());
					token.setLength(0);
				}
			} else {
				token.append(c);
			}
		}
		if (token.length() > 0) {
			tokens.add(token.toString());
		}
		return tokens;
	}

	private static String extension(String name) {
		int dot = name.lastIndexOf('.');
		return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.US);
	}

	private static final class Context {
		final File sourceRoot;
		final Map<String, AssetDependency> dependencies = new LinkedHashMap<String, AssetDependency>();
		final Set<String> visiting = new HashSet<String>();

		Context(File sourceRoot) {
			this.sourceRoot = sourceRoot;
		}
	}
}
