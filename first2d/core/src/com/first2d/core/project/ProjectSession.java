/*******************************************************************************
 * FIRST2D — an open project and its metadata snapshot.
 ******************************************************************************/

package com.first2d.core.project;

import java.io.File;
import java.io.IOException;

public final class ProjectSession {

	private final File root;
	private final ProjectValidator validator;
	private ProjectMetadata metadata;
	private boolean open = true;

	ProjectSession (File root, ProjectMetadata metadata, ProjectValidator validator) {
		this.root = root;
		this.metadata = metadata;
		this.validator = validator;
	}

	public File root () {
		return root;
	}

	public ProjectMetadata metadata () {
		return metadata;
	}

	public boolean isOpen () {
		return open;
	}

	public void reload () throws IOException {
		ensureOpen();
		metadata = validator.readMetadata(root);
	}

	public void close () {
		open = false;
	}

	private void ensureOpen () throws IOException {
		if (!open) {
			throw new IOException("Project is closed: " + root);
		}
	}
}
