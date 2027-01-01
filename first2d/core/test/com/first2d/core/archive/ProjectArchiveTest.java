
package com.first2d.core.archive;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.FileOutputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.first2d.core.TestSupportAccess;
import com.first2d.core.project.DirectoryTemplateSource;
import com.first2d.core.project.ProjectCreator;
import com.first2d.core.project.ProjectType;

public class ProjectArchiveTest {

	@Rule public TemporaryFolder temporary = new TemporaryFolder();

	@Test
	public void exportImportRoundTripPreservesProject () throws Exception {
		File workspace = temporary.newFolder("archive-source");
		File project = new ProjectCreator(new DirectoryTemplateSource(TestSupportAccess.templates()))
			.create(TestSupportAccess.settings("RoundTrip", ProjectType.TYPE_2D), workspace);
		File zip = new File(temporary.getRoot(), "project.zip");
		ArchiveReport exported = new ProjectArchive().exportProject(project, zip);
		assertTrue(exported.isSuccess());
		assertTrue(zip.isFile() && zip.length() > 0);

		File importedWorkspace = temporary.newFolder("archive-import");
		ArchiveReport imported = new ProjectArchive().importProject(zip, importedWorkspace);
		assertTrue(imported.errors().toString(), imported.isSuccess());
		assertTrue(new File(imported.projectRoot(), "core/src/main/java/com/example/roundtrip/MainGame.java").isFile());
		assertTrue(new File(imported.projectRoot(), "first2d/project.json").isFile());
	}

	@Test
	public void zipSlipIsRejectedBeforeExtraction () throws Exception {
		File zip = new File(temporary.getRoot(), "slip.zip");
		ZipOutputStream out = new ZipOutputStream(new FileOutputStream(zip));
		try {
			out.putNextEntry(new ZipEntry("../escape.txt"));
			out.write("bad".getBytes("UTF-8"));
			out.closeEntry();
		} finally {
			out.close();
		}
		File workspace = temporary.newFolder("slip-workspace");
		ArchiveReport report = new ProjectArchive().importProject(zip, workspace);
		assertFalse(report.isSuccess());
		assertFalse(new File(workspace.getParentFile(), "escape.txt").exists());
	}

	@Test
	public void duplicateImportCanBeRenamed () throws Exception {
		File workspace = temporary.newFolder("duplicate-workspace");
		File project = new ProjectCreator(new DirectoryTemplateSource(TestSupportAccess.templates()))
			.create(TestSupportAccess.settings("DuplicateArchive", ProjectType.TYPE_2D), workspace);
		File zip = new File(temporary.getRoot(), "duplicate.zip");
		new ProjectArchive().exportProject(project, zip);
		File importedWorkspace = temporary.newFolder("duplicate-import");
		ArchiveReport first = new ProjectArchive().importProject(zip, importedWorkspace);
		assertTrue(first.errors().toString(), first.isSuccess());
		ArchiveReport second = new ProjectArchive().importProject(zip, importedWorkspace,
			new ImportOptions().duplicatePolicy(ImportOptions.DuplicatePolicy.RENAME));
		assertTrue(second.errors().toString(), second.isSuccess());
		assertTrue(second.projectRoot().getName().endsWith("-2"));
	}
}
