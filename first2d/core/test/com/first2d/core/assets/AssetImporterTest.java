package com.first2d.core.assets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.Charset;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

public class AssetImporterTest {

	@Rule
	public TemporaryFolder temporary = new TemporaryFolder();

	@Test
	public void gltfExternalBufferAndTextureAreImported() throws Exception {
		File project = temporary.newFolder("project");
		File input = temporary.newFolder("input");
		File models = new File(input, "models");
		assertTrue(models.mkdirs());
		File texture = new File(models, "textures/albedo.png");
		assertTrue(texture.getParentFile().mkdirs());
		write(texture, new byte[] { 1, 2, 3, 4 });
		write(new File(models, "buffer.bin"), new byte[] { 5, 6 });
		File gltf = new File(models, "scene.gltf");
		write(gltf, ("{\"asset\":{\"version\":\"2.0\"},\"buffers\":[{\"uri\":\"buffer.bin\"}],"
				+ "\"images\":[{\"uri\":\"textures/albedo.png\"}]}").getBytes("UTF-8"));

		AssetImportResult result = new AssetImporter().importFile(project, gltf, "models");
		assertTrue(result.missingDependencies().toString(), result.isSuccess());
		assertTrue(new File(project, "assets/models/scene.gltf").isFile());
		assertTrue(new File(project, "assets/models/buffer.bin").isFile());
		assertTrue(new File(project, "assets/models/textures/albedo.png").isFile());
	}

	@Test
	public void missingDependencyIsReportedAsPartial() throws Exception {
		File project = temporary.newFolder("missing-project");
		File input = temporary.newFolder("missing-input");
		File gltf = new File(input, "scene.gltf");
		write(gltf, "{\"asset\":{\"version\":\"2.0\"},\"images\":[{\"uri\":\"missing.png\"}]}".getBytes("UTF-8"));
		AssetImportResult result = new AssetImporter().importFile(project, gltf, "models");
		assertTrue(result.isPartial());
		assertFalse(result.isSuccess());
		assertEquals(1, result.missingDependencies().size());
		assertEquals(AssetFileResult.Status.MISSING_DEPENDENCY, result.files().get(0).status());
	}

	@Test
	public void identicalImportIsDuplicateAndConflictIsAnError() throws Exception {
		File project = temporary.newFolder("duplicate-project");
		File input = temporary.newFolder("duplicate-input");
		File source = new File(input, "note.txt");
		write(source, "hello".getBytes("UTF-8"));
		AssetImporter importer = new AssetImporter();
		assertTrue(importer.importFile(project, source, "data").isSuccess());
		AssetImportResult duplicate = importer.importFile(project, source, "data");
		assertEquals(AssetFileResult.Status.DUPLICATE, duplicate.files().get(0).status());
		write(source, "changed".getBytes("UTF-8"));
		AssetImportResult conflict = importer.importFile(project, source, "data");
		assertFalse(conflict.isSuccess());
		assertEquals(AssetFileResult.Status.FAILED, conflict.files().get(0).status());
	}

	@Test
	public void objMtlAndTextureDependenciesAreResolved() throws Exception {
		File project = temporary.newFolder("obj-project");
		File input = temporary.newFolder("obj-input");
		File obj = new File(input, "mesh.obj");
		File mtl = new File(input, "mesh.mtl");
		File texture = new File(input, "textures/diffuse.png");
		assertTrue(texture.getParentFile().mkdirs());
		write(obj, "mtllib mesh.mtl\nv 0 0 0\n".getBytes("UTF-8"));
		write(mtl, "newmtl material\nmap_Kd textures/diffuse.png\n".getBytes("UTF-8"));
		write(texture, new byte[] { 9, 9 });
		AssetImportResult result = new AssetImporter().importFile(project, obj, "models");
		assertTrue(result.missingDependencies().toString(), result.isSuccess());
		assertTrue(new File(project, "assets/models/mesh.mtl").isFile());
		assertTrue(new File(project, "assets/models/textures/diffuse.png").isFile());
	}

	@Test
	public void symbolicLinkDependencyIsNotFollowed() throws Exception {
		File project = temporary.newFolder("symlink-project");
		File input = temporary.newFolder("symlink-input");
		File actual = new File(input, "actual.mtl");
		write(actual, "newmtl actual\n".getBytes("UTF-8"));
		File link = new File(input, "link.mtl");
		try {
			java.nio.file.Files.createSymbolicLink(link.toPath(), actual.toPath());
		} catch (Exception e) {
			org.junit.Assume.assumeNoException(e);
			return;
		}
		File obj = new File(input, "mesh.obj");
		write(obj, "mtllib link.mtl\n".getBytes("UTF-8"));

		AssetImportResult result = new AssetImporter().importFile(project, obj, "models");
		assertFalse(result.isSuccess());
		assertEquals(1, result.missingDependencies().size());
		assertFalse(new File(project, "assets/models/link.mtl").exists());
	}

	@Test
	public void dependencyCannotEscapeSingleFileImportRoot() throws Exception {
		File project = temporary.newFolder("boundary-project");
		File input = temporary.newFolder("boundary-input");
		File outside = new File(temporary.getRoot(), "outside.mtl");
		write(outside, "newmtl outside\n".getBytes("UTF-8"));
		File obj = new File(input, "mesh.obj");
		write(obj, "mtllib ../outside.mtl\n".getBytes("UTF-8"));

		AssetImportResult result = new AssetImporter().importFile(project, obj, "models");
		assertFalse(result.isSuccess());
		assertEquals(1, result.missingDependencies().size());
		assertTrue(result.missingDependencies().get(0).error().contains("escapes"));
		assertFalse(new File(project, "assets/outside.mtl").exists());
	}

	private static void write(File file, byte[] bytes) throws Exception {
		FileOutputStream out = new FileOutputStream(file, false);
		try {
			out.write(bytes);
		} finally {
			out.close();
		}
	}
}
