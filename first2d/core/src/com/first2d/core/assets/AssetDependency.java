/*******************************************************************************
 * FIRST2D — an external asset referenced by an imported model.
 ******************************************************************************/

package com.first2d.core.assets;

import java.io.File;

/** A resolved (or unresolved) dependency and its destination inside assets/. */
public final class AssetDependency {

	public enum Kind {
		BUFFER, IMAGE, MATERIAL, OTHER
	}

	private final Kind kind;
	private final String reference;
	private final File sourceFile;
	private final String targetPath;
	private final boolean required;
	private final String error;

	public AssetDependency (Kind kind, String reference, File sourceFile, String targetPath, boolean required, String error) {
		this.kind = kind;
		this.reference = reference;
		this.sourceFile = sourceFile;
		this.targetPath = targetPath;
		this.required = required;
		this.error = error;
	}

	public Kind kind () {
		return kind;
	}

	public String reference () {
		return reference;
	}

	public File sourceFile () {
		return sourceFile;
	}

	/** Path relative to the project's assets directory, or empty when unresolved. */
	public String targetPath () {
		return targetPath;
	}

	public boolean required () {
		return required;
	}

	public boolean isResolved () {
		return sourceFile != null && sourceFile.isFile() && error == null;
	}

	public String error () {
		return error;
	}

	@Override
	public String toString () {
		return reference + " -> " + targetPath + (error == null ? "" : " (" + error + ")");
	}
}
