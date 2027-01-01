/*******************************************************************************
 * FIRST2D — append-only audit journal for destructive file operations.
 ******************************************************************************/
package com.first2d.core.files;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.Charset;

final class FileJournal {

	static final String PATH = "first2d/history.log";
	private static final long MAX_BYTES = 1024L * 1024L;
	private static final Charset UTF_8 = Charset.forName("UTF-8");

	private FileJournal() {
	}

	static void append(File root, String action, String path) throws IOException {
		String safeAction = action.replace('\n', ' ').replace('\r', ' ');
		String safePath = path.replace('\n', ' ').replace('\r', ' ');
		File history = new File(root, PATH);
		Paths.ensureDirectory(history.getParentFile());
		byte[] line = (System.currentTimeMillis() + " " + safeAction + " " + safePath + "\n").getBytes(UTF_8);
		if (history.exists() && history.length() > MAX_BYTES) {
			retainTail(history, MAX_BYTES - Math.min(line.length, MAX_BYTES));
		}
		FileOutputStream out = new FileOutputStream(history, true);
		try {
			out.write(line);
		} finally {
			out.close();
		}
	}

	private static void retainTail(File file, long keep) throws IOException {
		if (keep < 0L) {
			keep = 0L;
		}
		RandomAccessFile input = new RandomAccessFile(file, "r");
		byte[] tail;
		try {
			long length = input.length();
			long start = Math.max(0L, length - keep);
			tail = new byte[(int)(length - start)];
			input.seek(start);
			input.readFully(tail);
		} finally {
			input.close();
		}
		FileOutputStream out = new FileOutputStream(file, false);
		try {
			out.write(tail);
		} finally {
			out.close();
		}
	}
}
