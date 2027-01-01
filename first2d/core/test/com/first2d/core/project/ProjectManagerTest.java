
package com.first2d.core.project;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.File;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.first2d.core.TestSupportAccess;

public class ProjectManagerTest {

	@Rule public TemporaryFolder temporary = new TemporaryFolder();

	@Test
	public void createOpenRenameDuplicateArchiveAndDelete () throws Exception {
		File workspace = temporary.newFolder("manager");
		ProjectManager manager = new ProjectManager(workspace,
			new ProjectCreator(new DirectoryTemplateSource(TestSupportAccess.templates())), new ProjectValidator());
		ProjectSession session = manager.createProject(TestSupportAccess.settings("Original", ProjectType.TYPE_2D));
		assertTrue(session.isOpen());
		assertEquals(1, manager.recentProjects().size());

		ProjectSession renamed = manager.renameProject(session.root(), "Renamed");
		assertFalse(session.root().exists());
		assertTrue(renamed.root().isDirectory());
		assertEquals("Renamed", renamed.metadata().name());

		File duplicate = manager.duplicateProject(renamed.root(), "Duplicate");
		assertTrue(new File(duplicate, "first2d/project.json").isFile());
		assertTrue(manager.archiveProject(duplicate, true).archived());
		manager.deleteProject(duplicate);
		assertFalse(duplicate.exists());
		manager.closeAll();
	}

	@Test
	public void outsideWorkspaceProjectCannotBeDeleted () throws Exception {
		File workspace = temporary.newFolder("bounded-workspace");
		File outside = temporary.newFolder("outside-project");
		File metadata = new File(outside, "project.json");
		java.io.FileOutputStream out = new java.io.FileOutputStream(metadata, false);
		try {
			out.write("{}".getBytes("UTF-8"));
		} finally {
			out.close();
		}
		ProjectManager manager = new ProjectManager(workspace);
		try {
			manager.deleteProject(outside);
			fail("A manager must not delete a directory outside its workspace");
		} catch (java.io.IOException expected) {
			// Expected.
		}
		assertTrue(outside.isDirectory());
		assertTrue(metadata.isFile());
	}
}
