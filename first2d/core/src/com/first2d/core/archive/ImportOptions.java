/*******************************************************************************
 * FIRST2D — limits and duplicate policy for project archive import.
 ******************************************************************************/

package com.first2d.core.archive;

public final class ImportOptions {

	public enum DuplicatePolicy {
		FAIL, RENAME
	}

	private long maxUncompressedBytes = ZipSlipGuard.DEFAULT_MAX_UNCOMPRESSED_BYTES;
	private int maxEntries = ZipSlipGuard.DEFAULT_MAX_ENTRIES;
	private DuplicatePolicy duplicatePolicy = DuplicatePolicy.FAIL;

	public long maxUncompressedBytes () {
		return maxUncompressedBytes;
	}

	public ImportOptions maxUncompressedBytes (long maxUncompressedBytes) {
		if (maxUncompressedBytes <= 0L) {
			throw new IllegalArgumentException("maxUncompressedBytes must be positive");
		}
		this.maxUncompressedBytes = maxUncompressedBytes;
		return this;
	}

	public int maxEntries () {
		return maxEntries;
	}

	public ImportOptions maxEntries (int maxEntries) {
		if (maxEntries <= 0) {
			throw new IllegalArgumentException("maxEntries must be positive");
		}
		this.maxEntries = maxEntries;
		return this;
	}

	public DuplicatePolicy duplicatePolicy () {
		return duplicatePolicy;
	}

	public ImportOptions duplicatePolicy (DuplicatePolicy duplicatePolicy) {
		this.duplicatePolicy = duplicatePolicy == null ? DuplicatePolicy.FAIL : duplicatePolicy;
		return this;
	}
}
