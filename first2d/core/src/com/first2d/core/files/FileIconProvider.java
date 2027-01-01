/*******************************************************************************
 * FIRST2D — extension-based file icon metadata.
 ******************************************************************************/

package com.first2d.core.files;

import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Maps extensions to a stable icon kind and colour. The Android UI chooses the corresponding vector drawable; this class
 * contains no Android dependency and therefore remains testable on the JVM. */
public final class FileIconProvider {

	public enum Kind {
		JAVA, KOTLIN, MARKUP, CONFIG, SHADER, IMAGE, AUDIO, VIDEO, MODEL, FONT, DATA, ARCHIVE, UNKNOWN
	}

	public static final class Icon {
		private final Kind kind;
		private final String colour;
		private final String label;

		Icon (Kind kind, String colour, String label) {
			this.kind = kind;
			this.colour = colour;
			this.label = label;
		}

		public Kind kind () {
			return kind;
		}

		public String colour () {
			return colour;
		}

		public String label () {
			return label;
		}
	}

	private static final Map<String, Icon> ICONS;
	static {
		Map<String, Icon> icons = new HashMap<String, Icon>();
		register(icons, Kind.JAVA, "#F89820", "Java", "java");
		register(icons, Kind.KOTLIN, "#A97FFF", "Kotlin", "kt", "kts");
		register(icons, Kind.MARKUP, "#E06C75", "Markup", "xml", "html", "yaml", "yml");
		register(icons, Kind.CONFIG, "#56B6C2", "Configuration", "gradle", "properties", "ini", "cfg");
		register(icons, Kind.SHADER, "#C678DD", "Shader", "glsl", "vert", "frag", "geom", "tesc", "tese");
		register(icons, Kind.IMAGE, "#98C379", "Image", "png", "jpg", "jpeg", "webp", "bmp", "svg");
		register(icons, Kind.AUDIO, "#61AFEF", "Audio", "wav", "mp3", "ogg", "flac", "m4a");
		register(icons, Kind.VIDEO, "#E5C07B", "Video", "mp4", "webm", "mov", "mkv");
		register(icons, Kind.MODEL, "#D19A66", "3D model", "fbx", "obj", "gltf", "glb", "mtl", "blend");
		register(icons, Kind.FONT, "#BE5046", "Font", "ttf", "otf");
		register(icons, Kind.DATA, "#ABB2BF", "Data", "json", "csv", "txt", "md");
		register(icons, Kind.ARCHIVE, "#C678DD", "Archive", "zip", "jar");
		ICONS = Collections.unmodifiableMap(icons);
	}

	private FileIconProvider () {
	}

	private static void register (Map<String, Icon> icons, Kind kind, String colour, String label, String... extensions) {
		Icon icon = new Icon(kind, colour, label);
		for (String extension : extensions) {
			icons.put(extension, icon);
		}
	}

	public static Icon iconFor (String path) {
		String name = path == null ? "" : path;
		int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
		name = name.substring(slash + 1);
		int dot = name.lastIndexOf('.');
		String extension = dot > 0 && dot < name.length() - 1 ? name.substring(dot + 1).toLowerCase(Locale.US) : "";
		Icon icon = ICONS.get(extension);
		return icon == null ? new Icon(Kind.UNKNOWN, "#9AA0A6", "File") : icon;
	}

	public static Icon iconFor (FileEntry entry) {
		return iconFor(entry.path());
	}
}
