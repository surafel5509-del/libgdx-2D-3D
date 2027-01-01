/*******************************************************************************
 * FIRST2D — aggregate result of a file/folder import.
 ******************************************************************************/

package com.first2d.core.assets;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class AssetImportResult {

	private final List<AssetFileResult> files = new ArrayList<AssetFileResult>();
	private final List<AssetDependency> missingDependencies = new ArrayList<AssetDependency>();
	private final List<String> warnings = new ArrayList<String>();
	private boolean partial;

	public void add (AssetFileResult result) {
		files.add(result);
		if (result.status() == AssetFileResult.Status.MISSING_DEPENDENCY) {
			partial = true;
		}
	}

	public void addMissing (AssetDependency dependency) {
		missingDependencies.add(dependency);
		partial = true;
	}

	public void addWarning (String warning) {
		warnings.add(warning);
	}

	public void setPartial (boolean partial) {
		this.partial = partial;
	}

	public List<AssetFileResult> files () {
		return Collections.unmodifiableList(files);
	}

	public List<AssetDependency> missingDependencies () {
		return Collections.unmodifiableList(missingDependencies);
	}

	public List<String> warnings () {
		return Collections.unmodifiableList(warnings);
	}

	/** True only when every required file/dependency was imported or already present. */
	public boolean isSuccess () {
		if (partial) {
			return false;
		}
		for (AssetFileResult file : files) {
			if (file.status() == AssetFileResult.Status.FAILED) {
				return false;
			}
		}
		return true;
	}

	public boolean isPartial () {
		return partial;
	}

	public int errorCount () {
		int count = missingDependencies.size();
		for (AssetFileResult file : files) {
			if (file.status() == AssetFileResult.Status.FAILED) {
				count++;
			}
		}
		return count;
	}
}
