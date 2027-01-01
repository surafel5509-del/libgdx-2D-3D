
package com.first2d.core.files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;
import java.io.IOException;
import java.util.List;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class FileOperationsTest {

	@Rule public TemporaryFolder temporary = new TemporaryFolder();

	@Test
	public void fileLifecycleAndSearchWork () throws Exception {
		FileOperations files = new FileOperations(temporary.newFolder("project"));
		files.createDirectory("src/main");
		files.createFile("src/main/Main.java");
		files.writeText("src/main/Main.java", "class Main {}");
		files.copy("src/main/Main.java", "src/main/Copy.java");
		files.duplicate("src/main/Main.java");
		files.rename("src/main/Copy.java", "src/main/Renamed.java", false);
		assertTrue(files.exists("src/main/Renamed.java"));
		assertTrue(files.exists("src/main/Main-copy.java"));
		List<FileEntry> hits = files.search("main", 10);
		assertTrue(hits.size() >= 2);
		files.delete("src/main/Renamed.java", false);
		assertFalse(files.exists("src/main/Renamed.java"));
	}

	@Test
	public void protectedMetadataRequiresForce () throws Exception {
		FileOperations files = new FileOperations(temporary.newFolder("protected"));
		files.createFile("first2d/project.json");
		try {
			files.delete("first2d/project.json", false);
			fail("Protected metadata must require confirmation");
		} catch (IOException expected) {
			assertTrue(files.exists("first2d/project.json"));
		}
		files.delete("first2d/project.json", true);
		assertFalse(files.exists("first2d/project.json"));
	}

	@Test
	public void traversalIsRejected () throws Exception {
		FileOperations files = new FileOperations(temporary.newFolder("safe"));
		try {
			files.writeText("../outside.txt", "bad");
			fail("Parent traversal must be rejected");
		} catch (IOException expected) {
			assertFalse(new File(files.root().getParentFile(), "outside.txt").exists());
		}
	}

	@Test
	public void duplicateNameIsUnique () throws Exception {
		FileOperations files = new FileOperations(temporary.newFolder("duplicates"));
		files.createFile("a.txt");
		files.duplicate("a.txt");
		files.duplicate("a.txt");
		assertTrue(files.exists("a-copy.txt"));
		assertTrue(files.exists("a-copy-2.txt"));
		int rootFiles = 0;
		for (FileEntry entry : files.list("")) {
			if (!entry.isDirectory()) {
				rootFiles++;
			}
		}
		// The first2d directory is the audit journal, not a duplicate asset.
		assertEquals(3, rootFiles);
	}
}
