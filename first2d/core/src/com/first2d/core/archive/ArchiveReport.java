/*******************************************************************************
 * FIRST2D — result of a ZIP export or import.
 ******************************************************************************/

package com.first2d.core.archive;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ArchiveReport {

	private final File archive;
	private final File projectRoot;
	private final int fileCount;
	private final long byteCount;
	private final List<String> errors = new ArrayList<String>();
	private final List<String> warnings = new ArrayList<String>();

	public ArchiveReport (File archive, File projectRoot, int fileCount, long byteCount) {
		this.archive = archive;
		this.projectRoot = projectRoot;
		this.fileCount = fileCount;
		this.byteCount = byteCount;
	}

	public File archive () {
		return archive;
	}

	public File projectRoot () {
		return projectRoot;
	}

	public int fileCount () {
		return fileCount;
	}

	public long byteCount () {
		return byteCount;
	}

	public List<String> errors () {
		return Collections.unmodifiableList(errors);
	}

	public List<String> warnings () {
		return Collections.unmodifiableList(warnings);
	}

	public void addError (String error) {
		errors.add(error);
	}

	public void addWarning (String warning) {
		warnings.add(warning);
	}

	public boolean isSuccess () {
		return errors.isEmpty();
	}
}
