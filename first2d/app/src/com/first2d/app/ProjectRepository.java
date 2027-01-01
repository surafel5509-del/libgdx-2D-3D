
package com.first2d.app;

import java.io.File;
import java.io.IOException;

import android.content.Context;

import com.first2d.core.project.ProjectCreator;
import com.first2d.core.project.ProjectManager;
import com.first2d.core.project.ProjectValidator;

/** Process-local owner of the on-device workspace and project manager. */
public final class ProjectRepository {

	private static ProjectRepository instance;

	private final File workspace;
	private final ProjectManager manager;

	private ProjectRepository (Context context) throws IOException {
		Context app = context.getApplicationContext();
		workspace = new File(app.getFilesDir(), "first2d-projects");
		manager = new ProjectManager(workspace, new ProjectCreator(new AndroidTemplateSource(app.getAssets())),
			new ProjectValidator());
	}

	public static synchronized ProjectRepository get (Context context) throws IOException {
		if (instance == null) {
			instance = new ProjectRepository(context);
		}
		return instance;
	}

	public File workspace () {
		return workspace;
	}

	public ProjectManager manager () {
		return manager;
	}
}
