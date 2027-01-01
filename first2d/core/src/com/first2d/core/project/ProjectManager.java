/*******************************************************************************
 * FIRST2D — project lifecycle and recent-project management.
 ******************************************************************************/

package com.first2d.core.project;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.first2d.core.files.Paths;

/** Coordinates project creation, opening, recents and destructive operations. */
public class ProjectManager {

	private final File workspace;
	private final ProjectCreator creator;
	private final ProjectValidator validator;
	private final RecentProjectStore recents;
	private final Map<String, ProjectSession> openProjects = new LinkedHashMap<String, ProjectSession>();

	public ProjectManager (File workspace) throws IOException {
		this(workspace, new ProjectCreator(), new ProjectValidator());
	}

	public ProjectManager (File workspace, ProjectCreator creator, ProjectValidator validator) throws IOException {
		if (workspace == null || creator == null || validator == null) {
			throw new IllegalArgumentException("workspace, creator and validator are required");
		}
		this.workspace = workspace.getCanonicalFile();
		Paths.ensureDirectory(this.workspace);
		this.creator = creator;
		this.validator = validator;
		this.recents = new RecentProjectStore(this.workspace);
	}

	public File workspace () {
		return workspace;
	}

	public ProjectValidator validator () {
		return validator;
	}

	public ProjectSession createProject (ProjectSettings settings) throws IOException {
		File created = creator.create(settings, workspace);
		return openProject(created);
	}

	public ProjectSession openProject (File projectRoot) throws IOException {
		File root = requireInsideWorkspace(projectRoot);
		String key = key(root);
		ProjectSession existing = openProjects.get(key);
		if (existing != null) {
			existing.reload();
			recents.upsert(new RecentProject(root, existing.metadata()));
			return existing;
		}
		validator.requireValid(root);
		ProjectMetadata metadata = validator.readMetadata(root);
		File current = new File(root, ProjectMetadata.FILE_PATH);
		File legacy = new File(root, ProjectMetadata.LEGACY_FILE_PATH);
		if (!current.isFile() && legacy.isFile()) {
			validator.writeMetadata(root, metadata);
		}
		ProjectSession session = new ProjectSession(root, metadata, validator);
		openProjects.put(key, session);
		recents.upsert(new RecentProject(root, metadata));
		return session;
	}

	public boolean closeProject (File projectRoot) throws IOException {
		ProjectSession session = openProjects.remove(key(requireInsideWorkspace(projectRoot)));
		if (session == null) {
			return false;
		}
		session.close();
		return true;
	}

	public void closeAll () {
		for (ProjectSession session : openProjects.values()) {
			session.close();
		}
		openProjects.clear();
	}

	public List<ProjectSession> openProjects () {
		return new ArrayList<ProjectSession>(openProjects.values());
	}

	public List<RecentProject> recentProjects () throws IOException {
		return recents.load();
	}

	/** Renames both the directory and the display name in project metadata. */
	public ProjectSession renameProject (File projectRoot, String newName) throws IOException {
		validateNewName(newName);
		File source = requireInsideWorkspace(projectRoot);
		File destination = new File(source.getParentFile(), newName);
		if (source.equals(destination.getCanonicalFile())) {
			throw new IOException("The new project name is unchanged");
		}
		if (destination.exists()) {
			throw new IOException("Project already exists: " + destination);
		}
		ProjectMetadata original = validator.readMetadata(source);
		ProjectMetadata renamed = original.copy().name(newName).touch();
		List<ProjectIssue> issues = validator.validate(renamed);
		if (ProjectValidator.hasErrors(issues)) {
			throw new ProjectException(issues);
		}

		String oldKey = key(source);
		ProjectSession old = openProjects.remove(oldKey);
		if (old != null) {
			old.close();
		}
		boolean moved = false;
		try {
			if (!source.renameTo(destination)) {
				throw new IOException("Could not rename project directory");
			}
			moved = true;
			validator.writeMetadata(destination, renamed);
			recents.remove(source.getPath());
			ProjectSession session = openProject(destination);
			return session;
		} catch (IOException e) {
			rollbackRename(source, destination, original, moved);
			throw e;
		} catch (RuntimeException e) {
			rollbackRename(source, destination, original, moved);
			throw e;
		}
	}

	private void rollbackRename (File source, File destination, ProjectMetadata original, boolean moved) {
		try {
			if (moved && destination.exists()) {
				validator.writeMetadata(destination, original);
				if (!destination.renameTo(source)) {
					return;
				}
			}
			openProject(source);
		} catch (IOException ignored) {
			// The original exception is more useful to the caller. The project
			// directory is left in place for manual recovery if rollback fails.
		}
	}

