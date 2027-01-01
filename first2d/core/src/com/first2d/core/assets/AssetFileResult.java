/*******************************************************************************
 * FIRST2D — result for one imported asset file.
 ******************************************************************************/

package com.first2d.core.assets;

public final class AssetFileResult {

	public enum Status {
		OK, DUPLICATE, MISSING_DEPENDENCY, FAILED
	}

	private final String sourcePath;
	private final String targetPath;
	private final Status status;
	private final long size;
	private final String type;
	private final String sha256;
	private final String message;

	public AssetFileResult (String sourcePath, String targetPath, Status status, long size, String type, String sha256,
		String message) {
		this.sourcePath = sourcePath;
		this.targetPath = targetPath;
		this.status = status;
		this.size = size;
		this.type = type;
		this.sha256 = sha256;
		this.message = message;
	}

	public String sourcePath () {
		return sourcePath;
	}

	public String targetPath () {
		return targetPath;
	}

	public Status status () {
		return status;
	}

	public long size () {
		return size;
	}

	public String type () {
		return type;
	}

	public String sha256 () {
		return sha256;
	}

	public String message () {
		return message;
	}

	public boolean isError () {
		return status == Status.FAILED || status == Status.MISSING_DEPENDENCY;
	}
}
