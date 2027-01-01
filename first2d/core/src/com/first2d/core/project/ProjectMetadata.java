/*******************************************************************************
 * FIRST2D — persisted project metadata ({@code first2d/project.json}).
 *
 * <p>Serialisation is explicit rather than reflective so the on-disk format is
 * versioned, ordered and stable across libGDX releases.
 ******************************************************************************/

package com.first2d.core.project;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;

import com.badlogic.gdx.Version;
import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

/** Metadata record for one FIRST2D project. */
public final class ProjectMetadata {

	public static final int SCHEMA = 1;
	public static final String FIRST2D_VERSION = "0.1.0";
	public static final String FILE_PATH = "first2d/project.json";
	public static final String LEGACY_FILE_PATH = "project.json";

	private int schema = SCHEMA;
	private String name = "";
	private String packageName = "";
	private ProjectType type = ProjectType.TYPE_2D;
	private ProjectLanguage language = ProjectLanguage.JAVA;
	private Orientation orientation = Orientation.LANDSCAPE;
	private int width = 1280;
	private int height = 720;
	private GraphicsConfig graphics = new GraphicsConfig();
	private TargetPlatform target = TargetPlatform.ANDROID;
	private boolean archived;
	private long createdAt;
	private long modifiedAt;
	private String engineVersion = Version.VERSION;
	private String first2dVersion = FIRST2D_VERSION;

	public ProjectMetadata () {
	}

	public int schema () {
		return schema;
	}

	public ProjectMetadata schema (int schema) {
		this.schema = schema;
		return this;
	}

	public String name () {
		return name;
	}

	public ProjectMetadata name (String name) {
		this.name = name == null ? "" : name;
		return this;
	}

	public String packageName () {
		return packageName;
	}

	public ProjectMetadata packageName (String packageName) {
		this.packageName = packageName == null ? "" : packageName;
		return this;
	}

	public ProjectType type () {
		return type;
	}

	public ProjectMetadata type (ProjectType type) {
		this.type = type == null ? ProjectType.TYPE_2D : type;
		return this;
	}

	public ProjectLanguage language () {
		return language;
	}

	public ProjectMetadata language (ProjectLanguage language) {
		this.language = language == null ? ProjectLanguage.JAVA : language;
		return this;
	}

	public Orientation orientation () {
		return orientation;
	}

	public ProjectMetadata orientation (Orientation orientation) {
		this.orientation = orientation == null ? Orientation.LANDSCAPE : orientation;
		return this;
	}

	public int width () {
		return width;
	}

	public ProjectMetadata width (int width) {
		this.width = width;
		return this;
	}

	public int height () {
		return height;
	}

	public ProjectMetadata height (int height) {
		this.height = height;
		return this;
	}

	public GraphicsConfig graphics () {
		return graphics;
	}

	public ProjectMetadata graphics (GraphicsConfig graphics) {
		this.graphics = graphics == null ? new GraphicsConfig() : graphics;
		return this;
	}

	public TargetPlatform target () {
		return target;
	}

	public ProjectMetadata target (TargetPlatform target) {
		this.target = target == null ? TargetPlatform.ANDROID : target;
		return this;
	}

	public boolean archived () {
		return archived;
	}

	public ProjectMetadata archived (boolean archived) {
		this.archived = archived;
		return this;
	}

	public long createdAt () {
		return createdAt;
	}

	public ProjectMetadata createdAt (long createdAt) {
		this.createdAt = createdAt;
		return this;
	}

	public long modifiedAt () {
		return modifiedAt;
	}

	public ProjectMetadata modifiedAt (long modifiedAt) {
		this.modifiedAt = modifiedAt;
		return this;
	}

	public String engineVersion () {
		return engineVersion;
	}

	public ProjectMetadata engineVersion (String engineVersion) {
		this.engineVersion = engineVersion == null ? Version.VERSION : engineVersion;
		return this;
	}

	public String first2dVersion () {
		return first2dVersion;
	}

	public ProjectMetadata first2dVersion (String first2dVersion) {
		this.first2dVersion = first2dVersion == null ? FIRST2D_VERSION : first2dVersion;
		return this;
	}

	/** Returns an independent copy, including a deep copy of graphics settings. */
	public ProjectMetadata copy () {
		ProjectMetadata copy = new ProjectMetadata();
		copy.schema = schema;
		copy.name = name;
		copy.packageName = packageName;
		copy.type = type;
		copy.language = language;
		copy.orientation = orientation;
		copy.width = width;
		copy.height = height;
		copy.graphics = graphics == null ? null : graphics.copy();
		copy.target = target;
		copy.archived = archived;
		copy.createdAt = createdAt;
		copy.modifiedAt = modifiedAt;
		copy.engineVersion = engineVersion;
		copy.first2dVersion = first2dVersion;
		return copy;
	}

	public ProjectMetadata touch () {
		return touch(System.currentTimeMillis());
	}

	public ProjectMetadata touch (long now) {
		if (createdAt <= 0L) {
			createdAt = now;
		}
		modifiedAt = now;
		return this;
	}

