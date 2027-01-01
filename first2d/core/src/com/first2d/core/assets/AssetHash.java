/*******************************************************************************
 * FIRST2D — SHA-256 helpers for duplicate detection.
 ******************************************************************************/

package com.first2d.core.assets;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

final class AssetHash {

	private AssetHash () {
	}

	static String sha256 (File file) throws IOException {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			InputStream in = new FileInputStream(file);
			try {
				byte[] buffer = new byte[8192];
				int count;
				while ((count = in.read(buffer)) >= 0) {
					if (count > 0) {
						digest.update(buffer, 0, count);
					}
				}
			} finally {
				in.close();
			}
			return hex(digest.digest());
		} catch (NoSuchAlgorithmException e) {
			throw new IOException("SHA-256 is unavailable", e);
		}
	}

	static String sha256 (InputStream in) throws IOException {
		try {
			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			byte[] buffer = new byte[8192];
			int count;
			while ((count = in.read(buffer)) >= 0) {
				if (count > 0) {
					digest.update(buffer, 0, count);
				}
			}
			return hex(digest.digest());
		} catch (NoSuchAlgorithmException e) {
			throw new IOException("SHA-256 is unavailable", e);
		}
	}

	private static String hex (byte[] bytes) {
		StringBuilder out = new StringBuilder(bytes.length * 2);
		for (byte b : bytes) {
			out.append(Character.forDigit((b >>> 4) & 0xf, 16));
			out.append(Character.forDigit(b & 0xf, 16));
		}
		return out.toString();
	}
}
