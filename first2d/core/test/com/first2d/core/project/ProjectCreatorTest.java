
package com.first2d.core.project;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.first2d.core.TestSupportAccess;

public class ProjectCreatorTest {

	@Rule public TemporaryFolder temporary = new TemporaryFolder();

	@Test
	public void createsComplete2dProjectWithSubstitutedPackagePaths () throws Exception {
		File parent = temporary.newFolder("workspace");
		ProjectSettings settings = TestSupportAccess.settings("Demo Game", ProjectType.TYPE_2D);
		File project = new ProjectCreator(new DirectoryTemplateSource(TestSupportAccess.templates())).create(settings, parent);
		assertTrue(new File(project, "first2d/project.json").isFile());
		assertTrue(new File(project, ".gitignore").isFile());
		assertTrue(new File(project, "core/src/main/java/com/example/demo_game/MainGame.java").isFile());
		assertTrue(new File(project, "core/src/main/java/com/example/demo_game/screens/RootScreen.java").isFile());
		assertTrue(new File(project, "android/src/main/java/com/example/demo_game/AndroidLauncher.java").isFile());
		assertTrue(new File(project, "assets/textures").isDirectory());
		assertTrue(new File(project, "core/src/main/java/com/example/demo_game/objects").isDirectory());
		String mainSource = new String(
			java.nio.file.Files.readAllBytes(new File(project, "core/src/main/java/com/example/demo_game/MainGame.java").toPath()),
			"UTF-8");
		String sceneSource = new String(java.nio.file.Files
			.readAllBytes(new File(project, "core/src/main/java/com/example/demo_game/screens/RootScreen.java").toPath()), "UTF-8");
		assertTrue(mainSource.contains("extends Game"));
		assertTrue(sceneSource.contains("extends ScreenAdapter"));
		assertFalse(mainSource.contains("com.first2d.core.engine"));
		assertFalse(sceneSource.contains("com.first2d.core.engine"));
		assertFalse(new File(project, "<PACKAGE_PATH>").exists());
		assertTrue(new ProjectValidator().validateProject(project).isEmpty());
	}

	@Test
	public void createsProcedural3dProject () throws Exception {
		File parent = temporary.newFolder("workspace3d");
		File project = new ProjectCreator(new DirectoryTemplateSource(TestSupportAccess.templates()))
			.create(TestSupportAccess.settings("Solid3D", ProjectType.TYPE_3D), parent);
		String source = new String(java.nio.file.Files
			.readAllBytes(new File(project, "core/src/main/java/com/example/solid3d/screens/RootScreen.java").toPath()), "UTF-8");
		assertTrue(source.contains("createBox"));
		assertTrue(source.contains("PerspectiveCamera"));
		assertTrue(source.contains("extends ScreenAdapter"));
		assertFalse(source.contains("com.first2d.core.engine"));
		assertTrue(new ProjectValidator().validateProject(project).isEmpty());
	}

	@Test
	public void invalidSettingsDoNotLeaveAProject () throws Exception {
		File parent = temporary.newFolder("invalid");
		ProjectSettings settings = TestSupportAccess.settings("Bad", ProjectType.TYPE_2D).width(100);
		try {
			new ProjectCreator(new DirectoryTemplateSource(TestSupportAccess.templates())).create(settings, parent);
		} catch (ProjectException expected) {
			assertFalse(new File(parent, "Bad").exists());
			return;
		}
		throw new AssertionError("Expected ProjectException");
	}
}