	/** Serialises to standards-compliant JSON using libGDX' JsonWriter. */
	public String toJson () throws IOException {
		if (type == null || language == null || orientation == null || target == null || graphics == null) {
			throw new IOException("Cannot serialise incomplete project metadata");
		}
		StringWriter out = new StringWriter(512);
		JsonWriter writer = new JsonWriter(out);
		writer.setOutputType(JsonWriter.OutputType.json);
		try {
			writer.object();
			writer.set("schema", schema);
			writer.set("name", name);
			writer.set("package", packageName);
			writer.set("type", type.id());
			writer.set("language", language.id());
			writer.set("orientation", orientation.id());
			writer.set("width", width);
			writer.set("height", height);
			writer.object("graphics");
			writer.set("gl", graphics.gl().id());
			writer.set("samples", graphics.samples());
			writer.set("vsync", graphics.vsync());
			writer.set("continuousRendering", graphics.continuousRendering());
			writer.pop();
			writer.set("target", target.id());
			writer.set("archived", archived);
			writer.set("createdAt", createdAt);
			writer.set("modifiedAt", modifiedAt);
			writer.set("engineVersion", engineVersion);
			writer.set("first2dVersion", first2dVersion);
			writer.pop();
		} finally {
			writer.close();
		}
		return out.toString();
	}

	public static ProjectMetadata fromJson (String json) throws IOException {
		try {
			return fromJson(new JsonReader().parse(new StringReader(json)));
		} catch (IOException e) {
			throw e;
		} catch (RuntimeException e) {
			throw new IOException("Malformed project metadata: " + e.getMessage(), e);
		}
	}

	/** Parses metadata from an already parsed JSON tree. Unknown fields are ignored. */
	public static ProjectMetadata fromJson (JsonValue root) throws IOException {
		if (root == null || !root.isObject()) {
			throw new IOException("Project metadata is empty or not a JSON object");
		}
		ProjectMetadata m = new ProjectMetadata();
		m.schema = root.getInt("schema", SCHEMA);
		m.name = root.getString("name", "");
		m.packageName = root.getString("package", "");

		String typeValue = root.getString("type", null);
		if (typeValue != null) {
			ProjectType parsed = ProjectType.fromOrNull(typeValue);
			if (parsed == null) {
				throw new IOException("Unknown project type: " + typeValue);
			}
			m.type = parsed;
		}
		String languageValue = root.getString("language", null);
		if (languageValue != null) {
			ProjectLanguage parsed = ProjectLanguage.fromOrNull(languageValue);
			if (parsed == null) {
				throw new IOException("Unknown project language: " + languageValue);
			}
			m.language = parsed;
		}
		String orientationValue = root.getString("orientation", null);
		if (orientationValue != null) {
			Orientation parsed = Orientation.fromOrNull(orientationValue);
			if (parsed == null) {
				throw new IOException("Unknown screen orientation: " + orientationValue);
			}
			m.orientation = parsed;
		}
		String targetValue = root.getString("target", null);
		if (targetValue != null) {
			TargetPlatform parsed = TargetPlatform.fromOrNull(targetValue);
			if (parsed == null) {
				throw new IOException("Unknown target platform: " + targetValue);
			}
			m.target = parsed;
		}

		JsonValue graphicsValue = root.get("graphics");
		if (graphicsValue != null && !graphicsValue.isNull() && !graphicsValue.isObject()) {
			throw new IOException("Project graphics configuration must be a JSON object");
		}
		if (graphicsValue != null && graphicsValue.isObject()) {
			String glValue = graphicsValue.getString("gl", null);
			if (glValue != null) {
				GlVersion parsed = GlVersion.fromOrNull(glValue);
				if (parsed == null) {
					throw new IOException("Unknown graphics API level: " + glValue);
				}
				m.graphics.gl(parsed);
			}
			m.graphics.samples(graphicsValue.getInt("samples", GraphicsConfig.DEFAULT_SAMPLES));
			m.graphics.vsync(graphicsValue.getBoolean("vsync", true));
			m.graphics.continuousRendering(graphicsValue.getBoolean("continuousRendering", true));
		}

		m.archived = root.getBoolean("archived", false);
		m.width = root.getInt("width", 1280);
		m.height = root.getInt("height", 720);
		m.createdAt = root.getLong("createdAt", 0L);
		m.modifiedAt = root.getLong("modifiedAt", 0L);
		m.engineVersion = root.getString("engineVersion", Version.VERSION);
		m.first2dVersion = root.getString("first2dVersion", FIRST2D_VERSION);
		requireFields(root, "schema", "name", "package", "type", "language", "orientation", "width", "height", "graphics",
			"target");
		return m;
	}

	private static void requireFields (JsonValue root, String... fields) throws IOException {
		for (String field : fields) {
			JsonValue value = root.get(field);
			if (value == null || value.isNull()) {
				throw new IOException("Missing required project metadata field: " + field);
			}
		}
	}

	@Override
	public String toString () {
		return name + " (" + type.id() + ", " + packageName + ")";
	}
}
