package com.first2d.core.project;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.util.List;

import org.junit.Test;

public class ProjectMetadataTest {

	@Test
	public void roundTripPreservesStableIdsAndArchiveState() throws Exception {
		ProjectMetadata metadata = new ProjectMetadata().name("Space Shooter").packageName("com.example.space")
				.type(ProjectType.TYPE_3D).language(ProjectLanguage.JAVA).orientation(Orientation.PORTRAIT)
				.width(1920).height(1080).target(TargetPlatform.ANDROID_DESKTOP).archived(true).createdAt(10L)
				.modifiedAt(20L);
		metadata.graphics().gl(GlVersion.GL30).samples(8).vsync(false).continuousRendering(false);
		ProjectMetadata restored = ProjectMetadata.fromJson(metadata.toJson());
		assertEquals("Space Shooter", restored.name());
		assertEquals(ProjectType.TYPE_3D, restored.type());
		assertEquals(Orientation.PORTRAIT, restored.orientation());
		assertEquals(TargetPlatform.ANDROID_DESKTOP, restored.target());
		assertEquals(GlVersion.GL30, restored.graphics().gl());
		assertEquals(8, restored.graphics().samples());
		assertFalse(restored.graphics().vsync());
		assertFalse(restored.graphics().continuousRendering());
		assertTrue(restored.archived());
		assertEquals(10L, restored.createdAt());
		assertEquals(20L, restored.modifiedAt());
	}

	@Test
	public void unknownEnumIsNotSilentlyDefaulted() throws Exception {
		try {
			ProjectMetadata.fromJson("{\"type\":\"HOLOGRAM\"}");
			fail("Unknown type must be rejected");
		} catch (IOException expected) {
			assertTrue(expected.getMessage().contains("Unknown project type"));
		}
	}

	@Test
	public void incompleteSchemaOneMetadataIsRejected() throws Exception {
		try {
			ProjectMetadata.fromJson("{\"name\":\"Incomplete\",\"package\":\"com.example.incomplete\"}");
			fail("Missing schema and required fields must not receive silent defaults");
		} catch (IOException expected) {
			assertTrue(expected.getMessage().contains("schema"));
		}
	}

	@Test
	public void validatorReportsAllImportantErrors() {
		ProjectMetadata metadata = new ProjectMetadata().name("bad/name").packageName("not-a-package")
				.language(ProjectLanguage.KOTLIN).width(100).height(721);
		List<ProjectIssue> issues = new ProjectValidator().validate(metadata);
		assertTrue(ProjectValidator.hasErrors(issues));
		assertTrue(contains(issues, "name.invalid"));
		assertTrue(contains(issues, "package.invalid"));
		assertTrue(contains(issues, "language.unsupported"));
		assertTrue(contains(issues, "width.range"));
		assertTrue(contains(issues, "height.step"));
	}

	private static boolean contains(List<ProjectIssue> issues, String code) {
		for (ProjectIssue issue : issues) {
			if (code.equals(issue.code())) {
				return true;
			}
		}
		return false;
	}
}
