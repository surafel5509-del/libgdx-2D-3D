/*******************************************************************************
 * FIRST2D — persistent recent-project index.
 ******************************************************************************/

package com.first2d.core.project;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

/** Stores a bounded, newest-first index at {@code .first2d/recents.json}. */
public final class RecentProjectStore {

	public static final int MAX_ENTRIES = 12;
	private static final Charset UTF_8 = Charset.forName("UTF-8");
	private final File file;

	public RecentProjectStore (File workspace) {
		this.file = new File(workspace, ".first2d/recents.json");
	}

	public File file () {
		return file;
	}

	public List<RecentProject> load () throws IOException {
		List<RecentProject> result = new ArrayList<RecentProject>();
		if (!file.isFile()) {
			return result;
		}
		FileInputStream in = new FileInputStream(file);
		try {
			java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
			byte[] buffer = new byte[8192];
			int count;
			while ((count = in.read(buffer)) >= 0) {
				if (count > 0) {
					out.write(buffer, 0, count);
				}
			}
			JsonValue root = new JsonReader().parse(new StringReader(new String(out.toByteArray(), UTF_8)));
			JsonValue projects = root != null && root.isObject() ? root.get("projects") : root;
			if (projects == null || !projects.isArray()) {
				throw new IOException("Recent-project index has no projects array");
			}
			for (JsonValue item = projects.child; item != null; item = item.next) {
				String path = item.getString("path", "");
				if (path.length() == 0) {
					continue;
				}
				ProjectType type = ProjectType.fromOrNull(item.getString("type", "2D"));
				if (type == null) {
					throw new IOException("Recent-project index contains an unknown project type");
				}
				result.add(new RecentProject(path, item.getString("name", new File(path).getName()), type,
					item.getLong("modifiedAt", 0L), item.getBoolean("archived", false)));
			}
		} finally {
			in.close();
		}
		Collections.sort(result, new Comparator<RecentProject>() {
			@Override
			public int compare (RecentProject a, RecentProject b) {
				return Long.compare(b.modifiedAt(), a.modifiedAt());
			}
		});
		return result;
	}

	public void save (List<RecentProject> projects) throws IOException {
		List<RecentProject> sorted = new ArrayList<RecentProject>(projects);
		Collections.sort(sorted, new Comparator<RecentProject>() {
			@Override
			public int compare (RecentProject a, RecentProject b) {
				return Long.compare(b.modifiedAt(), a.modifiedAt());
			}
		});
		if (sorted.size() > MAX_ENTRIES) {
			sorted = new ArrayList<RecentProject>(sorted.subList(0, MAX_ENTRIES));
		}
		StringWriter out = new StringWriter();
		JsonWriter writer = new JsonWriter(out);
		writer.setOutputType(JsonWriter.OutputType.json);
		try {
			writer.object();
			writer.set("version", 1);
			writer.array("projects");
			for (RecentProject project : sorted) {
				writer.object();
				writer.set("path", project.path());
				writer.set("name", project.name());
				writer.set("type", project.type().id());
				writer.set("modifiedAt", project.modifiedAt());
				writer.set("archived", project.archived());
				writer.pop();
			}
			writer.pop();
			writer.pop();
		} finally {
			writer.close();
		}
		writeAtomically(out.toString());
	}

	public void upsert (RecentProject project) throws IOException {
		List<RecentProject> projects = load();
		String canonical;
		try {
			canonical = new File(project.path()).getCanonicalPath();
		} catch (IOException e) {
			throw e;
		}
		for (int i = projects.size() - 1; i >= 0; i--) {
			try {
				if (new File(projects.get(i).path()).getCanonicalPath().equals(canonical)) {
					projects.remove(i);
				}
			} catch (IOException e) {
				// An unreachable old path is removed from the index, not allowed to
				// prevent a valid project from being opened.
				projects.remove(i);
			}
		}
		projects.add(0, project);
		save(projects);
	}

	public void remove (String path) throws IOException {
		List<RecentProject> projects = load();
		String canonical = new File(path).getCanonicalPath();
		for (int i = projects.size() - 1; i >= 0; i--) {
			if (new File(projects.get(i).path()).getCanonicalPath().equals(canonical)) {
				projects.remove(i);
			}
		}
		save(projects);
	}

	private void writeAtomically (String json) throws IOException {
		File parent = file.getParentFile();
		if (!parent.isDirectory() && !parent.mkdirs() && !parent.isDirectory()) {
			throw new IOException("Could not create recent-project directory: " + parent);
		}
		File temporary = new File(file.getPath() + ".tmp");
		FileOutputStream out = new FileOutputStream(temporary, false);
		try {
			out.write(json.getBytes(UTF_8));
		} finally {
			out.close();
		}
		File backup = new File(file.getPath() + ".bak");
		if (backup.exists() && !backup.delete()) {
			throw new IOException("Could not remove old recent-project backup");
		}
		if (file.exists() && !file.renameTo(backup)) {
			temporary.delete();
			throw new IOException("Could not back up recent-project index");
		}
		if (!temporary.renameTo(file)) {
			if (backup.exists()) {
				backup.renameTo(file);
			}
			throw new IOException("Could not replace recent-project index");
		}
		if (backup.exists()) {
			backup.delete();
		}
	}
}
