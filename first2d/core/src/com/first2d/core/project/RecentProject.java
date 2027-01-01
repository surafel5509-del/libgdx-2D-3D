/*******************************************************************************
 * FIRST2D — one recent-project index entry.
 ******************************************************************************/

package com.first2d.core.project;

import java.io.File;
import java.io.IOException;

public final class RecentProject {

	private final String path;
	private final String name;
	private final ProjectType type;
	private final long modifiedAt;
	private final boolean archived;

	public RecentProject (String path, String name, ProjectType type, long modifiedAt, boolean archived) {
		this.path = path;
		this.name = name;
		this.type = type;
		this.modifiedAt = modifiedAt;
		this.archived = archived;
	}

	public RecentProject (File projectRoot, ProjectMetadata metadata) throws IOException {
		this(projectRoot.getCanonicalPath(), metadata.name(), metadata.type(), metadata.modifiedAt(), metadata.archived());
	}

	public String path () {
		return path;
	}

	public String name () {
		return name;
	}

	public ProjectType type () {
		return type;
	}

	public long modifiedAt () {
		return modifiedAt;
	}

	public boolean archived () {
		return archived;
	}
}