	/** Copies a project without build caches or secrets, then writes new metadata. */
	public File duplicateProject (File projectRoot, String newName) throws IOException {
		validateNewName(newName);
		File source = requireInsideWorkspace(projectRoot);
		File destination = new File(source.getParentFile(), newName);
		if (destination.exists()) {
			throw new IOException("Project already exists: " + destination);
		}
		ProjectMetadata original = validator.readMetadata(source);
		Paths.ensureDirectory(destination.getParentFile());
		boolean complete = false;
		try {
			copyProjectTree(source, source, destination);
			ProjectMetadata copy = original.copy().name(newName).archived(false).createdAt(System.currentTimeMillis())
				.modifiedAt(System.currentTimeMillis());
			validator.writeMetadata(destination, copy);
			validator.requireValid(destination);
			complete = true;
			return destination;
		} finally {
			if (!complete) {
				Paths.deleteRecursively(destination);
			}
		}
	}

	/** Deletes a complete project directory after its metadata has been verified. */
	public void deleteProject (File projectRoot) throws IOException {
		File root = requireInsideWorkspace(projectRoot);
		if (root.equals(workspace)
			|| !new File(root, ProjectMetadata.FILE_PATH).isFile() && !new File(root, ProjectMetadata.LEGACY_FILE_PATH).isFile()) {
			throw new IOException("Refusing to delete a directory that is not a FIRST2D project");
		}
		closeProject(root);
		Paths.deleteRecursively(root);
		recents.remove(root.getPath());
	}

	public ProjectMetadata archiveProject (File projectRoot, boolean archived) throws IOException {
		File root = requireInsideWorkspace(projectRoot);
		ProjectMetadata metadata = validator.readMetadata(root).copy().archived(archived).touch();
		validator.writeMetadata(root, metadata);
		ProjectSession session = openProjects.get(key(root));
		if (session != null) {
			session.reload();
		}
		recents.upsert(new RecentProject(root, metadata));
		return metadata;
	}

	private File requireInsideWorkspace (File projectRoot) throws IOException {
		if (projectRoot == null) {
			throw new IOException("Project root is required");
		}
		File root = projectRoot.getCanonicalFile();
		if (root.equals(workspace) || !Paths.isInside(workspace, root)) {
			throw new IOException("Project must be inside the managed workspace: " + root);
		}
		return root;
	}

	private static void validateNewName (String newName) throws IOException {
		if (newName == null || newName.length() == 0 || newName.length() > ProjectSettings.MAX_NAME_LENGTH
			|| !ProjectSettings.PROJECT_NAME_PATTERN.matcher(newName).matches() || !newName.equals(newName.trim())) {
			throw new IOException("Invalid project name: " + newName);
		}
	}

	private static String key (File root) throws IOException {
		return root.getCanonicalPath();
	}

	private static void copyProjectTree (File sourceRoot, File source, File destination) throws IOException {
		if (Paths.isSymbolicLink(source)) {
			throw new IOException("Symbolic links are not duplicated: " + source);
		}
		if (shouldSkip(sourceRoot, source)) {
			return;
		}
		if (source.isDirectory()) {
			Paths.ensureDirectory(destination);
			File[] children = source.listFiles();
			if (children == null) {
				throw new IOException("Could not list project directory: " + source);
			}
			for (File child : children) {
				copyProjectTree(sourceRoot, child, new File(destination, child.getName()));
			}
			if (source.canExecute()) {
				destination.setExecutable(true, false);
			}
		} else {
			InputStream in = new FileInputStream(source);
			try {
				OutputStream out = new FileOutputStream(destination, false);
				try {
					byte[] buffer = new byte[8192];
					int count;
					while ((count = in.read(buffer)) >= 0) {
						if (count > 0) {
							out.write(buffer, 0, count);
						}
					}
				} finally {
					out.close();
				}
			} finally {
				in.close();
			}
		}
	}

	private static boolean shouldSkip (File sourceRoot, File file) throws IOException {
		String name = file.getName();
		if (file.isDirectory() && (name.equals("build") || name.equals(".gradle") || name.equals(".first2d") || name.equals(".git")
			|| name.equals("out") || name.equals("dist"))) {
			return true;
		}
		if (name.endsWith(".apk") || name.endsWith(".keystore") || name.equals("local.properties")) {
			return true;
		}
		return Paths.relative(sourceRoot, file).equals("first2d/history.log");
	}
}
